package `in`.iambhvsh.haze.data.subtitles

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.remote.model.SubtitleDto
import `in`.iambhvsh.haze.domain.model.DownloadTarget
import `in`.iambhvsh.haze.domain.model.StreamSubtitle
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Offline subtitles saved per title/episode under `filesDir/subtitles` (decoded UTF-8 + `index.json`).
 * Keyed by title and episode so they apply to both downloads and streams.
 */
@Singleton
class SavedSubtitleRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val fetcher: SubtitleFetcher,
    private val json: Json
) {
    private val changes = MutableStateFlow(0L)
    private val writeLock = Mutex()

    fun observe(mediaType: String, tmdbId: Int, season: Int, episode: Int): Flow<List<SavedSubtitle>> {
        val dir = directory(mediaType, tmdbId, season, episode)
        return changes.map { readIndex(dir) }.distinctUntilChanged().flowOn(Dispatchers.IO)
    }

    fun observeCounts(): Flow<Map<String, Int>> = changes
        .map {
            rootDirectory(context).listFiles().orEmpty()
                .filter { it.isDirectory }
                .associate { it.name to readIndex(it).size }
                .filterValues { it > 0 }
        }
        .distinctUntilChanged()
        .flowOn(Dispatchers.IO)

    /** Caches stream subtitles so the Downloads sheet can offer them without re-resolving. */
    suspend fun rememberStreamSubtitles(
        mediaType: String,
        tmdbId: Int,
        season: Int,
        episode: Int,
        candidates: List<StreamSubtitleCandidate>
    ) = withContext(Dispatchers.IO) {
        if (candidates.isEmpty()) return@withContext
        val dir = directory(mediaType, tmdbId, season, episode)
        writeLock.withLock { writeStreamCandidateList(context, json, dir, candidates) }
    }

    suspend fun streamSubtitles(mediaType: String, tmdbId: Int, season: Int, episode: Int): List<StreamSubtitleCandidate> =
        withContext(Dispatchers.IO) { readStream(directory(mediaType, tmdbId, season, episode)) }

    fun toSubtitleDto(mediaType: String, tmdbId: Int, season: Int, episode: Int, saved: SavedSubtitle) = SubtitleDto(
        id = "saved_${saved.id}",
        url = Uri.fromFile(File(directory(mediaType, tmdbId, season, episode), saved.fileName)).toString(),
        display = saved.label,
        language = saved.language,
        isHearingImpaired = saved.isHearingImpaired,
        source = SOURCE_NAME,
        release = saved.release ?: saved.origin
    )

    suspend fun save(
        mediaType: String,
        tmdbId: Int,
        season: Int,
        episode: Int,
        subtitle: SubtitleDto,
        headers: Map<String, String> = emptyMap()
    ): SavedSubtitle = withContext(Dispatchers.IO) {
        val dir = directory(mediaType, tmdbId, season, episode)
        readIndex(dir).firstOrNull { it.originId == subtitle.id }?.let { return@withContext it }
        val text = fetcher.fetchText(subtitle.url, headers, subtitle.language)
        if (parseSubtitles(text).isEmpty()) {
            throw IOException(
                if (text.trimStart().startsWith("<")) {
                    "the source sent a web page instead of subtitles (the link may have expired)"
                } else {
                    "that file has no readable subtitles"
                }
            )
        }
        add(
            dir,
            text,
            SavedSubtitle(
                id = newId(),
                fileName = "",
                language = subtitle.language,
                label = subtitle.display ?: subtitle.language?.let { languageName(it) } ?: "Subtitles",
                release = subtitle.release,
                origin = subtitle.source,
                originId = subtitle.id,
                isHearingImpaired = subtitle.isHearingImpaired
            )
        )
    }

    suspend fun import(mediaType: String, tmdbId: Int, season: Int, episode: Int, uri: Uri): SavedSubtitle =
        withContext(Dispatchers.IO) {
            val resolver = context.contentResolver
            val name = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            } ?: uri.lastPathSegment.orEmpty()
            val bytes = resolver.openInputStream(uri)?.use { input ->
                val buffer = input.readNBytesCompat(MAX_IMPORT_BYTES + 1)
                if (buffer.size > MAX_IMPORT_BYTES) throw IOException(context.getString(R.string.dl_sub_too_large))
                buffer
            } ?: throw IOException(context.getString(R.string.dl_could_not_open_file))
            val baseName = name.substringBeforeLast('.').ifBlank { "Subtitles" }
            val language = guessLanguage(baseName)
            val text = fetcher.textOf(bytes, language)
            if (parseSubtitles(text).isEmpty()) throw IOException(context.getString(R.string.dl_no_sub_in_file))

            add(
                directory(mediaType, tmdbId, season, episode),
                text,
                SavedSubtitle(
                    id = newId(),
                    fileName = "",
                    language = language,
                    label = language?.let { languageName(it) } ?: baseName,
                    release = baseName.takeIf { language != null },
                    origin = IMPORTED,
                    isHearingImpaired = subtitleTokens(baseName).any { it in HEARING_IMPAIRED_TAGS && !(it == "hi" && language == "hi") }
                )
            )
        }

    suspend fun delete(mediaType: String, tmdbId: Int, season: Int, episode: Int, id: String) = withContext(Dispatchers.IO) {
        val dir = directory(mediaType, tmdbId, season, episode)
        writeLock.withLock {
            val index = readIndex(dir)
            val removed = index.firstOrNull { it.id == id } ?: return@withLock
            File(dir, removed.fileName).delete()
            writeIndex(dir, index - removed)
        }
        changes.update { it + 1 }
    }

    suspend fun deleteAll(mediaType: String, tmdbId: Int, season: Int, episode: Int) = withContext(Dispatchers.IO) {
        writeLock.withLock { directory(mediaType, tmdbId, season, episode).deleteRecursively() }
        changes.update { it + 1 }
    }

    fun fileFor(mediaType: String, tmdbId: Int, season: Int, episode: Int, saved: SavedSubtitle): File =
        File(directory(mediaType, tmdbId, season, episode), saved.fileName)

    private suspend fun add(dir: File, text: String, entry: SavedSubtitle): SavedSubtitle = withContext(Dispatchers.IO) {
        val saved = entry.copy(fileName = "${entry.id}.${subtitleExtensionFor(text)}")
        writeLock.withLock {
            dir.mkdirs()
            File(dir, saved.fileName).writeText(text)
            writeIndex(dir, readIndex(dir) + saved)
        }
        changes.update { it + 1 }
        saved
    }

    private fun readIndex(dir: File): List<SavedSubtitle> = readSubtitleIndex(json, dir)

    private fun readStream(dir: File): List<StreamSubtitleCandidate> = readStreamCandidateList(json, dir)

    private fun writeIndex(dir: File, entries: List<SavedSubtitle>) =
        writeSubtitleIndex(context, json, dir, entries)

    private fun directory(mediaType: String, tmdbId: Int, season: Int, episode: Int) =
        File(rootDirectory(context), keyFor(mediaType, tmdbId, season, episode))

    private fun newId() = UUID.randomUUID().toString().replace("-", "").take(12)

    companion object {
        const val SOURCE_NAME = "Saved"
        const val IMPORTED = "Imported"
        private const val MAX_IMPORT_BYTES = 5 * 1024 * 1024

        val COMMON_LANGUAGES = COMMON_SUBTITLE_LANGUAGES

        /** Excludes JSON metadata files from [SubtitleFetcher] local reads. */
        val FILE_EXTENSIONS = setOf("srt", "vtt", "ass")

        fun streamCandidates(
            providerName: String?,
            subtitles: List<StreamSubtitle>,
            serverHeaders: Map<String, String>
        ): List<StreamSubtitleCandidate> = buildStreamSubtitleCandidates(providerName, subtitles, serverHeaders)

        fun normalizeLanguage(raw: String?): String? = normalizeSubtitleLanguage(raw)

        fun rootDirectory(context: Context) = File(context.filesDir, "subtitles")

        /** Matches download IDs (movies use season 1, episode 1). */
        fun keyFor(mediaType: String, tmdbId: Int, season: Int, episode: Int): String =
            if (mediaType == "movie") {
                DownloadTarget.downloadIdFor(mediaType, tmdbId, 1, 1)
            } else {
                DownloadTarget.downloadIdFor(mediaType, tmdbId, season, episode)
            }

        fun languageName(code: String): String = subtitleLanguageName(code)

        internal fun guessLanguage(fileName: String): String? = guessSubtitleLanguage(fileName)
    }
}
