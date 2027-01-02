@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.player.components

import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.stringResource
import androidx.media3.common.PlaybackException
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.remote.model.EpisodeDto
import `in`.iambhvsh.haze.data.remote.model.SubtitleDto
import `in`.iambhvsh.haze.data.settings.CaptionStyleSettings
import `in`.iambhvsh.haze.data.settings.VideoGestureCustomization
import `in`.iambhvsh.haze.domain.model.SkipSegment
import `in`.iambhvsh.haze.domain.model.WatchProgress
import `in`.iambhvsh.haze.domain.model.forDuration
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import `in`.iambhvsh.haze.presentation.player.ServersState
import `in`.iambhvsh.haze.presentation.player.session.LocalVideoFlight
import `in`.iambhvsh.haze.presentation.player.session.SleepTimer
import `in`.iambhvsh.haze.presentation.player.session.StreamConnection
import `in`.iambhvsh.haze.presentation.player.session.leftBehind
import io.github.ivorisnoob.smoothmotion.media3.SmoothMotion
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds
import `in`.iambhvsh.haze.presentation.player.components.exo.MANUAL_SKIP_MS
import `in`.iambhvsh.haze.presentation.player.components.exo.MANUAL_SKIP_WINDOW_MS
import `in`.iambhvsh.haze.presentation.player.components.exo.PlayerEffects
import `in`.iambhvsh.haze.presentation.player.components.exo.PlayerHud
import `in`.iambhvsh.haze.presentation.player.components.exo.PlayerSurface
import `in`.iambhvsh.haze.presentation.player.components.exo.buildGestureHandlers
import `in`.iambhvsh.haze.presentation.player.components.exo.findActivity
import `in`.iambhvsh.haze.presentation.player.components.exo.handlePlayerDpadKey
import `in`.iambhvsh.haze.presentation.player.components.exo.playerGestures
import `in`.iambhvsh.haze.presentation.player.components.exo.rememberDpadFocus
import `in`.iambhvsh.haze.presentation.player.components.exo.rememberPlayerState
import `in`.iambhvsh.haze.presentation.player.components.exo.revealUnlockButton
import `in`.iambhvsh.haze.presentation.player.components.exo.seekStep
import `in`.iambhvsh.haze.presentation.player.components.exo.togglePlaybackWithFeedback

@OptIn(UnstableApi::class)
@kotlin.OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExoPlayerView(
    videoUrl: String,
    title: String,
    requestHeaders: Map<String, String>,
    /** Shared player from `PlaybackSession`; attached here, never released. */
    exoPlayer: ExoPlayer,
    applyRequestHeaders: (headers: Map<String, String>, streamUrl: String) -> Unit,
    isFullscreen: Boolean,
    onFullscreenToggle: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    remoteSubtitles: List<SubtitleDto> = emptyList(),
    subtitle: String = "",
    sourceLabel: String? = null,
    sourceSummary: String? = null,
    canChangeSource: Boolean = true,
    serversState: ServersState = ServersState.Idle,
    sourceActions: SourcesPageActions = SourcesPageActions({}, {}, {}),
    initialPositionMs: Long = 0L,
    onPositionChanged: (Long) -> Unit = {},
    onProgressChanged: (positionMs: Long, durationMs: Long) -> Unit = { _, _ -> },
    onPlaybackEnded: () -> Unit = {},
    onIsPlayingChanged: (Boolean) -> Unit = {},
    isInPictureInPicture: Boolean = false,
    nativeHdr: Boolean = false,
    initialPlaybackSpeed: Float = 1f,
    onPlaybackSpeedChanged: (Float) -> Unit = {},
    onNextClick: (() -> Unit)? = null,
    captionSettings: CaptionStyleSettings = CaptionStyleSettings(),
    originalLanguage: String? = null,
    preferredAudioLanguage: String? = null,
    onAudioLanguageChosen: (String?) -> Unit = {},
    onCaptionSettingsChange: (CaptionStyleSettings) -> Unit = {},
    onPlaybackError: (PlaybackException?) -> Unit = {},
    onPlaybackReady: () -> Unit = {},
    connection: StreamConnection = StreamConnection.FINE,
    lighterSourceQuality: String? = null,
    onUseLighterSource: () -> Unit = {},
    isRotationLocked: Boolean = false,
    onRotationLockToggle: () -> Unit = {},
    sleepTimer: SleepTimer? = null,
    onSleepTimerChange: (SleepTimer?) -> Unit = {},
    seekStepSeconds: Int = 10,
    preferredSubtitleLanguage: String? = null,
    onSubtitleLanguageChosen: (String) -> Unit = {},
    skipSegments: List<SkipSegment> = emptyList(),
    showSkipButton: Boolean = true,
    /** When true, Up Next claims the skip corner and TV focus. */
    upNextVisible: Boolean = false,
    onMinimize: () -> Unit = onBackClick,
    episodes: List<EpisodeDto> = emptyList(),
    currentEpisodeNumber: Int = 0,
    episodeProgress: Map<Pair<Int, Int>, WatchProgress> = emptyMap(),
    onEpisodeSelected: (EpisodeDto) -> Unit = {},
    onCastClick: (() -> Unit)? = null,
    onPictureInPictureClick: (() -> Unit)? = null,
    loadSubtitleText: suspend (url: String, headers: Map<String, String>, language: String?) -> String = { _, _, _ -> throw IllegalStateException("No subtitle loader") },
    /** Container hint for hosts whose URLs omit an extension (e.g. HLS). */
    mimeType: String? = null,
    keepPlayingInBackground: Boolean = true,
    artworkUri: String? = null,
    smoothMotion: SmoothMotion? = null,
    dpadControls: Boolean = false,
    volumeBoostPercent: Int = 100,
    onVolumeBoostChange: (Int) -> Unit = {},
    videoGestures: VideoGestureCustomization = VideoGestureCustomization(),
    /** Initial resume point for this session; stays fixed as playback advances. */
    resumedFromMs: Long? = null,
    onPlayFromStart: () -> Unit = {}
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val autoQualityLabel = stringResource(R.string.sheet_auto)
    val externalSourceLabel = stringResource(R.string.sub_external_source)
    val haptics = LocalHapticFeedback.current
    val reduceMotion = ExpressiveMotion.reducedMotion()
    val longPressTimeoutMs = LocalViewConfiguration.current.longPressTimeoutMillis
    val flight = LocalVideoFlight.current

    val state = rememberPlayerState(exoPlayer, videoUrl, initialPlaybackSpeed, resumedFromMs)
    val loadingForAWhile by produceState(false, state.isBuffering) {
        value = false
        if (state.isBuffering) { delay(300.milliseconds); value = true }
    }
    val showLoading = loadingForAWhile || connection == StreamConnection.RECONNECTING

    val latestIsFullscreen by rememberUpdatedState(isFullscreen)
    val latestFullscreenToggle by rememberUpdatedState(onFullscreenToggle)
    val latestMinimize by rememberUpdatedState(onMinimize)
    val hasEpisodes by rememberUpdatedState(episodes.isNotEmpty())
    val latestDpadControls by rememberUpdatedState(dpadControls)
    val currentSeekStep by rememberUpdatedState(seekStepSeconds)
    val currentGestures by rememberUpdatedState(videoGestures)

    val handleDpadKey: (KeyEvent) -> Boolean = { event ->
        handlePlayerDpadKey(
            event = event,
            isLocked = state.isLocked,
            exoPlayer = exoPlayer,
            onTogglePlayback = { state.togglePlaybackWithFeedback(exoPlayer) },
            onShowControls = { state.areControlsVisible = true },
            onSeekStep = { state.seekStep(exoPlayer, it, currentSeekStep, haptics) },
            onNextClick = onNextClick
        )
    }

    BackHandler(enabled = state.isLocked) { state.revealUnlockButton() }
    BackHandler(enabled = dpadControls && !state.isLocked) {
        if (state.areControlsVisible) state.areControlsVisible = false else onBackClick()
    }

    PlayerEffects(
        state = state, exoPlayer = exoPlayer, activity = activity, context = context, haptics = haptics,
        videoUrl = videoUrl, title = title, subtitle = subtitle, artworkUri = artworkUri, mimeType = mimeType,
        requestHeaders = requestHeaders, remoteSubtitles = remoteSubtitles,
        preferredAudioLanguage = preferredAudioLanguage, preferredSubtitleLanguage = preferredSubtitleLanguage,
        initialPositionMs = initialPositionMs, initialPlaybackSpeed = initialPlaybackSpeed,
        resumedFromMs = resumedFromMs, isFullscreen = isFullscreen, dpadControls = dpadControls,
        connection = connection, keepPlayingInBackground = keepPlayingInBackground, smoothMotion = smoothMotion,
        videoGestures = videoGestures, longPressTimeoutMs = longPressTimeoutMs,
        autoQualityLabel = autoQualityLabel, externalSourceLabel = externalSourceLabel,
        applyRequestHeaders = applyRequestHeaders, loadSubtitleText = loadSubtitleText,
        onPositionChanged = onPositionChanged, onProgressChanged = onProgressChanged,
        onPlaybackEnded = onPlaybackEnded, onIsPlayingChanged = onIsPlayingChanged,
        onPlaybackError = onPlaybackError, onPlaybackReady = onPlaybackReady
    )

    val fittingSegments = remember(skipSegments, state.totalTime / 10_000) { skipSegments.forDuration(state.totalTime) }
    val activeSegment = fittingSegments.firstOrNull { state.currentTime in it.startMs until (it.endMs - 1_000) }
    val offerManualSkip = skipSegments.isEmpty() && !state.manualSkipUsed && state.areControlsVisible &&
        state.totalTime > MANUAL_SKIP_MS * 4 && state.currentTime in 5_000L..MANUAL_SKIP_WINDOW_MS
    val skipVisible = showSkipButton && (activeSegment != null || offerManualSkip) && !state.isLocked &&
        !isInPictureInPicture && !state.panelOpen && !upNextVisible

    val dpad = rememberDpadFocus(state, dpadControls, videoUrl, skipVisible, upNextVisible, handleDpadKey)
    val gestureHandlers = remember {
        state.buildGestureHandlers(
            exoPlayer = exoPlayer, haptics = haptics, reduceMotion = reduceMotion,
            latestDpadControls = { latestDpadControls }, latestIsFullscreen = { latestIsFullscreen },
            latestFullscreenToggle = { latestFullscreenToggle() }, latestMinimize = { latestMinimize() },
            hasEpisodes = { hasEpisodes }, currentSeekStep = { currentSeekStep }, currentGestures = { currentGestures }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { state.surfaceWidth = it.width; state.surfaceHeight = it.height }
            .then(dpad.modifier)
            .playerGestures(exoPlayer, state.panelOpen, activity, haptics, gestureHandlers)
    ) {
        PlayerSurface(
            exoPlayer = exoPlayer, nativeHdr = nativeHdr, videoScale = state.videoScale,
            smoothMotion = smoothMotion, flight = flight, returningSwipe = state.returningSwipe,
            swipeReturnValue = state.swipeReturn.value, verticalMode = state.verticalMode,
            verticalTravel = state.verticalTravel, reduceMotion = reduceMotion, pinchPreview = state.pinchPreview
        )
        Box(Modifier.fillMaxSize().leftBehind(flight)) {
            PlayerHud(
                state = state, exoPlayer = exoPlayer, dpad = dpad, haptics = haptics,
                reduceMotion = reduceMotion, showLoading = showLoading, fittingSegments = fittingSegments,
                activeSegment = activeSegment, skipVisible = skipVisible, title = title, subtitle = subtitle,
                sourceLabel = sourceLabel, sourceSummary = sourceSummary, canChangeSource = canChangeSource,
                serversState = serversState, sourceActions = sourceActions, dpadControls = dpadControls,
                isFullscreen = isFullscreen, isRotationLocked = isRotationLocked,
                isInPictureInPicture = isInPictureInPicture, upNextVisible = upNextVisible,
                showSkipButton = showSkipButton, connection = connection, lighterSourceQuality = lighterSourceQuality,
                seekStepSeconds = seekStepSeconds, originalLanguage = originalLanguage,
                preferredSubtitleLanguage = preferredSubtitleLanguage, captionSettings = captionSettings,
                sleepTimer = sleepTimer, episodes = episodes, currentEpisodeNumber = currentEpisodeNumber,
                episodeProgress = episodeProgress, artworkUri = artworkUri, smoothMotion = smoothMotion,
                volumeBoostPercent = volumeBoostPercent, resumedFromMs = resumedFromMs,
                onBackClick = onBackClick, onFullscreenToggle = onFullscreenToggle,
                onRotationLockToggle = onRotationLockToggle, onNextClick = onNextClick,
                onCastClick = onCastClick, onPictureInPictureClick = onPictureInPictureClick,
                onUseLighterSource = onUseLighterSource, onPlaybackSpeedChanged = onPlaybackSpeedChanged,
                onCaptionSettingsChange = onCaptionSettingsChange, onSleepTimerChange = onSleepTimerChange,
                onSubtitleLanguageChosen = onSubtitleLanguageChosen, onAudioLanguageChosen = onAudioLanguageChosen,
                onEpisodeSelected = onEpisodeSelected, onVolumeBoostChange = onVolumeBoostChange,
                onPlayFromStart = onPlayFromStart, onHandleDpadKey = handleDpadKey
            )
        }
    }
}
