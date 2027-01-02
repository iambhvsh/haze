@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.player.components.settings

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.filled.Speed
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.remote.model.EpisodeDto
import `in`.iambhvsh.haze.data.settings.CaptionStyleSettings
import `in`.iambhvsh.haze.domain.model.WatchProgress
import `in`.iambhvsh.haze.presentation.player.ServersState
import `in`.iambhvsh.haze.presentation.player.session.SleepTimer
import `in`.iambhvsh.haze.presentation.player.sourceSummary
import io.github.ivorisnoob.smoothmotion.media3.SmoothMotion
import java.util.Locale
import `in`.iambhvsh.haze.presentation.player.components.SourcesPageActions

data class QualityOption(
    val label: String,
    val width: Int,
    val height: Int,
    val bitrate: Int = -1,
    val isAuto: Boolean = false,
    val codec: String? = null
)

data class SubtitleOption(
    val label: String,
    val trackIndex: Int,
    val groupIndex: Int,
    val isDisabled: Boolean = false,
    val url: String? = null,
    val subLabel: String? = null,
    val language: String? = null,
    /** Overrides stream headers when the subtitle host requires its own. */
    val headers: Map<String, String> = emptyMap()
)

const val SUBTITLES_OFF = "off"

enum class SubtitleLoadingState { IDLE, LOADING, SUCCESS, ERROR }

data class AudioOption(
    val label: String,
    val language: String?,
    val groupIndex: Int,
    val trackIndex: Int,
    val detail: String?,
    val isSelected: Boolean,
    val formatKey: String? = null
)

// Compared as ISO 639-2 because streams mix `jpn` with TMDB's `ja`.
enum class AudioKind(val label: String, @StringRes val labelRes: Int) {
    ORIGINAL("Original", R.string.player_original),
    DUB("Dub", R.string.player_dub)
}

fun AudioOption.kind(originalLanguage: String?): AudioKind? {
    val track = language?.takeUnless { it.isBlank() || it == "und" } ?: return null
    val original = originalLanguage?.takeUnless { it.isBlank() } ?: return null
    return if (iso3(track) == iso3(original)) AudioKind.ORIGINAL else AudioKind.DUB
}

fun sameLanguage(a: String?, b: String?): Boolean {
    if (a.isNullOrBlank() || b.isNullOrBlank()) return false
    return iso3(a) == iso3(b)
}

private fun iso3(code: String): String =
    runCatching { Locale.forLanguageTag(code.replace('_', '-')).isO3Language }
        .getOrNull()
        ?.takeIf { it.isNotBlank() }
        ?: code.lowercase()

enum class PlayerSettingsPage(val title: String, @StringRes val titleRes: Int) {
    MAIN("Playback", R.string.st_playback),
    SOURCES("Sources", R.string.sheet_sources),
    AUDIO("Audio", R.string.sheet_audio),
    VOLUME_BOOST("Volume boost", R.string.sheet_volume_boost),
    QUALITY("Quality", R.string.sheet_quality),
    SPEED("Speed", R.string.sheet_speed),
    SUBTITLES("Subtitles", R.string.sheet_subtitles),
    CAPTIONS("Caption style", R.string.sheet_caption_style),
    SLEEP("Sleep timer", R.string.sheet_sleep_timer),
    EPISODES("Episodes", R.string.details_episodes)
}

val SPEED_OPTIONS = listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)

class PlayerSettingsModel(
    val sourceLabel: String?,
    val sourceSummary: String?,
    val canChangeSource: Boolean,
    val serversState: ServersState,
    val qualityOptions: List<QualityOption>,
    val selectedQuality: QualityOption?,
    val activeVideoHeight: Int,
    val currentSpeed: Float,
    val subtitleOptions: List<SubtitleOption>,
    val selectedSubtitle: SubtitleOption?,
    val subtitleLoadingState: SubtitleLoadingState,
    val captionSettings: CaptionStyleSettings,
    val audioOptions: List<AudioOption>,
    val originalLanguage: String?,
    /** Positive shifts sideloaded cues later. */
    val subtitleOffsetMs: Long = 0L,
    val sleepTimer: SleepTimer? = null,
    val episodes: List<EpisodeDto> = emptyList(),
    val currentEpisode: Int = 0,
    val episodeProgress: Map<Pair<Int, Int>, WatchProgress> = emptyMap(),
    val smoothMotion: SmoothMotion? = null,
    val volumeBoostPercent: Int = 100,
    val zoomToFill: Boolean = false,
    val zoomToFillAvailable: Boolean = false,
    val artwork: String? = null
)

class PlayerSettingsActions(
    val sources: SourcesPageActions,
    val onQualitySelected: (QualityOption) -> Unit,
    val onSpeedSelected: (Float) -> Unit,
    val onSubtitleSelected: (SubtitleOption?) -> Unit,
    val onCaptionSettingsChange: (CaptionStyleSettings) -> Unit,
    val onAudioSelected: (AudioOption) -> Unit,
    val onSubtitleOffsetChange: (Long) -> Unit = {},
    val onSleepTimerChange: (SleepTimer?) -> Unit = {},
    val onEpisodeSelected: (EpisodeDto) -> Unit = {},
    val onSmoothMotionToggle: ((Boolean) -> Unit)? = null,
    val onVolumeBoostChange: (Int) -> Unit = {},
    val onZoomToFillChange: (Boolean) -> Unit = {}
)
