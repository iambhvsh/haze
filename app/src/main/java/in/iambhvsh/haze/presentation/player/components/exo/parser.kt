@file:OptIn(androidx.media3.common.util.UnstableApi::class)

package `in`.iambhvsh.haze.presentation.player.components.exo

import android.content.Context
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Tracks
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.remote.model.SubtitleDto
import `in`.iambhvsh.haze.data.subtitles.isStoryboardSubtitleTrack
import java.util.Locale
import `in`.iambhvsh.haze.presentation.player.components.settings.AudioOption
import `in`.iambhvsh.haze.presentation.player.components.settings.QualityOption
import `in`.iambhvsh.haze.presentation.player.components.settings.SubtitleOption

internal data class ParsedPlayerTracks(
    val qualities: List<QualityOption>,
    val audios: List<AudioOption>,
    val rawAudios: List<AudioOption>,
    val subtitles: List<SubtitleOption>
)

internal fun parseExoPlayerTracks(
    tracks: Tracks,
    remoteSubtitles: List<SubtitleDto>,
    context: Context,
    autoQualityLabel: String,
    externalSourceLabel: String
): ParsedPlayerTracks {
    val qualities = mutableListOf(QualityOption(label = autoQualityLabel, width = 0, height = 0, isAuto = true))
    val subtitles = mutableListOf<SubtitleOption>()
    val audios = mutableListOf<AudioOption>()

    for (groupIndex in 0 until tracks.groups.size) {
        val group = tracks.groups[groupIndex]
        when (group.type) {
            C.TRACK_TYPE_VIDEO -> {
                for (trackIndex in 0 until group.length) {
                    val format = group.getTrackFormat(trackIndex)
                    if (format.height > 0) {
                        val label = "${format.height}p"
                        val codec = format.codecs?.takeIf { it.isNotBlank() }
                        if (qualities.none { it.label == label && it.codec == codec }) {
                            qualities.add(QualityOption(label, format.width, format.height, format.bitrate, codec = codec))
                        }
                    }
                }
            }
            C.TRACK_TYPE_AUDIO -> {
                for (trackIndex in 0 until group.length) {
                    if (!group.isTrackSupported(trackIndex)) continue
                    val format = group.getTrackFormat(trackIndex)
                    Log.d(
                        "PlayerAudio",
                        "track g=$groupIndex t=$trackIndex id=${format.id} lang=${format.language} " +
                            "label=${format.label} channels=${format.channelCount} codecs=${format.codecs}"
                    )
                    val languageName = format.language?.let(::displayLanguageOrNull)
                    val language = format.language.takeIf { languageName != null }
                    val channels = when (format.channelCount) {
                        1 -> "Mono"
                        2 -> "Stereo"
                        6 -> "5.1"
                        8 -> "7.1"
                        else -> null
                    }
                    audios += AudioOption(
                        label = languageName
                            ?: format.label?.takeIf { it.any(Char::isLetter) }
                            ?: if (group.length == 1 && audios.isEmpty()) context.getString(R.string.track_default) else context.getString(R.string.track_number, audios.size + 1),
                        language = language,
                        groupIndex = groupIndex,
                        trackIndex = trackIndex,
                        detail = listOfNotNull(format.label?.takeIf { languageName != null && it != languageName }, channels)
                            .joinToString(" · ").ifEmpty { null },
                        isSelected = group.isTrackSelected(trackIndex),
                        formatKey = audioFormatKey(format)
                    )
                }
            }
            C.TRACK_TYPE_TEXT -> {
                for (trackIndex in 0 until group.length) {
                    val format = group.getTrackFormat(trackIndex)
                    val trackId = format.id ?: "none"
                    val remoteMatch = remoteSubtitles.find { it.id == trackId || trackId.endsWith(":${it.id}") }
                    if (isStoryboardSubtitleTrack(remoteMatch?.url, format.label ?: remoteMatch?.display, format.id)) continue
                    val formatLabel = format.label
                    val formatLanguage = format.language
                    val label = when {
                        remoteMatch != null -> remoteMatch.display ?: remoteMatch.language?.uppercase() ?: displayLanguageOrNull("en").orEmpty()
                        formatLabel == "English (Extracted)" || trackId == "extracted" -> context.getString(R.string.track_extracted)
                        formatLabel != null -> formatLabel
                        formatLanguage != null -> {
                            val display = Locale.forLanguageTag(formatLanguage.replace("_", "-")).getDisplayLanguage(Locale.getDefault())
                            if (display.isNotEmpty() && !display.equals(formatLanguage, ignoreCase = true)) display else formatLanguage.uppercase()
                        }
                        else -> context.getString(R.string.track_number, subtitles.size + 1)
                    }
                    subtitles.add(
                        SubtitleOption(
                            label = label,
                            trackIndex = trackIndex,
                            groupIndex = groupIndex,
                            url = remoteMatch?.url,
                            subLabel = remoteMatch?.let { "${it.release ?: ""} (${it.source ?: ""})".trim() }.takeIf { it?.isNotEmpty() == true },
                            language = remoteMatch?.language ?: format.language,
                            headers = remoteMatch?.headers.orEmpty()
                        )
                    )
                }
            }
        }
    }

    for (remote in remoteSubtitles) {
        if (isStoryboardSubtitleTrack(remote.url, remote.display, remote.id)) continue
        if (subtitles.none { it.url == remote.url }) {
            subtitles.add(
                SubtitleOption(
                    label = remote.display ?: remote.language?.uppercase() ?: displayLanguageOrNull("en").orEmpty(),
                    trackIndex = -1,
                    groupIndex = -1,
                    url = remote.url,
                    subLabel = "${remote.release ?: ""} (${remote.source ?: externalSourceLabel})".trim(),
                    language = remote.language,
                    headers = remote.headers
                )
            )
        }
    }

    val sortedQualities = listOf(qualities.first()) + qualities.drop(1).sortedByDescending { it.height }
    val dedupedAudios = audios.groupBy { it.label to it.detail }.map { (_, same) -> same.firstOrNull { it.isSelected } ?: same.first() }
    return ParsedPlayerTracks(sortedQualities, dedupedAudios, audios, subtitles)
}
