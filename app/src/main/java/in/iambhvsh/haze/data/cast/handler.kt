package `in`.iambhvsh.haze.data.cast

import android.net.Uri
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.HttpDataSource
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.subtitles.isSubtitleAd
import `in`.iambhvsh.haze.data.subtitles.parseSubtitles
import `in`.iambhvsh.haze.data.subtitles.toWebVtt
import kotlinx.coroutines.runBlocking
import java.io.BufferedInputStream
import java.io.FileNotFoundException
import java.io.IOException
import java.io.OutputStream
import java.net.Socket
import java.net.SocketException

@OptIn(UnstableApi::class)
internal fun CastMediaProxy.handleCastRequest(socket: Socket) {
    socket.use {
        runCatching {
            socket.soTimeout = 30_000
            val input = BufferedInputStream(socket.getInputStream())
            val output = socket.getOutputStream().buffered(64 * 1024)
            val requestLine = readHttpLine(input) ?: return
            val requestHeaders = mutableMapOf<String, String>()
            while (true) {
                val line = readHttpLine(input) ?: break
                if (line.isEmpty()) break
                val colon = line.indexOf(':')
                if (colon > 0) {
                    requestHeaders[line.substring(0, colon).trim().lowercase()] = line.substring(colon + 1).trim()
                }
            }
            val parts = requestLine.split(' ')
            if (parts.size < 2) return
            val method = parts[0].uppercase()
            if (method == "OPTIONS") {
                writeHttpHead(output, 204, "No Content", emptyMap(), 0L)
                output.flush()
                return
            }
            if (method != "GET" && method != "HEAD") {
                writeHttpError(output, 405, "Method Not Allowed")
                return
            }
            val segments = parts[1].substringBefore('?').split('/').filter { it.isNotEmpty() }
            val selection = HlsSelection.fromQuery(parts[1].substringAfter('?', ""))
            if (segments.size < 3 || segments[0] != token) {
                writeHttpError(output, 403, "Forbidden")
                return
            }
            val decoded = decodeCastTarget(segments[2]) ?: run {
                writeHttpError(output, 400, "Bad Request")
                return
            }
            val host = requestHeaders["host"] ?: return
            when (segments[1]) {
                "m" -> serveMedia(
                    decoded.first,
                    decoded.second,
                    requestHeaders["range"],
                    method == "HEAD",
                    host,
                    selection,
                    output
                )
                "s" -> serveSubtitle(
                    decoded.first,
                    decoded.second,
                    castLanguageOf(parts[1]),
                    method == "HEAD",
                    output
                )
                else -> writeHttpError(output, 404, "Not Found")
            }
            output.flush()
        }.onFailure { error ->
            // Receivers drop connections all the time (seeks, quality switches); that is not news.
            if (error !is SocketException) Log.w(CastMediaProxy.TAG, "Request failed: ${error.message}")
        }
    }
}

@OptIn(UnstableApi::class)
private fun CastMediaProxy.serveMedia(
    target: String,
    headers: Map<String, String>,
    rangeHeader: String?,
    headOnly: Boolean,
    host: String,
    selection: HlsSelection?,
    output: OutputStream
) {
    val range = parseRangeHeader(rangeHeader)
    val start = range?.first ?: 0L
    val length = range?.second?.let { end -> end - start + 1 } ?: C.LENGTH_UNSET.toLong()
    val source = dataSourceFactory.createDataSource()
    try {
        val spec = DataSpec.Builder()
            .setUri(Uri.parse(target))
            .setHttpRequestHeaders(headers)
            .setPosition(start)
            .setLength(length)
            .build()
        val opened = try {
            source.open(spec)
        } catch (error: HttpDataSource.InvalidResponseCodeException) {
            writeHttpError(output, error.responseCode, error.responseMessage ?: "Upstream error")
            return
        } catch (_: FileNotFoundException) {
            writeHttpError(output, 404, "Not Found")
            return
        } catch (error: IOException) {
            Log.w(CastMediaProxy.TAG, "Upstream failed for ${Uri.parse(target).host}: ${error.message}")
            writeHttpError(output, 502, "Bad Gateway")
            return
        }

        val upstreamHeaders = source.responseHeaders
        val head = if (start == 0L) readUpTo(source, CAST_SNIFF_BYTES) else ByteArray(0)
        if (head.isHlsPlaylist()) {
            val body = head + readRest(source, CAST_MAX_PLAYLIST_BYTES)
            val base = source.uri?.toString() ?: target
            val text = body.toString(Charsets.UTF_8)
                .let { playlist -> selection?.let { HlsRenditionSelector.select(playlist, it) } ?: playlist }
            val rewritten = rewritePlaylist(text, base, headers, host)
                .toByteArray(Charsets.UTF_8)
            writeHttpHead(
                output, 200, "OK",
                mapOf("Content-Type" to "application/vnd.apple.mpegurl", "Cache-Control" to "no-cache"),
                rewritten.size.toLong()
            )
            if (!headOnly) output.write(rewritten)
            return
        }

        val contentType = upstreamHeaders.firstHeader("Content-Type")
            ?.takeUnless { it.startsWith("image/", ignoreCase = true) || it.startsWith("text/plain", ignoreCase = true) }
            ?: guessContentType(target)
        val responseHeaders = mutableMapOf("Content-Type" to contentType, "Accept-Ranges" to "bytes")
        if (range != null) {
            val total = totalLength(cache, upstreamHeaders, target, start, opened, range.second)
            val rangeEnd = range.second
            val end = when {
                opened != C.LENGTH_UNSET.toLong() -> start + opened - 1
                rangeEnd != null -> rangeEnd
                total != null -> total - 1
                else -> null
            }
            responseHeaders["Content-Range"] = "bytes $start-${end ?: ""}/${total ?: "*"}"
            writeHttpHead(output, 206, "Partial Content", responseHeaders, opened.takeIf { it != C.LENGTH_UNSET.toLong() })
        } else {
            writeHttpHead(output, 200, "OK", responseHeaders, opened.takeIf { it != C.LENGTH_UNSET.toLong() })
        }
        if (headOnly) return
        output.write(head)
        val buffer = ByteArray(32 * 1024)
        while (true) {
            val read = source.read(buffer, 0, buffer.size)
            if (read == C.RESULT_END_OF_INPUT) break
            output.write(buffer, 0, read)
        }
    } finally {
        runCatching { source.close() }
    }
}

@OptIn(UnstableApi::class)
private fun CastMediaProxy.serveSubtitle(
    target: String,
    headers: Map<String, String>,
    language: String?,
    headOnly: Boolean,
    output: OutputStream
) {
    val cacheKey = "$target\n$language"
    val body = subtitleCache[cacheKey] ?: runCatching { fetchSubtitleAsVtt(target, headers, language) }
        .onFailure { Log.w(CastMediaProxy.TAG, "Subtitle conversion failed: ${it.message}") }
        .getOrNull()
        ?.also { subtitleCache[cacheKey] = it }
    if (body == null) {
        writeHttpError(output, 502, "Bad Gateway")
        return
    }
    writeHttpHead(output, 200, "OK", mapOf("Content-Type" to "text/vtt; charset=utf-8"), body.size.toLong())
    if (!headOnly) output.write(body)
}

@OptIn(UnstableApi::class)
private fun CastMediaProxy.fetchSubtitleAsVtt(
    target: String,
    headers: Map<String, String>,
    language: String?
): ByteArray {
    val text = runBlocking { subtitleFetcher.fetchText(target, headers, language) }
    val cues = parseSubtitles(text).filterNot { it.text.isSubtitleAd() }
    if (cues.isEmpty()) throw IOException(context.getString(R.string.dl_no_cues))
    return cues.toWebVtt().toByteArray(Charsets.UTF_8)
}

private fun writeHttpHead(
    output: OutputStream,
    code: Int,
    reason: String,
    headers: Map<String, String>,
    contentLength: Long?
) {
    val head = buildString {
        append("HTTP/1.1 ").append(code).append(' ').append(reason).append("\r\n")
        headers.forEach { (name, value) -> append(name).append(": ").append(value).append("\r\n") }
        if (contentLength != null) append("Content-Length: ").append(contentLength).append("\r\n")
        // Receivers are web pages: they need CORS, and Chrome's private network access checks.
        append("Access-Control-Allow-Origin: *\r\n")
        append("Access-Control-Allow-Methods: GET, HEAD, OPTIONS\r\n")
        append("Access-Control-Allow-Headers: *\r\n")
        append("Access-Control-Allow-Private-Network: true\r\n")
        append("Access-Control-Expose-Headers: Content-Length, Content-Range, Accept-Ranges\r\n")
        append("Connection: close\r\n\r\n")
    }
    output.write(head.toByteArray(Charsets.ISO_8859_1))
}

private fun writeHttpError(output: OutputStream, code: Int, reason: String) {
    writeHttpHead(output, code, reason, mapOf("Content-Type" to "text/plain"), 0L)
    output.flush()
}
