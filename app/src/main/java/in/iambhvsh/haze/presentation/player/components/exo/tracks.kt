@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.player.components.exo

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi

import android.app.Activity
import android.provider.Settings
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.type
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.TrackGroup
import androidx.media3.common.Tracks
import `in`.iambhvsh.haze.data.remote.model.SubtitleDto
import `in`.iambhvsh.haze.data.repository.OpenSubtitlesRepository
import `in`.iambhvsh.haze.data.repository.SubSourceRepository
import `in`.iambhvsh.haze.data.subtitles.SavedSubtitleRepository
import `in`.iambhvsh.haze.presentation.player.components.settings.AudioOption

/** The window's brightness override, or the system brightness when the window has none. */
internal fun currentBrightness(activity: Activity?): Float {
    val window = activity?.window ?: return 0.5f
    val override = window.attributes.screenBrightness
    if (override >= 0f) return override
    val system = runCatching {
        Settings.System.getInt(activity.contentResolver, Settings.System.SCREEN_BRIGHTNESS)
    }.getOrNull() ?: return 0.5f
    return (system / 255f).coerceIn(0f, 1f)
}

internal fun audioFormatKey(format: Format): String = listOf(
    format.id,
    format.label,
    format.language,
    format.codecs,
    format.channelCount.toString(),
    format.sampleRate.toString(),
    format.bitrate.toString()
).joinToString("|")

internal fun findAudioTrack(tracks: Tracks, option: AudioOption): Pair<TrackGroup, Int>? {
    val key = option.formatKey
    if (key != null) {
        for (group in tracks.groups) {
            if (group.type != C.TRACK_TYPE_AUDIO) continue
            for (trackIndex in 0 until group.length) {
                if (audioFormatKey(group.getTrackFormat(trackIndex)) == key) {
                    return group.mediaTrackGroup to trackIndex
                }
            }
        }
    }
    val indexed = tracks.groups.getOrNull(option.groupIndex) ?: return null
    if (indexed.type != C.TRACK_TYPE_AUDIO || option.trackIndex !in 0 until indexed.length) return null
    return indexed.mediaTrackGroup to option.trackIndex
}

/** English name for a real ISO 639 code (`ja`, `jpn`, `pt-BR`), or null for junk and `und`. */
internal fun displayLanguageOrNull(code: String): String? {
    val normalized = code.trim().replace('_', '-')
    if (!Regex("^[A-Za-z]{2,3}(-[A-Za-z0-9]{2,8})*$").matches(normalized)) return null
    if (normalized.equals("und", ignoreCase = true)) return null
    val name = java.util.Locale.forLanguageTag(normalized).getDisplayLanguage(java.util.Locale.getDefault())
    return name.takeIf { it.isNotBlank() && !it.equals(normalized, ignoreCase = true) }
}

/** Files the player can't read itself (compressed, or behind a download token); loaded on demand. */
internal fun SubtitleDto.isSideloadOnly(): Boolean =
    loadOnDemand || source == OpenSubtitlesRepository.SOURCE_NAME || source == SubSourceRepository.SOURCE_NAME ||
        source == SavedSubtitleRepository.SOURCE_NAME ||
        url.substringBefore('?').substringAfterLast('.').lowercase() in setOf("gz", "zip")

/** Caption size in picture-in-picture relative to the user's chosen size. */
internal const val PIP_CAPTION_SCALE = 0.55f

/** A remote's playback keys, which reach the player wherever the focus is. */
internal fun KeyEvent.isConfirmKey(): Boolean = when (nativeKeyEvent.keyCode) {
    android.view.KeyEvent.KEYCODE_DPAD_CENTER,
    android.view.KeyEvent.KEYCODE_ENTER,
    android.view.KeyEvent.KEYCODE_NUMPAD_ENTER -> true
    else -> false
}

internal fun KeyEvent.isMediaKey(): Boolean = when (nativeKeyEvent.keyCode) {
    android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
    android.view.KeyEvent.KEYCODE_MEDIA_PLAY,
    android.view.KeyEvent.KEYCODE_MEDIA_PAUSE,
    android.view.KeyEvent.KEYCODE_MEDIA_NEXT,
    android.view.KeyEvent.KEYCODE_MEDIA_FAST_FORWARD,
    android.view.KeyEvent.KEYCODE_MEDIA_REWIND -> true
    else -> false
}
