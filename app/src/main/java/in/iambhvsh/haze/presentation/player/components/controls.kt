package `in`.iambhvsh.haze.presentation.player.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.domain.model.SkipSegment
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import `in`.iambhvsh.haze.presentation.player.components.exo.VideoScale
import `in`.iambhvsh.haze.presentation.player.components.touch.TimelineLook

/** Manages touch control visibility and keeps chrome awake during active interactions. */
@Composable
fun PlayerControls(
    modifier: Modifier = Modifier,
    isVisible: Boolean,
    isPlaying: Boolean,
    isBuffering: Boolean = false,
    isFullscreen: Boolean = false,
    title: String,
    subtitle: String = "",
    sourceLabel: String? = null,
    qualityLabel: String = stringResource(R.string.sheet_auto),
    hasSubtitles: Boolean = false,
    subtitlesEnabled: Boolean = false,
    onReplayWithCaptions: (() -> Unit)? = null,
    currentTime: Long,
    totalTime: Long,
    playbackSpeed: Float = 1f,
    bufferedFraction: Float = 0f,
    skipSegments: List<SkipSegment> = emptyList(),
    onPauseToggle: () -> Unit,
    onChromeInteraction: (Boolean) -> Unit = {},
    onHeaderHeight: (Dp) -> Unit = {},
    onFooterHeight: (Dp) -> Unit = {},
    onSeek: (Long) -> Unit,
    onForward: () -> Unit,
    onRewind: () -> Unit,
    onEpisodesClick: (() -> Unit)? = null,
    onNextClick: (() -> Unit)? = null,
    onSettingsClick: () -> Unit,
    onSourcesClick: () -> Unit = {},
    onQualityClick: () -> Unit = {},
    onSubtitlesClick: () -> Unit = {},
    onFullscreenToggle: () -> Unit = {},
    onLockClick: () -> Unit = {},
    isRotationLocked: Boolean = false,
    onRotationLockToggle: () -> Unit = {},
    seekStepSeconds: Int = 10,
    videoScale: VideoScale = VideoScale.FIT,
    onVideoScaleClick: () -> Unit = {},
    onCastClick: (() -> Unit)? = null,
    onPictureInPictureClick: (() -> Unit)? = null,
    controlsFocusRequester: FocusRequester? = null,
    onBackClick: () -> Unit
) {
    val chromeFade = ExpressiveMotion.finiteEffectsSpec()
    val latestInteraction by rememberUpdatedState(onChromeInteraction)
    var overflowOpen by remember { mutableStateOf(false) }
    var draggingTimeline by remember { mutableStateOf(false) }
    // Keeps chrome visible while held; releasing restarts the auto-hide countdown.
    var pressesOnChrome by remember { mutableIntStateOf(0) }
    val trackPress: (Boolean) -> Unit = { down -> pressesOnChrome = (pressesOnChrome + if (down) 1 else -1).coerceAtLeast(0) }
    var scrubTime by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(overflowOpen, draggingTimeline, pressesOnChrome > 0, isVisible) {
        latestInteraction(isVisible && (overflowOpen || draggingTimeline || pressesOnChrome > 0))
        if (!isVisible) {
            overflowOpen = false
            pressesOnChrome = 0
        }
    }
    DisposableEffect(Unit) { onDispose { latestInteraction(false) } }
    val density = LocalDensity.current

    AnimatedVisibility(
        visible = isVisible,
        enter = fadeIn(chromeFade),
        exit = fadeOut(chromeFade),
        modifier = modifier
    ) {
        val visibility = this
        val scrim = MaterialTheme.colorScheme.scrim
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to scrim.copy(alpha = 0.68f),
                        0.33f to Color.Transparent,
                        0.62f to Color.Transparent,
                        1f to scrim.copy(alpha = 0.78f)
                    )
                )
                .then(
                    controlsFocusRequester?.let { Modifier.focusRequester(it).focusGroup() } ?: Modifier
                )
                .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
        ) {
            visibility.TouchControls(
                isFullscreen = isFullscreen,
                width = maxWidth,
                height = maxHeight,
                title = title,
                subtitle = subtitle,
                isPlaying = isPlaying,
                isBuffering = isBuffering,
                timeline = TimelineLook(bufferedFraction, skipSegments),
                currentTime = currentTime,
                totalTime = totalTime,
                scrubTime = scrubTime,
                playbackSpeed = playbackSpeed,
                seekStepSeconds = seekStepSeconds,
                sourceLabel = sourceLabel,
                qualityLabel = qualityLabel,
                hasSubtitles = hasSubtitles,
                subtitlesEnabled = subtitlesEnabled,
                isRotationLocked = isRotationLocked,
                videoScale = videoScale,
                overflowOpen = overflowOpen,
                onOverflowChange = { overflowOpen = it },
                onPress = trackPress,
                onHeaderHeight = onHeaderHeight,
                onFooterHeight = onFooterHeight,
                onTimelineDrag = { draggingTimeline = it },
                onScrub = { scrubTime = it },
                onSeek = onSeek,
                onPauseToggle = onPauseToggle,
                onRewind = onRewind,
                onForward = onForward,
                onBackClick = onBackClick,
                onSettingsClick = onSettingsClick,
                onSourcesClick = onSourcesClick,
                onQualityClick = onQualityClick,
                onSubtitlesClick = onSubtitlesClick,
                onLockClick = onLockClick,
                onRotationLockToggle = onRotationLockToggle,
                onVideoScaleClick = onVideoScaleClick,
                onFullscreenToggle = onFullscreenToggle,
                onReplayWithCaptions = onReplayWithCaptions,
                onEpisodesClick = onEpisodesClick,
                onNextClick = onNextClick,
                onCastClick = onCastClick,
                onPictureInPictureClick = onPictureInPictureClick
            )
        }
    }
}
