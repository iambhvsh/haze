@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package `in`.iambhvsh.haze.presentation.player.components.exo

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.media3.common.C
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.exoplayer.ExoPlayer
import `in`.iambhvsh.haze.data.remote.model.EpisodeDto
import `in`.iambhvsh.haze.data.settings.CaptionStyleSettings
import `in`.iambhvsh.haze.domain.model.WatchProgress
import `in`.iambhvsh.haze.presentation.player.ServersState
import `in`.iambhvsh.haze.presentation.player.session.SleepTimer
import io.github.ivorisnoob.smoothmotion.media3.SmoothMotion
import `in`.iambhvsh.haze.presentation.player.components.PlayerSettingsHost
import `in`.iambhvsh.haze.presentation.player.components.SourcesPageActions
import `in`.iambhvsh.haze.presentation.player.components.settings.PlayerSettingsActions
import `in`.iambhvsh.haze.presentation.player.components.settings.PlayerSettingsModel
import `in`.iambhvsh.haze.presentation.player.components.settings.PlayerSettingsPage
import `in`.iambhvsh.haze.presentation.player.components.settings.QualityOption
import `in`.iambhvsh.haze.presentation.player.components.settings.SUBTITLES_OFF
import `in`.iambhvsh.haze.presentation.player.components.settings.SubtitleOption

@Composable
internal fun PlayerSettingsOverlay(
    visible: Boolean,
    isFullscreen: Boolean,
    pageColors: ColorScheme,
    tvControls: Boolean,
    initialPage: PlayerSettingsPage,
    onDismiss: () -> Unit,
    model: PlayerSettingsModel,
    exoPlayer: ExoPlayer,
    sourceActions: SourcesPageActions,
    onQualitySelected: (QualityOption) -> Unit,
    onSpeedSelected: (Float) -> Unit,
    onSubtitleSelected: (SubtitleOption?) -> Unit,
    onCaptionSettingsChange: (CaptionStyleSettings) -> Unit,
    onSubtitleOffsetChange: (Long) -> Unit,
    onSleepTimerChange: (SleepTimer?) -> Unit,
    onEpisodeSelected: (EpisodeDto) -> Unit,
    onSmoothMotionToggle: (Boolean) -> Unit,
    onVolumeBoostChange: (Int) -> Unit,
    onZoomToFillChange: (Boolean) -> Unit,
    onAudioLanguageChosen: (String?) -> Unit
) {
    // In the page the settings are a sheet of the page, not something over the video.
    MaterialTheme(colorScheme = if (isFullscreen) MaterialTheme.colorScheme else pageColors) {
        PlayerSettingsHost(
            visible = visible,
            isFullscreen = isFullscreen,
            // TV: the D-pad variant renders the settings/side panel even before the
            // stream goes fullscreen, so no ModalBottomSheet is ever reachable there.
            tvControls = tvControls,
            initialPage = initialPage,
            onDismiss = onDismiss,
            model = model,
            actions = PlayerSettingsActions(
                sources = sourceActions,
                onQualitySelected = { option ->
                    onQualitySelected(option)
                    if (option.isAuto) {
                        // Reset to auto quality selection
                        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                            .buildUpon()
                            .clearVideoSizeConstraints()
                            .setMinVideoSize(0, 0)
                            .clearOverridesOfType(C.TRACK_TYPE_VIDEO)
                            .build()
                    } else {
                        // Constrain to selected resolution
                        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                            .buildUpon()
                            .setMaxVideoSize(option.width, option.height)
                            .setMinVideoSize(option.width, option.height)
                            .build()
                    }
                },
                onSpeedSelected = { speed ->
                    onSpeedSelected(speed)
                    exoPlayer.setPlaybackParameters(
                        exoPlayer.playbackParameters.withSpeed(speed)
                    )
                },
                onSubtitleSelected = onSubtitleSelected,
                onCaptionSettingsChange = onCaptionSettingsChange,
                onSubtitleOffsetChange = onSubtitleOffsetChange,
                onSleepTimerChange = onSleepTimerChange,
                onEpisodeSelected = onEpisodeSelected,
                onSmoothMotionToggle = onSmoothMotionToggle,
                onVolumeBoostChange = onVolumeBoostChange,
                onZoomToFillChange = onZoomToFillChange,
                onAudioSelected = { option ->
                    findAudioTrack(exoPlayer.currentTracks, option)?.let { (trackGroup, trackIndex) ->
                        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                            .buildUpon()
                            .setPreferredAudioLanguage(option.language)
                            .setOverrideForType(
                                TrackSelectionOverride(
                                    trackGroup,
                                    listOf(trackIndex)
                                )
                            )
                            .build()
                    }
                    onAudioLanguageChosen(option.language)
                }
            )
        )
    }
}

@Composable
internal fun HudSettingsOverlay(
    state: PlayerState,
    exoPlayer: ExoPlayer,
    pageColors: ColorScheme,
    isFullscreen: Boolean,
    dpadControls: Boolean,
    sourceLabel: String?,
    sourceSummary: String?,
    canChangeSource: Boolean,
    serversState: ServersState,
    sourceActions: SourcesPageActions,
    originalLanguage: String?,
    captionSettings: CaptionStyleSettings,
    sleepTimer: SleepTimer?,
    episodes: List<EpisodeDto>,
    currentEpisodeNumber: Int,
    episodeProgress: Map<Pair<Int, Int>, WatchProgress>,
    artworkUri: String?,
    smoothMotion: SmoothMotion?,
    volumeBoostPercent: Int,
    onPlaybackSpeedChanged: (Float) -> Unit,
    onCaptionSettingsChange: (CaptionStyleSettings) -> Unit,
    onSleepTimerChange: (SleepTimer?) -> Unit,
    onSubtitleLanguageChosen: (String) -> Unit,
    onAudioLanguageChosen: (String?) -> Unit,
    onEpisodeSelected: (EpisodeDto) -> Unit,
    onVolumeBoostChange: (Int) -> Unit
) {
    PlayerSettingsOverlay(
        visible = state.showSettingsDialog,
        isFullscreen = isFullscreen,
        pageColors = pageColors,
        tvControls = dpadControls,
        initialPage = state.settingsInitialPage,
        onDismiss = { state.showSettingsDialog = false },
        model = PlayerSettingsModel(
            sourceLabel, sourceSummary, canChangeSource, serversState, state.qualityOptions,
            state.selectedQuality, state.activeVideoHeight, state.playbackSpeed, state.subtitleOptions,
            state.selectedSubtitle, state.subtitleLoadingState, captionSettings, state.audioOptions,
            originalLanguage, state.subtitleOffsetMs, sleepTimer, episodes, currentEpisodeNumber,
            episodeProgress, smoothMotion, volumeBoostPercent, state.zoomToFill, state.canZoomToFill(), artworkUri
        ),
        exoPlayer = exoPlayer,
        sourceActions = sourceActions,
        onQualitySelected = { state.selectedQuality = it },
        onSpeedSelected = { speed -> state.playbackSpeed = speed; onPlaybackSpeedChanged(speed) },
        onSubtitleSelected = { option ->
            if (state.captionReplay != null) state.keepCaptions(exoPlayer)
            state.subtitleChoiceMade = true; state.applySubtitle(exoPlayer, option)
            (if (option == null) SUBTITLES_OFF else option.language)?.let(onSubtitleLanguageChosen)
            exoPlayer.play()
        },
        onCaptionSettingsChange = onCaptionSettingsChange,
        onSubtitleOffsetChange = { state.subtitleOffsetMs = it },
        onSleepTimerChange = onSleepTimerChange,
        onEpisodeSelected = onEpisodeSelected,
        onSmoothMotionToggle = { enabled -> smoothMotion?.enabled = enabled },
        onVolumeBoostChange = onVolumeBoostChange,
        onZoomToFillChange = { state.zoomToFill = it },
        onAudioLanguageChosen = onAudioLanguageChosen
    )
}
