package `in`.iambhvsh.haze.data.streaming.providers

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.webkit.WebView
import `in`.iambhvsh.haze.data.streaming.hosters.HosterExtractors
import `in`.iambhvsh.haze.data.streaming.isRemoteMediaUrl
import `in`.iambhvsh.haze.data.subtitles.isStoryboardSubtitleTrack
import `in`.iambhvsh.haze.domain.model.MediaIdentity
import `in`.iambhvsh.haze.domain.model.StreamSubtitle
import `in`.iambhvsh.haze.domain.model.VideoServer
import `in`.iambhvsh.haze.presentation.tv.TvDetect
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.time.Duration.Companion.milliseconds

/** Loads an embed page in an off-screen WebView and sniffs its media requests. */
@Singleton
class WebEmbedResolver @Inject constructor(
    @ApplicationContext private val context: Context,
    private val json: Json,
    private val hosters: HosterExtractors,
    @Named("StreamingClient") private val client: OkHttpClient
) {
    private val isConstrainedDevice = TvDetect.isTv(context) || TvDetect.isLowRam(context)
    private val webViewSemaphore = Semaphore(if (isConstrainedDevice) 1 else MAX_CONCURRENT_WEBVIEWS)
    private val defaultTimeoutMs = if (isConstrainedDevice) TV_TIMEOUT_MS else TIMEOUT_MS

    suspend fun resolve(spec: WebEmbedSpec, identity: MediaIdentity): List<VideoServer> {
        val embedUrl = spec.embedUrl(identity) ?: return emptyList()
        val native = try {
            withTimeoutOrNull(NATIVE_TIMEOUT_MS.milliseconds) {
                resolveNativeEmbedStreams(spec, embedUrl, hosters, client)
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }
        if (native != null) {
            if (native.isDeadHost) return emptyList()
            if (native.servers.isNotEmpty()) return native.servers
        }
        return sniff(spec, embedUrl)
    }

    suspend fun sniffDirect(
        id: String,
        name: String,
        providerName: String,
        embedUrl: String,
        referer: String? = null,
        timeoutMs: Long = defaultTimeoutMs
    ): List<VideoServer> {
        if (!embedUrl.startsWith("https://")) return emptyList()
        val spec = WebEmbedSpec(
            id = id,
            name = name,
            providerName = providerName,
            movieUrl = null,
            tvUrl = null,
            priority = 0,
            isFallback = true
        )
        return sniff(spec, embedUrl, referer, timeoutMs)
    }

    private suspend fun sniff(
        spec: WebEmbedSpec,
        embedUrl: String,
        referer: String? = null,
        timeoutMs: Long = defaultTimeoutMs
    ): List<VideoServer> {
        val embedHost = Uri.parse(embedUrl).host.orEmpty()
        val defaultHeaders = originHeaders(embedUrl).let { headers ->
            if (referer.isNullOrBlank()) headers else headers + ("Referer" to referer)
        }

        return webViewSemaphore.withPermit {
            withContext(Dispatchers.Main.immediate) {
                suspendCancellableCoroutine { continuation ->
                    val handler = Handler(Looper.getMainLooper())
                    val streams = linkedMapOf<String, SniffedStream>()
                    val subtitles = linkedMapOf<String, StreamSubtitle>()
                    var finished = false
                    var settleRunnable: Runnable? = null
                    var webView: WebView? = null

                    fun cleanup() {
                        settleRunnable?.let(handler::removeCallbacks)
                        val active = webView ?: return
                        webView = null
                        runCatching {
                            active.stopLoading()
                            active.loadUrl("about:blank")
                            active.removeJavascriptInterface(SNIFFER_BRIDGE_NAME)
                            active.destroy()
                        }
                    }

                    fun finish() {
                        if (finished) return
                        finished = true
                        val servers = streams.values.toVideoServers(spec, subtitles.values.toList())
                        Log.i(TAG, "${spec.id}: ${servers.size} stream(s) from $embedHost")
                        cleanup()
                        if (continuation.isActive) continuation.resume(servers)
                    }

                    val timeoutRunnable = Runnable { finish() }

                    fun finishNow() {
                        handler.removeCallbacks(timeoutRunnable)
                        finish()
                    }

                    fun completeAfterSettle() {
                        settleRunnable?.let(handler::removeCallbacks)
                        settleRunnable = Runnable { finishNow() }
                            .also { handler.postDelayed(it, SETTLE_DELAY_MS) }
                    }

                    fun addStream(url: String, quality: String?, requestHeaders: Map<String, String>) {
                        if (finished || !url.isPlayableStream() || !url.isRemoteMediaUrl()) return
                        streams[url] = SniffedStream(
                            url = url,
                            quality = quality ?: inferQuality(url),
                            headers = defaultHeaders + requestHeaders.filterKeys { name ->
                                PASSTHROUGH_HEADERS.any { it.equals(name, ignoreCase = true) }
                            }
                        )
                        completeAfterSettle()
                    }

                    fun addSubtitle(url: String, label: String? = null) {
                        if (finished || !url.isSubtitle() || !url.isRemoteMediaUrl() || isStoryboardSubtitleTrack(url, label)) return
                        subtitles[url] = StreamSubtitle(
                            url = url,
                            label = label ?: "Detected subtitle ${subtitles.size + 1}",
                            headers = defaultHeaders
                        )
                    }

                    val bridge = MetadataBridge { payload ->
                        handler.post {
                            parseEmbedMetadata(json, payload).forEach { candidate ->
                                if (candidate.url.isSubtitle()) {
                                    addSubtitle(candidate.url, candidate.label)
                                } else {
                                    addStream(candidate.url, candidate.quality, emptyMap())
                                }
                            }
                        }
                    }

                    val created = runCatching {
                        buildSnifferWebView(
                            context = context,
                            handler = handler,
                            embedHost = embedHost,
                            bridge = bridge,
                            hasStreams = { streams.isNotEmpty() },
                            onStream = ::addStream,
                            onSubtitle = { addSubtitle(it) },
                            onAbort = ::finishNow
                        )
                    }.onFailure { error ->
                        Log.w(TAG, "${spec.id}: WebView init failed on $embedHost: ${error.message}")
                    }.getOrNull()
                    if (created == null) {
                        finished = true
                        if (continuation.isActive) continuation.resume(emptyList())
                        return@suspendCancellableCoroutine
                    }
                    webView = created

                    continuation.invokeOnCancellation {
                        handler.post {
                            if (!finished) {
                                finished = true
                                handler.removeCallbacks(timeoutRunnable)
                                cleanup()
                            }
                        }
                    }

                    handler.postDelayed(timeoutRunnable, timeoutMs)
                    created.loadUrl(embedUrl, mapOf("Referer" to defaultHeaders.getValue("Referer")))
                }
            }
        }
    }

    private companion object {
        const val TAG = "WebEmbedResolver"
        const val MAX_CONCURRENT_WEBVIEWS = 3
        const val TIMEOUT_MS = 12_000L
        const val TV_TIMEOUT_MS = 20_000L
        const val SETTLE_DELAY_MS = 900L
        const val NATIVE_TIMEOUT_MS = 5_000L
    }
}
