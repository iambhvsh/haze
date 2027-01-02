package `in`.iambhvsh.haze.data.streaming

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/** A few bytes of a manifest or media file, plus what the server called it. */
internal class ProbeHead(val contentType: String?, bytes: ByteArray) {
    val text: String = bytes.toString(Charsets.UTF_8)

    fun startsWithPlaylistTag(): Boolean =
        text.trimStart('\uFEFF', ' ', '\t', '\r', '\n').startsWith("#EXTM3U")

    fun looksLikePlaylist(): Boolean = startsWithPlaylistTag()

    /**
     * HTML/JSON/XML where media should be. A playlist is checked before this is asked, and a
     * DASH manifest is XML that the caller handled, so any other XML here is an error page.
     */
    fun looksLikeErrorDocument(): Boolean {
        val type = contentType.orEmpty().lowercase()
        if ("text/html" in type || "text/plain" in type || "application/json" in type || "xml" in type) {
            return true
        }
        val head = text.trimStart('\uFEFF', ' ', '\t', '\r', '\n').lowercase()
        return head.startsWith("<!doctype") ||
            head.startsWith("<html") ||
            head.startsWith("<?xml") ||
            head.startsWith("{\"") ||
            head.startsWith("[{") ||
            head.startsWith("error") ||
            head.startsWith("not found") ||
            head.startsWith("404") ||
            head.startsWith("403") ||
            head.startsWith("forbidden") ||
            head.startsWith("access denied") ||
            head.startsWith("expired") ||
            head.startsWith("unauthorized")
    }
}

internal class ProbeSegment(val url: String, val range: String?)

internal fun isMasterPlaylist(text: String): Boolean =
    text.lineSequence().any { it.trimStart().startsWith("#EXT-X-STREAM-INF") }

/** The first variant URI of a master playlist, resolved against it. */
internal fun firstVariant(playlist: String, baseUrl: String): String? {
    val lines = playlist.lineSequence().map { it.trim() }.toList()
    val index = lines.indexOfFirst {
        it.startsWith("#EXT-X-STREAM-INF") && !it.startsWith("#EXT-X-I-FRAME-STREAM-INF")
    }
    if (index < 0) return null
    val uri = lines.drop(index + 1).firstOrNull { it.isNotEmpty() && !it.startsWith("#") }
        ?: return null
    return resolvePlaylistUrl(baseUrl, uri)
}

/** The first media segment of a playlist, honouring an `#EXT-X-BYTERANGE` before it. */
internal fun firstSegment(playlist: String, baseUrl: String): ProbeSegment? {
    var range: String? = null
    for (raw in playlist.lineSequence()) {
        val line = raw.trim()
        if (line.isEmpty()) continue
        if (line.startsWith("#EXT-X-BYTERANGE:")) {
            val spec = line.substringAfter(':').trim().substringBefore(',')
            val length = spec.substringBefore('@').toLongOrNull()
            if (length != null && length > 0) {
                val offset = spec.substringAfter('@', "").toLongOrNull() ?: 0L
                range = "bytes=$offset-${offset + length - 1}"
            }
            continue
        }
        if (line.startsWith("#")) continue
        val url = resolvePlaylistUrl(baseUrl, line) ?: return null
        return ProbeSegment(url, range)
    }
    return null
}

internal fun firstKeyUri(playlist: String, baseUrl: String): String? {
    for (raw in playlist.lineSequence()) {
        val line = raw.trim()
        if (!line.startsWith("#EXT-X-KEY:")) continue
        if ("METHOD=NONE" in line.uppercase()) continue
        val uri = Regex("""URI="([^"]+)"""").find(line)?.groupValues?.get(1) ?: continue
        return resolvePlaylistUrl(baseUrl, uri)
    }
    return null
}

internal fun firstMapSegment(playlist: String, baseUrl: String): ProbeSegment? {
    for (raw in playlist.lineSequence()) {
        val line = raw.trim()
        if (!line.startsWith("#EXT-X-MAP:")) continue
        val uri = Regex("""URI="([^"]+)"""").find(line)?.groupValues?.get(1) ?: continue
        val resolved = resolvePlaylistUrl(baseUrl, uri) ?: continue
        val rangeSpec = Regex("""BYTERANGE="([^"]+)"""").find(line)?.groupValues?.get(1)
        val range = rangeSpec?.let { spec ->
            val length = spec.substringBefore('@').toLongOrNull()
            if (length != null && length > 0) {
                val offset = spec.substringAfter('@', "").toLongOrNull() ?: 0L
                "bytes=$offset-${offset + length - 1}"
            } else null
        }
        return ProbeSegment(resolved, range)
    }
    return null
}

internal fun resolvePlaylistUrl(baseUrl: String, reference: String): String? =
    baseUrl.toHttpUrlOrNull()?.resolve(reference)?.toString()
