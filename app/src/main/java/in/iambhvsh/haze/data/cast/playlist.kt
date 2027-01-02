package `in`.iambhvsh.haze.data.cast

import android.net.Uri
import android.util.Base64
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.cache.Cache
import androidx.media3.datasource.cache.ContentMetadata
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream

internal const val CAST_SNIFF_BYTES = 16
internal const val CAST_LANGUAGE_PARAM = "lang"
internal const val CAST_MAX_PLAYLIST_BYTES = 16 * 1024 * 1024
private const val BASE64_FLAGS = Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
private val PROXIED_SCHEMES = setOf("http", "https", "content", "file")
private val URI_ATTRIBUTE = Regex("URI=\"([^\"]+)\"")
private val RANGE_REGEX = Regex("bytes=(\\d+)-(\\d*)")

/**
 * Points every URI in an HLS playlist (variants, segments, keys, init sections, renditions)
 * back at the proxy, resolved against the playlist's own address after redirects.
 */
internal fun rewriteCastPlaylist(
    token: String,
    text: String,
    base: String,
    headers: Map<String, String>,
    host: String
): String {
    val prefix = "http://$host/$token"
    fun proxify(reference: String): String {
        val resolved = resolveCastUrl(base, reference) ?: return reference
        val scheme = Uri.parse(resolved).scheme?.lowercase()
        if (scheme !in PROXIED_SCHEMES) return reference
        return "$prefix/m/${encodeCastTarget(resolved, headers)}/${castFileName(resolved, "media")}"
    }
    return text.lineSequence().joinToString("\n") { raw ->
        val line = raw.trim()
        when {
            line.isEmpty() -> raw
            line.startsWith("#") -> URI_ATTRIBUTE.replace(raw) { match ->
                "URI=\"${proxify(match.groupValues[1])}\""
            }
            else -> proxify(line)
        }
    }
}

internal fun resolveCastUrl(base: String, reference: String): String? =
    base.toHttpUrlOrNull()?.resolve(reference)?.toString()
        ?: runCatching { java.net.URI(base).resolve(reference).toString() }.getOrNull()

internal fun ByteArray.isHlsPlaylist(): Boolean {
    val text = toString(Charsets.UTF_8).trimStart('\uFEFF', ' ', '\r', '\n', '\t')
    return text.startsWith("#EXTM3U")
}

internal fun encodeCastTarget(target: String, headers: Map<String, String>): String {
    val payload = buildString {
        append(target)
        headers.forEach { (name, value) -> append('\n').append(name).append(": ").append(value) }
    }
    return Base64.encodeToString(payload.toByteArray(Charsets.UTF_8), BASE64_FLAGS)
}

/** The subtitle language a subtitle URL carries in its query, if any. */
internal fun castLanguageOf(path: String): String? =
    Uri.parse(path).getQueryParameter(CAST_LANGUAGE_PARAM)?.takeIf { it.isNotBlank() }

internal fun decodeCastTarget(segment: String): Pair<String, Map<String, String>>? = runCatching {
    val lines = Base64.decode(segment, BASE64_FLAGS).toString(Charsets.UTF_8).split('\n')
    val headers = lines.drop(1).mapNotNull { line ->
        val colon = line.indexOf(": ")
        if (colon <= 0) null else line.substring(0, colon) to line.substring(colon + 2)
    }.toMap()
    lines.first() to headers
}.getOrNull()?.takeIf { it.first.isNotBlank() }

internal fun castFileName(target: String, fallback: String): String =
    Uri.parse(target).lastPathSegment
        ?.replace(Regex("[^A-Za-z0-9._-]"), "_")
        ?.take(64)
        ?.takeIf { it.isNotBlank() }
        ?: fallback

internal fun parseRangeHeader(header: String?): Pair<Long, Long?>? {
    val match = header?.let { RANGE_REGEX.matchEntire(it.trim()) } ?: return null
    val start = match.groupValues[1].toLongOrNull() ?: return null
    val end = match.groupValues[2].toLongOrNull()
    return start to end
}

@OptIn(UnstableApi::class)
internal fun totalLength(
    cache: Cache,
    upstreamHeaders: Map<String, List<String>>,
    target: String,
    start: Long,
    opened: Long,
    requestedEnd: Long?
): Long? {
    upstreamHeaders.firstHeader("Content-Range")?.substringAfterLast('/')?.toLongOrNull()?.let { return it }
    ContentMetadata.getContentLength(cache.getContentMetadata(target)).takeIf { it > 0 }?.let { return it }
    return if (requestedEnd == null && opened != C.LENGTH_UNSET.toLong()) start + opened else null
}

internal fun Map<String, List<String>>.firstHeader(name: String): String? =
    entries.firstOrNull { it.key.equals(name, ignoreCase = true) }?.value?.firstOrNull()

internal fun guessContentType(target: String): String {
    val path = Uri.parse(target).path.orEmpty().lowercase()
    return when {
        path.endsWith(".m3u8") -> "application/vnd.apple.mpegurl"
        path.endsWith(".mp4") || path.endsWith(".m4s") || path.endsWith(".m4v") -> "video/mp4"
        path.endsWith(".m4a") -> "audio/mp4"
        path.endsWith(".aac") -> "audio/aac"
        path.endsWith(".vtt") -> "text/vtt"
        path.endsWith(".mpd") -> "application/dash+xml"
        path.endsWith(".webm") -> "video/webm"
        path.endsWith(".mkv") -> "video/x-matroska"
        path.endsWith(".key") -> "application/octet-stream"
        else -> "video/mp2t"
    }
}

internal fun readHttpLine(input: InputStream): String? {
    val bytes = ByteArrayOutputStream()
    while (true) {
        val next = input.read()
        if (next == -1) return if (bytes.size() == 0) null else bytes.toString(Charsets.ISO_8859_1.name())
        if (next == '\n'.code) break
        if (next != '\r'.code) bytes.write(next)
        if (bytes.size() > 16 * 1024) throw IOException("Header line too long")
    }
    return bytes.toString(Charsets.ISO_8859_1.name())
}

@OptIn(UnstableApi::class)
internal fun readUpTo(source: DataSource, limit: Int): ByteArray {
    val bytes = ByteArray(limit)
    var filled = 0
    while (filled < limit) {
        val read = source.read(bytes, filled, limit - filled)
        if (read == C.RESULT_END_OF_INPUT) break
        filled += read
    }
    return if (filled == limit) bytes else bytes.copyOf(filled)
}

@OptIn(UnstableApi::class)
internal fun readRest(source: DataSource, limit: Int): ByteArray {
    val output = ByteArrayOutputStream()
    val buffer = ByteArray(16 * 1024)
    while (output.size() < limit) {
        val read = source.read(buffer, 0, buffer.size)
        if (read == C.RESULT_END_OF_INPUT) break
        output.write(buffer, 0, read)
    }
    return output.toByteArray()
}

/** The playlist text and its address after redirects, or null when [target] isn't a playlist. */
@OptIn(UnstableApi::class)
internal fun readCastPlaylist(
    dataSourceFactory: DataSource.Factory,
    target: String,
    headers: Map<String, String>
): Pair<String, String>? {
    val source = dataSourceFactory.createDataSource()
    try {
        source.open(DataSpec.Builder().setUri(Uri.parse(target)).setHttpRequestHeaders(headers).build())
        val head = readUpTo(source, CAST_SNIFF_BYTES)
        if (!head.isHlsPlaylist()) return null
        val body = head + readRest(source, CAST_MAX_PLAYLIST_BYTES)
        return body.toString(Charsets.UTF_8) to (source.uri?.toString() ?: target)
    } finally {
        runCatching { source.close() }
    }
}
