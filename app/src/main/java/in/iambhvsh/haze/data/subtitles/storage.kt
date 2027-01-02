package `in`.iambhvsh.haze.data.subtitles

import android.content.Context
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.remote.model.SubtitleDto
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException

/** A subtitle file kept on the device for one movie or episode. */
@Serializable
data class SavedSubtitle(
    val id: String,
    val fileName: String,
    /** ISO 639-1 when known. */
    val language: String? = null,
    val label: String,
    val release: String? = null,
    /** Where it came from: a subtitle site's name, or [SavedSubtitleRepository.IMPORTED]. */
    val origin: String? = null,
    /** The [SubtitleDto.id] it was saved from, so the same file is not listed twice. */
    val originId: String? = null,
    val isHearingImpaired: Boolean = false,
    val savedAt: Long = System.currentTimeMillis()
)

/** A subtitle the video's own stream offered, with the headers its host wants. */
@Serializable
data class StreamSubtitleCandidate(
    val subtitle: SubtitleDto,
    val headers: Map<String, String> = emptyMap()
)

internal const val SUBTITLE_INDEX_FILE = "index.json"
internal const val SUBTITLE_STREAM_FILE = "stream.json"

private val savedIndexSerializer = ListSerializer(SavedSubtitle.serializer())
private val streamCandidateSerializer = ListSerializer(StreamSubtitleCandidate.serializer())

internal fun readSubtitleIndex(json: Json, dir: File): List<SavedSubtitle> {
    val file = File(dir, SUBTITLE_INDEX_FILE)
    if (!file.exists()) return emptyList()
    return runCatching { json.decodeFromString(savedIndexSerializer, file.readText()) }
        .getOrDefault(emptyList())
        // A file deleted from outside the app should not stay listed.
        .filter { File(dir, it.fileName).exists() }
}

internal fun writeSubtitleIndex(context: Context, json: Json, dir: File, entries: List<SavedSubtitle>) {
    if (entries.isEmpty()) {
        // The stream's subtitle list stays; the folder goes only once nothing is left in it.
        File(dir, SUBTITLE_INDEX_FILE).delete()
        if (dir.listFiles().isNullOrEmpty()) dir.delete()
        return
    }
    val temp = File(dir, "$SUBTITLE_INDEX_FILE.tmp")
    temp.writeText(json.encodeToString(savedIndexSerializer, entries))
    if (!temp.renameTo(File(dir, SUBTITLE_INDEX_FILE))) {
        throw IOException(context.getString(R.string.dl_could_not_update_saved))
    }
}

internal fun readStreamCandidateList(json: Json, dir: File): List<StreamSubtitleCandidate> {
    val file = File(dir, SUBTITLE_STREAM_FILE)
    if (!file.exists()) return emptyList()
    return runCatching { json.decodeFromString(streamCandidateSerializer, file.readText()) }
        .getOrDefault(emptyList())
}

internal fun writeStreamCandidateList(
    context: Context,
    json: Json,
    dir: File,
    candidates: List<StreamSubtitleCandidate>
) {
    dir.mkdirs()
    val merged = (candidates + readStreamCandidateList(json, dir)).distinctBy { it.subtitle.url }
    val temp = File(dir, "$SUBTITLE_STREAM_FILE.tmp")
    temp.writeText(json.encodeToString(streamCandidateSerializer, merged))
    if (!temp.renameTo(File(dir, SUBTITLE_STREAM_FILE))) {
        throw IOException(context.getString(R.string.dl_could_not_record))
    }
}
