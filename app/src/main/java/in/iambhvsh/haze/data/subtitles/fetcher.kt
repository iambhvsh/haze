package `in`.iambhvsh.haze.data.subtitles

import android.content.Context
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.repository.OpenSubtitlesRepository
import `in`.iambhvsh.haze.data.repository.SubSourceRepository
import `in`.iambhvsh.haze.data.streaming.BROWSER_USER_AGENT
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.net.URI
import java.util.zip.GZIPInputStream
import java.util.zip.ZipInputStream
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

/** Downloads subtitle files from remote sources, playlists, or saved local files. */
@Singleton
class SubtitleFetcher @Inject constructor(
    @ApplicationContext private val context: Context,
    @Named("StreamingClient") private val client: OkHttpClient
) {
    suspend fun fetchText(
        url: String,
        headers: Map<String, String> = emptyMap(),
        language: String? = null
    ): String = withContext(Dispatchers.IO) {
        if (url.startsWith("file:")) return@withContext readSaved(url, language)
        val bytes = when {
            SubSourceRepository.isSubSourceUrl(url) -> download(SubSourceRepository.resolveDownloadUrl(context, client, url), emptyMap())
            url.toHttpUrlOrNull()?.host?.endsWith("opensubtitles.org") == true ->
                download(url, mapOf("User-Agent" to OpenSubtitlesRepository.USER_AGENT))
            else -> download(url, mapOf("User-Agent" to BROWSER_USER_AGENT) + headers)
        }
        val text = textOf(bytes, language)
        if (text.isPlaylist()) joinPlaylist(url, text, headers, language) else text
    }

    /** Joins HLS WebVTT segments into one file, following one master-to-media hop. */
    private suspend fun joinPlaylist(
        playlistUrl: String,
        playlist: String,
        headers: Map<String, String>,
        language: String?,
        depth: Int = 0
    ): String = coroutineScope {
        val base = playlistUrl.toHttpUrlOrNull() ?: throw IOException(context.getString(R.string.dl_bad_sub_address))
        val entries = playlist.lines().map(String::trim)
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .mapNotNull { base.resolve(it)?.toString() }
        if (entries.isEmpty()) throw IOException(context.getString(R.string.dl_empty_playlist))
        val requestHeaders = mapOf("User-Agent" to BROWSER_USER_AGENT) + headers

        if (depth == 0 && Regex("#EXT-X-STREAM-INF|#EXT-X-MEDIA").containsMatchIn(playlist)) {
            val media = entries.first()
            val text = textOf(download(media, requestHeaders), language)
            if (!text.isPlaylist()) return@coroutineScope text
            return@coroutineScope joinPlaylist(media, text, headers, language, depth = 1)
        }

        val parts = entries.take(MAX_PLAYLIST_SEGMENTS).chunked(PLAYLIST_PARALLELISM).flatMap { batch ->
            batch.map { segmentUrl ->
                async(Dispatchers.IO) {
                    // An empty segment (no cues in that stretch) is normal; skip it.
                    runCatching { textOf(download(segmentUrl, requestHeaders), language) }
                        .getOrElse { error -> if (error is IOException && error.message == EMPTY_FILE) null else throw error }
                }
            }.awaitAll()
        }.filterNotNull()
        if (parts.isEmpty()) throw IOException(context.getString(R.string.dl_playlist_no_cues))
        parts.joinToString("\n\n")
    }

    private fun String.isPlaylist() = trimStart().startsWith("#EXTM3U")

    fun textOf(bytes: ByteArray, language: String? = null): String {
        val text = SubtitleCharset.decode(unwrap(bytes), SavedSubtitleRepository.normalizeLanguage(language))
        if (text.isBlank()) throw IOException(EMPTY_FILE)
        return text
    }

    /** Restricts `file:` reads to saved subtitles so cast proxy cannot read arbitrary device files. */
    private fun readSaved(url: String, language: String?): String {
        val file = File(URI(url)).canonicalFile
        val root = SavedSubtitleRepository.rootDirectory(context).canonicalPath + File.separator
        if (!file.path.startsWith(root) || file.extension.lowercase() !in SavedSubtitleRepository.FILE_EXTENSIONS) {
            throw IOException(context.getString(R.string.dl_not_saved_sub))
        }
        // Saved as UTF-8; decoding like any other file also covers copies kept in another charset.
        return SubtitleCharset.decode(file.readBytes(), SavedSubtitleRepository.normalizeLanguage(language))
    }

    private fun download(url: String, headers: Map<String, String>): ByteArray {
        val request = Request.Builder().url(url).apply { headers.forEach { (name, value) -> header(name, value) } }.build()
        return client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("Subtitle server returned HTTP ${response.code}")
            response.body.bytes()
        }
    }

    /** Detects zip and gzip by their magic bytes rather than trusting URLs or headers. */
    private fun unwrap(bytes: ByteArray): ByteArray = when {
        bytes.size > 4 && bytes[0] == 'P'.code.toByte() && bytes[1] == 'K'.code.toByte() && bytes[2] == 3.toByte() && bytes[3] == 4.toByte() ->
            largestSubtitleInZip(bytes)
        bytes.size > 2 && bytes[0] == 0x1f.toByte() && bytes[1] == 0x8b.toByte() ->
            GZIPInputStream(ByteArrayInputStream(bytes)).use { it.readBytes() }
        else -> bytes
    }

    private fun largestSubtitleInZip(bytes: ByteArray): ByteArray {
        var best: ByteArray? = null
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                val name = entry.name.lowercase()
                if (!entry.isDirectory && SUBTITLE_EXTENSIONS.any { name.endsWith(it) }) {
                    val content = zip.readBytes()
                    if (content.size > (best?.size ?: -1)) best = content
                }
            }
        }
        return best ?: throw IOException(context.getString(R.string.dl_no_sub_in_archive))
    }

    private companion object {
        val SUBTITLE_EXTENSIONS = listOf(".srt", ".vtt", ".ass", ".ssa")
        const val EMPTY_FILE = "Subtitle file is empty"
        const val MAX_PLAYLIST_SEGMENTS = 3_000
        const val PLAYLIST_PARALLELISM = 6
    }
}
