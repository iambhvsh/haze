@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.player.components.exo

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.res.stringResource
import androidx.media3.common.C
import androidx.media3.exoplayer.ExoPlayer
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.remote.model.EpisodeDto
import `in`.iambhvsh.haze.data.settings.CaptionStyleSettings
import `in`.iambhvsh.haze.domain.model.SkipSegment
import `in`.iambhvsh.haze.domain.model.WatchProgress
import `in`.iambhvsh.haze.presentation.player.ServersState
import `in`.iambhvsh.haze.presentation.player.session.SleepTimer
import `in`.iambhvsh.haze.presentation.player.session.StreamConnection
import io.github.ivorisnoob.smoothmotion.media3.SmoothMotion
import `in`.iambhvsh.haze.presentation.player.components.EpisodeStrip
import `in`.iambhvsh.haze.presentation.player.components.PlayerControls
import `in`.iambhvsh.haze.presentation.player.components.SourcesPageActions
import `in`.iambhvsh.haze.presentation.player.components.TvPlayerControls
import `in`.iambhvsh.haze.presentation.player.components.captionForReplay
import `in`.iambhvsh.haze.presentation.player.components.lighterQuality
import `in`.iambhvsh.haze.presentation.player.components.settings.PlayerSettingsPage
import `in`.iambhvsh.haze.presentation.player.components.settings.qualityDisplayLabel
import `in`.iambhvsh.haze.presentation.player.components.touch.VideoTheme

@Composable
internal fun BoxScope.PlayerHud(
    state: PlayerState,
    exoPlayer: ExoPlayer,
    dpad: DpadFocusState,
    haptics: HapticFeedback,
    reduceMotion: Boolean,
    showLoading: Boolean,
    fittingSegments: List<SkipSegment>,
    activeSegment: SkipSegment?,
    skipVisible: Boolean,
    title: String,
    subtitle: String,
    sourceLabel: String?,
    sourceSummary: String?,
    canChangeSource: Boolean,
    serversState: ServersState,
    sourceActions: SourcesPageActions,
    dpadControls: Boolean,
    isFullscreen: Boolean,
    isRotationLocked: Boolean,
    isInPictureInPicture: Boolean,
    upNextVisible: Boolean,
    showSkipButton: Boolean,
    connection: StreamConnection,
    lighterSourceQuality: String?,
    seekStepSeconds: Int,
    originalLanguage: String?,
    preferredSubtitleLanguage: String?,
    captionSettings: CaptionStyleSettings,
    sleepTimer: SleepTimer?,
    episodes: List<EpisodeDto>,
    currentEpisodeNumber: Int,
    episodeProgress: Map<Pair<Int, Int>, WatchProgress>,
    artworkUri: String?,
    smoothMotion: SmoothMotion?,
    volumeBoostPercent: Int,
    resumedFromMs: Long?,
    onBackClick: () -> Unit,
    onFullscreenToggle: () -> Unit,
    onRotationLockToggle: () -> Unit,
    onNextClick: (() -> Unit)?,
    onCastClick: (() -> Unit)?,
    onPictureInPictureClick: (() -> Unit)?,
    onUseLighterSource: () -> Unit,
    onPlaybackSpeedChanged: (Float) -> Unit,
    onCaptionSettingsChange: (CaptionStyleSettings) -> Unit,
    onSleepTimerChange: (SleepTimer?) -> Unit,
    onSubtitleLanguageChosen: (String) -> Unit,
    onAudioLanguageChosen: (String?) -> Unit,
    onEpisodeSelected: (EpisodeDto) -> Unit,
    onVolumeBoostChange: (Int) -> Unit,
    onPlayFromStart: () -> Unit,
    onHandleDpadKey: (KeyEvent) -> Boolean
) {
    val lighterQuality = remember(state.qualityOptions, state.selectedQuality, state.activeVideoHeight) {
        lighterQuality(state.qualityOptions, state.selectedQuality, state.activeVideoHeight)
    }
    val pageColors = MaterialTheme.colorScheme
    VideoTheme(enabled = !dpadControls) {
        GestureLevelOverlays(
            showBrightnessOverlay = state.showBrightnessOverlay, brightness = state.brightness,
            showVolumeOverlay = state.showVolumeOverlay, volume = state.volume,
            showScaleFeedback = state.showScaleFeedback, videoScale = state.videoScale
        )

        val displaySubtitleText = remember(
            state.currentTime,
            state.selectedSubtitle,
            state.currentSubtitleText,
            state.manualCues,
            state.subtitleOffsetMs
        ) {
            val activeSubtitle = state.selectedSubtitle
            when {
                activeSubtitle == null || activeSubtitle.isDisabled -> ""
                state.manualCues.isNotEmpty() -> {
                    val cueTime = state.currentTime - state.subtitleOffsetMs
                    state.manualCues.find { cueTime in it.startMs..it.endMs }?.text ?: ""
                }
                else -> state.currentSubtitleText
            }
        }

        PlayerCaptionOverlay(
            text = displaySubtitleText, captionSettings = captionSettings,
            isInPictureInPicture = isInPictureInPicture, dpadControls = dpadControls,
            isFullscreen = isFullscreen, areControlsVisible = state.areControlsVisible,
            isLocked = state.isLocked, touchHeaderHeight = state.touchHeaderHeight,
            touchFooterHeight = state.touchFooterHeight, reduceMotion = reduceMotion
        )

        val replayOption = remember(state.subtitleOptions, state.audioOptions, state.selectedSubtitle, state.captionReplay, preferredSubtitleLanguage) {
            state.captionReplay?.option ?: if (state.selectedSubtitle?.isDisabled == false) null
            else captionForReplay(state.subtitleOptions, preferredSubtitleLanguage, state.audioOptions.firstOrNull { it.isSelected }?.language)
        }

        if (dpadControls) TvPlayerControls(
            isVisible = state.areControlsVisible && !isInPictureInPicture && !upNextVisible,
            isPlaying = state.isPlaying, isBuffering = showLoading, title = title, subtitle = subtitle,
            sourceLabel = sourceLabel, qualityLabel = qualityDisplayLabel(state.selectedQuality, state.activeVideoHeight),
            hasSubtitles = state.subtitleOptions.isNotEmpty(), subtitlesEnabled = state.selectedSubtitle?.isDisabled == false,
            currentTime = state.currentTime, totalTime = state.totalTime, seekStepSeconds = seekStepSeconds,
            videoScale = state.videoScale,
            onPauseToggle = { if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play() },
            onForward = { state.seekStep(exoPlayer, 1, seekStepSeconds, haptics) },
            onRewind = { state.seekStep(exoPlayer, -1, seekStepSeconds, haptics) },
            onNextClick = onNextClick,
            onSubtitlesClick = { state.settingsInitialPage = PlayerSettingsPage.SUBTITLES; state.showSettingsDialog = true; state.areControlsVisible = false },
            onSourcesClick = { state.settingsInitialPage = PlayerSettingsPage.SOURCES; state.showSettingsDialog = true; state.areControlsVisible = false },
            onQualityClick = { state.settingsInitialPage = PlayerSettingsPage.QUALITY; state.showSettingsDialog = true; state.areControlsVisible = false },
            onSettingsClick = { state.settingsInitialPage = PlayerSettingsPage.MAIN; state.showSettingsDialog = true; state.areControlsVisible = false },
            onVideoScaleClick = {
                val next = state.videoScale.next()
                if (next != VideoScale.ZOOM || state.videoAspect == null || state.canZoomToFill()) state.changeVideoScale(next)
                else state.changeVideoScale(next.next())
            },
            onInteraction = { state.controlsInteraction++ },
            playFocusRequester = dpad.controlsFocusRequester,
            skipFocusRequester = dpad.skipFocusRequester.takeIf { skipVisible }
        ) else PlayerControls(
            isVisible = state.areControlsVisible && !isInPictureInPicture && !state.isLocked,
            isPlaying = state.isPlaying, isBuffering = showLoading, title = title, subtitle = subtitle,
            sourceLabel = sourceLabel, qualityLabel = qualityDisplayLabel(state.selectedQuality, state.activeVideoHeight),
            hasSubtitles = state.subtitleOptions.isNotEmpty(), subtitlesEnabled = state.selectedSubtitle?.isDisabled == false,
            onReplayWithCaptions = replayOption?.let { option -> { state.replayWithCaptions(exoPlayer, option, haptics) } },
            currentTime = state.currentTime, totalTime = state.totalTime, playbackSpeed = state.playbackSpeed,
            bufferedFraction = state.bufferPercentage / 100f,
            skipSegments = if (showSkipButton) fittingSegments else emptyList(),
            onChromeInteraction = { state.chromeInteraction = it },
            onHeaderHeight = { state.touchHeaderHeight = it }, onFooterHeight = { state.touchFooterHeight = it },
            onPauseToggle = { if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play(); state.areControlsVisible = true },
            onSeek = { position -> exoPlayer.seekTo(position); state.currentTime = position; state.areControlsVisible = true },
            onForward = { state.seekTouch = null; state.seekStep(exoPlayer, 1, seekStepSeconds, haptics); state.areControlsVisible = true },
            onRewind = { state.seekTouch = null; state.seekStep(exoPlayer, -1, seekStepSeconds, haptics); state.areControlsVisible = true },
            onEpisodesClick = if (isFullscreen && episodes.size > 1) { { state.showEpisodeStrip = true; state.areControlsVisible = false } } else null,
            onNextClick = onNextClick,
            onSettingsClick = { state.settingsInitialPage = PlayerSettingsPage.MAIN; state.showSettingsDialog = true; state.areControlsVisible = false },
            onSourcesClick = { state.settingsInitialPage = PlayerSettingsPage.SOURCES; state.showSettingsDialog = true; state.areControlsVisible = false },
            onQualityClick = { state.settingsInitialPage = PlayerSettingsPage.QUALITY; state.showSettingsDialog = true; state.areControlsVisible = false },
            onSubtitlesClick = { state.settingsInitialPage = PlayerSettingsPage.SUBTITLES; state.showSettingsDialog = true; state.areControlsVisible = false },
            isFullscreen = isFullscreen,
            onFullscreenToggle = { onFullscreenToggle(); state.areControlsVisible = true },
            onLockClick = {
                state.isLocked = true; state.areControlsVisible = false; state.showSettingsDialog = false
                state.revealUnlockButton(); state.showLockedPill = true; state.lockedPillSequence++
            },
            isRotationLocked = isRotationLocked,
            onRotationLockToggle = { onRotationLockToggle(); state.areControlsVisible = true },
            seekStepSeconds = seekStepSeconds, videoScale = state.videoScale,
            onVideoScaleClick = {
                val next = state.videoScale.next()
                if (next != VideoScale.ZOOM || state.videoAspect == null || state.canZoomToFill()) state.changeVideoScale(next)
                else haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                state.areControlsVisible = true
            },
            onCastClick = onCastClick,
            onPictureInPictureClick = onPictureInPictureClick?.let { enter -> { state.areControlsVisible = false; enter() } },
            controlsFocusRequester = dpad.controlsFocusRequester.takeIf { dpadControls },
            onBackClick = onBackClick
        )

        SeekFeedbackOverlay(dpadControls, isFullscreen, state.seekFeedbackDirection, state.seekFeedbackSequence, state.seekStackSeconds, state.seekTouch)
        SpeedBoostPill(visible = state.isSpeedBoosted, boostSpeed = state.boostSpeed)
        CaptionReplayOverlay(
            visible = state.captionReplay != null && !state.isLocked && !isInPictureInPicture && !state.isSpeedBoosted,
            areControlsVisible = state.areControlsVisible, touchHeaderHeight = state.touchHeaderHeight,
            state = state.subtitleLoadingState,
            onKeep = { state.captionReplay?.option?.language?.let(onSubtitleLanguageChosen); state.keepCaptions(exoPlayer) }
        )
        ConnectionNoteOverlays(
            connection = connection, isInPictureInPicture = isInPictureInPicture,
            areControlsVisible = state.areControlsVisible, touchHeaderHeight = state.touchHeaderHeight,
            offerLighter = state.offerLighter, lighterLabel = lighterQuality?.label ?: lighterSourceQuality,
            dpadControls = dpadControls, isLocked = state.isLocked, captionReplayActive = state.captionReplay != null,
            onUseLighter = {
                state.offerLighter = false
                if (lighterQuality != null) {
                    state.selectedQuality = lighterQuality
                    exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters.buildUpon()
                        .clearOverridesOfType(C.TRACK_TYPE_VIDEO).setMinVideoSize(0, 0)
                        .setMaxVideoSize(lighterQuality.width, lighterQuality.height).build()
                } else onUseLighterSource()
            }
        )
        LockOverlays(state.isLocked, state.showUnlockButton, state.unlockButtonSequence, state.showLockedPill, haptics, state::unlockScreen) { state.showUnlockButton = false }
        PlayPauseFeedbackOverlay(visible = state.showPlayPauseFeedback, isPlaying = state.isPlaying)
        ScrubPreviewOverlay(state.isScrubbing, state.scrubTargetMs, state.scrubTargetMs - state.scrubStartMs, exoPlayer.duration.coerceAtLeast(0L), isFullscreen)

        ResumePositionChip(
            visible = state.showResumeChip && !state.isLocked,
            dpadControls = dpadControls, isFullscreen = isFullscreen,
            areControlsVisible = state.areControlsVisible, touchFooterHeight = state.touchFooterHeight,
            resumedFromMs = resumedFromMs,
            onPlayFromStart = { state.showResumeChip = false; state.currentTime = 0L; onPlayFromStart() }
        )

        val skipLabel = activeSegment?.let { stringResource(it.type.labelRes) } ?: stringResource(R.string.player_skip_seconds, MANUAL_SKIP_MS / 1_000)
        SkipSegmentButton(
            skipVisible, dpadControls, isFullscreen, state.areControlsVisible, state.touchFooterHeight, skipLabel,
            dpad.skipFocusRequester, dpad.onSkipFocusedChange, { state.controlsInteraction++ }, onHandleDpadKey
        ) {
            state.controlsInteraction++
            val rawTarget = activeSegment?.endMs ?: (exoPlayer.currentPosition + MANUAL_SKIP_MS)
            val duration = exoPlayer.duration
            val target = if (duration > 0L) rawTarget.coerceIn(0L, duration) else rawTarget.coerceAtLeast(0L)
            exoPlayer.seekTo(target)
            state.currentTime = target
            if (activeSegment == null) state.manualSkipUsed = true
        }

        BufferingOverlay(visible = showLoading && !state.areControlsVisible && !isInPictureInPicture, sourceLabel = sourceLabel)
        if (!dpadControls) EpisodeStrip(
            visible = state.showEpisodeStrip && !isInPictureInPicture, episodes = episodes,
            currentEpisode = currentEpisodeNumber, progress = episodeProgress,
            onSelect = { picked -> state.showEpisodeStrip = false; onEpisodeSelected(picked) },
            onDismiss = { state.showEpisodeStrip = false }
        )

        HudSettingsOverlay(
            state = state, exoPlayer = exoPlayer, pageColors = pageColors,
            isFullscreen = isFullscreen, dpadControls = dpadControls,
            sourceLabel = sourceLabel, sourceSummary = sourceSummary,
            canChangeSource = canChangeSource, serversState = serversState,
            sourceActions = sourceActions, originalLanguage = originalLanguage,
            captionSettings = captionSettings, sleepTimer = sleepTimer,
            episodes = episodes, currentEpisodeNumber = currentEpisodeNumber,
            episodeProgress = episodeProgress, artworkUri = artworkUri,
            smoothMotion = smoothMotion, volumeBoostPercent = volumeBoostPercent,
            onPlaybackSpeedChanged = onPlaybackSpeedChanged,
            onCaptionSettingsChange = onCaptionSettingsChange,
            onSleepTimerChange = onSleepTimerChange,
            onSubtitleLanguageChosen = onSubtitleLanguageChosen,
            onAudioLanguageChosen = onAudioLanguageChosen,
            onEpisodeSelected = onEpisodeSelected,
            onVolumeBoostChange = onVolumeBoostChange
        )
    }
}
