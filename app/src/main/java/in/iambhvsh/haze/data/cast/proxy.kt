package `in`.iambhvsh.haze.data.cast

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.cache.Cache
import androidx.media3.datasource.cache.CacheDataSource
import `in`.iambhvsh.haze.data.streaming.BROWSER_USER_AGENT
import `in`.iambhvsh.haze.data.streaming.ImagePrefixStrippingDataSource
import `in`.iambhvsh.haze.data.subtitles.SubtitleFetcher
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.SocketException
import java.security.SecureRandom
import java.util.Collections
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Local HTTP proxy that relays Cast receiver requests with stream headers, CORS, PNG-prefix
 * stripping, HLS playlist rewriting, and WebVTT subtitle conversion.
 * URLs are stateless (`/<token>/m/<base64>/<name>`) so they survive proxy restarts.
 */
@OptIn(UnstableApi::class)
@Singleton
class CastMediaProxy @Inject constructor(
    @ApplicationContext internal val context: Context,
    internal val cache: Cache,
    private val preferences: SharedPreferences,
    internal val subtitleFetcher: SubtitleFetcher
) {
    private val executor: ExecutorService = Executors.newCachedThreadPool { runnable ->
        Thread(runnable, "CastProxy").apply { isDaemon = true }
    }

    @Volatile
    private var server: ServerSocket? = null

    internal val token: String by lazy {
        preferences.getString(KEY_TOKEN, null) ?: ByteArray(12)
            .also { SecureRandom().nextBytes(it) }
            .joinToString("") { "%02x".format(it) }
            .also { preferences.edit().putString(KEY_TOKEN, it).apply() }
    }

    internal val dataSourceFactory: DataSource.Factory by lazy {
        val http = DefaultHttpDataSource.Factory()
            .setUserAgent(BROWSER_USER_AGENT)
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(20_000)
        val cached = CacheDataSource.Factory()
            .setCache(cache)
            .setUpstreamDataSourceFactory(DefaultDataSource.Factory(context, http))
            .setCacheWriteDataSinkFactory(null)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
        ImagePrefixStrippingDataSource.Factory(cached)
    }

    internal val subtitleCache: MutableMap<String, ByteArray> = Collections.synchronizedMap(
        object : LinkedHashMap<String, ByteArray>(8, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ByteArray>?) = size > 8
        }
    )

    /** Returns the listening port, or null if no socket could be opened. */
    @Synchronized
    fun start(): Int? {
        server?.takeUnless { it.isClosed }?.let { return it.localPort }
        val socket = runCatching { bind(preferences.getInt(KEY_PORT, DEFAULT_PORT)) }
            .recoverCatching { bind(0) }
            .onFailure { Log.e(TAG, "Could not open the cast proxy", it) }
            .getOrNull() ?: return null
        preferences.edit().putInt(KEY_PORT, socket.localPort).apply()
        server = socket
        executor.execute { acceptLoop(socket) }
        Log.i(TAG, "Cast proxy listening on ${socket.localPort}")
        return socket.localPort
    }

    @Synchronized
    fun stop() {
        server?.let { runCatching { it.close() } }
        server = null
        subtitleCache.clear()
    }

    /** Proxy URL for [target], or null when offline or the server can't start. */
    fun mediaUrl(
        target: String,
        headers: Map<String, String>,
        receiver: InetAddress?,
        selection: HlsSelection? = null
    ): String? {
        val base = baseUrl(receiver) ?: return null
        val query = selection?.takeUnless { it.isEmpty }?.toQuery()?.let { "?$it" }.orEmpty()
        return "$base/m/${encodeCastTarget(target, headers)}/${castFileName(target, "media")}$query"
    }

    /** Subtitle proxy URL served as UTF-8 WebVTT; [language] selects the legacy codepage. */
    fun subtitleUrl(
        target: String,
        headers: Map<String, String>,
        receiver: InetAddress?,
        language: String? = null
    ): String? {
        val base = baseUrl(receiver) ?: return null
        val query = language?.takeIf { it.isNotBlank() }?.let { "?$CAST_LANGUAGE_PARAM=${Uri.encode(it)}" }.orEmpty()
        return "$base/s/${encodeCastTarget(target, headers)}/subtitles.vtt$query"
    }

    data class StreamProbe(
        val mimeType: String,
        val hlsVideoSegmentFormat: String?,
        val heights: List<Int> = emptyList(),
        val audioRenditions: List<HlsAudioRendition> = emptyList()
    )

    /** Blocking; call off the main thread. */
    fun probe(target: String, headers: Map<String, String>, selection: HlsSelection? = null): StreamProbe {
        val path = Uri.parse(target).path.orEmpty().lowercase()
        if (path.endsWith(".mpd")) return StreamProbe("application/dash+xml", null)
        val playlist = runCatching { readCastPlaylist(dataSourceFactory, target, headers) }.getOrNull()
            ?: return StreamProbe(
                if (path.endsWith(".m3u8")) HLS_MIME
                else guessContentType(target).takeUnless { it == "video/mp2t" } ?: "video/mp4",
                null
            )
        val (text, base) = playlist
        val isMaster = HlsRenditionSelector.isMaster(text)
        val mediaPlaylist = if (isMaster) {
            val selected = selection?.let { HlsRenditionSelector.select(text, it) } ?: text
            val variant = selected.lineSequence().map { it.trim() }
                .dropWhile { !it.startsWith("#EXT-X-STREAM-INF") }
                .drop(1)
                .firstOrNull { it.isNotEmpty() && !it.startsWith("#") }
            variant?.let { resolveCastUrl(base, it) }?.let { runCatching { readCastPlaylist(dataSourceFactory, it, headers) }.getOrNull()?.first }
        } else {
            text
        }
        val format = when {
            mediaPlaylist == null -> null
            mediaPlaylist.contains("#EXT-X-MAP") -> HLS_FMP4
            else -> HLS_TS
        }
        return StreamProbe(
            mimeType = HLS_MIME,
            hlsVideoSegmentFormat = format,
            heights = if (isMaster) HlsRenditionSelector.heights(text) else emptyList(),
            audioRenditions = if (isMaster) HlsRenditionSelector.audioRenditions(text) else emptyList()
        )
    }

    internal fun rewritePlaylist(
        text: String,
        base: String,
        headers: Map<String, String>,
        host: String
    ): String = rewriteCastPlaylist(token, text, base, headers, host)

    private fun baseUrl(receiver: InetAddress?): String? {
        val port = start() ?: return null
        val host = lanAddressFor(receiver) ?: return null
        return "http://$host:$port/$token"
    }

    private fun bind(port: Int): ServerSocket = ServerSocket().apply {
        reuseAddress = true
        bind(InetSocketAddress(port))
    }

    private fun acceptLoop(socket: ServerSocket) {
        while (!socket.isClosed) {
            val client = try {
                socket.accept()
            } catch (_: SocketException) {
                break
            } catch (error: IOException) {
                Log.w(TAG, "Accept failed", error)
                continue
            }
            executor.execute { handleCastRequest(client) }
        }
    }

    companion object {
        internal const val TAG = "CastProxy"
        private const val KEY_TOKEN = "cast_proxy_token"
        private const val KEY_PORT = "cast_proxy_port"
        private const val DEFAULT_PORT = 8765
        private const val HLS_MIME = "application/x-mpegURL"
        private const val HLS_FMP4 = "fmp4"
        private const val HLS_TS = "mpeg2_ts"

        fun lanAddressFor(receiver: InetAddress?): String? = findLanAddressFor(receiver)
    }
}
