package `in`.iambhvsh.haze.data.streaming

import `in`.iambhvsh.haze.domain.model.VideoServer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton
import kotlin.time.Duration.Companion.milliseconds

/** Result of probing a stream link. */
enum class ProbeVerdict { PLAYABLE, DEAD, UNKNOWN }

fun interface StreamAvailabilityProbe {
    suspend fun isPlayable(server: VideoServer): Boolean
}

/**
 * Checks whether a source serves readable media by fetching only its prefix or manifest.
 */
@Singleton
class StreamProbe @Inject constructor(
    @Named("StreamingClient") client: OkHttpClient
) : StreamAvailabilityProbe {
    // Dedicated short timeouts while keeping the shared pool, dispatcher, and DNS.
    private val probeClient = client.newBuilder()
        .connectTimeout(CONNECT_TIMEOUT_MS, TimeUnit.MILLISECONDS)
        .readTimeout(READ_TIMEOUT_MS, TimeUnit.MILLISECONDS)
        .callTimeout(CALL_TIMEOUT_MS, TimeUnit.MILLISECONDS)
        .build()

    override suspend fun isPlayable(server: VideoServer): Boolean = verdict(server) == ProbeVerdict.PLAYABLE

    /** Distinguishes dead links from timeouts or dropped connections ([ProbeVerdict.UNKNOWN]). */
    suspend fun verdict(server: VideoServer): ProbeVerdict = withContext(Dispatchers.IO) {
        try {
            val playable = withTimeoutOrNull(PROBE_TIMEOUT_MS.milliseconds) {
                when {
                    server.isHls -> probeHls(server.url, server.headers)
                    server.streamType == "DASH" -> probeDash(server.url, server.headers)
                    else -> probeDirect(server.url, server.headers)
                }
            }
            when (playable) {
                null -> ProbeVerdict.UNKNOWN
                true -> ProbeVerdict.PLAYABLE
                false -> ProbeVerdict.DEAD
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: java.io.IOException) {
            ProbeVerdict.UNKNOWN
        } catch (_: Exception) {
            ProbeVerdict.DEAD
        }
    }

    private fun probeDirect(url: String, headers: Map<String, String>): Boolean {
        val head = readHead(url, headers, DIRECT_SNIFF_BYTES) ?: return false
        if (head.looksLikePlaylist()) return probeHls(url, headers)
        return !head.looksLikeErrorDocument()
    }

    private fun probeHls(url: String, headers: Map<String, String>): Boolean {
        val playlist = readHead(url, headers, MANIFEST_BYTES, sendRange = false) ?: return false
        val text = playlist.text
        if (!playlist.startsWithPlaylistTag()) return false
        if (isMasterPlaylist(text)) {
            val variant = firstVariant(text, url) ?: return false
            val variantPlaylist = readHead(variant, headers, MANIFEST_BYTES, sendRange = false)
                ?: return false
            val variantText = variantPlaylist.text
            if (!variantPlaylist.startsWithPlaylistTag()) return false
            return probeMediaPlaylist(variantText, variant, headers)
        }
        return probeMediaPlaylist(text, url, headers)
    }

    private fun probeMediaPlaylist(text: String, baseUrl: String, headers: Map<String, String>): Boolean {
        firstKeyUri(text, baseUrl)?.let { keyUrl ->
            val keyHead = readHead(keyUrl, headers, KEY_BYTES, sendRange = false) ?: return false
            if (keyHead.looksLikeErrorDocument()) return false
        }
        firstMapSegment(text, baseUrl)?.let { mapSeg ->
            if (!probeSegment(mapSeg, headers)) return false
        }
        val segment = firstSegment(text, baseUrl) ?: return false
        return probeSegment(segment, headers)
    }

    private fun probeDash(url: String, headers: Map<String, String>): Boolean {
        val manifest = readHead(url, headers, MANIFEST_BYTES, sendRange = false) ?: return false
        return manifest.text.contains("<MPD") ||
            manifest.contentType?.contains("dash+xml", ignoreCase = true) == true
    }

    private fun probeSegment(segment: ProbeSegment, headers: Map<String, String>): Boolean {
        val head = readHead(segment.url, headers, SEGMENT_SNIFF_BYTES, segment.range) ?: return false
        return !head.looksLikeErrorDocument()
    }

    private fun readHead(
        url: String,
        headers: Map<String, String>,
        limit: Int,
        range: String? = null,
        sendRange: Boolean = true
    ): ProbeHead? {
        val target = url.toHttpUrlOrNull() ?: return null
        val request = Request.Builder()
            .url(target)
            .apply {
                headers.forEach { (name, value) ->
                    if (!name.equals("Range", true) && !name.equals("Accept-Encoding", true)) {
                        header(name, value)
                    }
                }
                if (sendRange) header("Range", range ?: "bytes=0-${limit - 1}")
                header("Accept-Encoding", "identity")
            }
            .build()
        probeClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            val body = response.body
            val input = body.byteStream()
            val buffer = ByteArray(limit)
            var total = 0
            while (total < limit) {
                val read = input.read(buffer, total, limit - total)
                if (read <= 0) break
                total += read
            }
            if (total <= 0) return null
            return ProbeHead(response.header("Content-Type"), buffer.copyOf(total))
        }
    }

    private companion object {
        const val DIRECT_SNIFF_BYTES = 32 * 1024
        const val MANIFEST_BYTES = 256 * 1024
        const val SEGMENT_SNIFF_BYTES = 4 * 1024
        const val KEY_BYTES = 4 * 1024

        const val CONNECT_TIMEOUT_MS = 6_000L
        const val READ_TIMEOUT_MS = 6_000L
        const val CALL_TIMEOUT_MS = 10_000L
        const val PROBE_TIMEOUT_MS = 12_000L
    }
}
