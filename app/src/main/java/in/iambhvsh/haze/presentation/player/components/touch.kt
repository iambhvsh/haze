package `in`.iambhvsh.haze.presentation.player.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import `in`.iambhvsh.haze.presentation.player.components.controls.Timeline
import `in`.iambhvsh.haze.presentation.player.components.controls.observePresses
import `in`.iambhvsh.haze.presentation.player.components.exo.VideoScale
import `in`.iambhvsh.haze.presentation.player.components.touch.HudAction
import `in`.iambhvsh.haze.presentation.player.components.touch.HudGroup
import `in`.iambhvsh.haze.presentation.player.components.touch.TimelineLook
import `in`.iambhvsh.haze.presentation.player.components.touch.TouchFooterRow
import `in`.iambhvsh.haze.presentation.player.components.touch.TouchHeaderRow
import `in`.iambhvsh.haze.presentation.player.components.touch.TransportGroup

/** Touch playback overlay; hides non-timeline chrome during scrubbing and collapses actions on short heights. */
@Composable
internal fun AnimatedVisibilityScope.TouchControls(
    isFullscreen: Boolean,
    width: Dp,
    height: Dp,
    title: String,
    subtitle: String,
    isPlaying: Boolean,
    isBuffering: Boolean,
    timeline: TimelineLook,
    currentTime: Long,
    totalTime: Long,
    scrubTime: Long?,
    playbackSpeed: Float,
    seekStepSeconds: Int,
    sourceLabel: String?,
    qualityLabel: String,
    hasSubtitles: Boolean,
    subtitlesEnabled: Boolean,
    isRotationLocked: Boolean,
    videoScale: VideoScale,
    overflowOpen: Boolean,
    onOverflowChange: (Boolean) -> Unit,
    onPress: (Boolean) -> Unit,
    onHeaderHeight: (Dp) -> Unit,
    onFooterHeight: (Dp) -> Unit,
    onTimelineDrag: (Boolean) -> Unit,
    onScrub: (Long?) -> Unit,
    onSeek: (Long) -> Unit,
    onPauseToggle: () -> Unit,
    onRewind: () -> Unit,
    onForward: () -> Unit,
    onBackClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onSourcesClick: () -> Unit,
    onQualityClick: () -> Unit,
    onSubtitlesClick: () -> Unit,
    onLockClick: () -> Unit,
    onRotationLockToggle: () -> Unit,
    onVideoScaleClick: () -> Unit,
    onFullscreenToggle: () -> Unit,
    onReplayWithCaptions: (() -> Unit)?,
    onEpisodesClick: (() -> Unit)?,
    onNextClick: (() -> Unit)?,
    onCastClick: (() -> Unit)?,
    onPictureInPictureClick: (() -> Unit)?
) {
    val density = LocalDensity.current
    val slide = ExpressiveMotion.finiteSpatialSpec()
    val grow = ExpressiveMotion.finiteEffectsSpec()
    val aside by animateFloatAsState(if (scrubTime != null) 0f else 1f, ExpressiveMotion.effectsSpec(), label = "Step aside")
    val stepAside = Modifier.graphicsLayer { alpha = aside }
    // A portrait phone in fullscreen has room for the icons but not for their words.
    val roomy = width >= 640.dp
    val replayInWords = width >= 880.dp
    val castUp = width >= 440.dp
    val big = isFullscreen && height >= 320.dp
    val hasRow = height >= 248.dp
    val edge = if (big) 20.dp else 10.dp
    val transport = when {
        big && height >= 380.dp && width >= 480.dp -> 88.dp
        hasRow -> 72.dp
        height >= 200.dp -> 56.dp
        else -> 48.dp
    }

    Column(Modifier.fillMaxSize()) {
        TouchHeaderRow(
            isFullscreen = isFullscreen, big = big, hasRow = hasRow, roomy = roomy,
            castUp = castUp, edge = edge, title = title, subtitle = subtitle,
            sourceLabel = sourceLabel, qualityLabel = qualityLabel,
            hasSubtitles = hasSubtitles, subtitlesEnabled = subtitlesEnabled,
            isRotationLocked = isRotationLocked, videoScale = videoScale,
            overflowOpen = overflowOpen, onOverflowChange = onOverflowChange,
            onBackClick = onBackClick, onSettingsClick = onSettingsClick,
            onSourcesClick = onSourcesClick, onQualityClick = onQualityClick,
            onSubtitlesClick = onSubtitlesClick, onLockClick = onLockClick,
            onRotationLockToggle = onRotationLockToggle, onVideoScaleClick = onVideoScaleClick,
            onReplayWithCaptions = onReplayWithCaptions, onEpisodesClick = onEpisodesClick,
            onNextClick = onNextClick, onCastClick = onCastClick,
            onPictureInPictureClick = onPictureInPictureClick,
            modifier = Modifier
                .onSizeChanged { onHeaderHeight(with(density) { it.height.toDp() }) }
                .animateEnterExit(enter = slideInVertically(slide) { -it / 2 }, exit = ExitTransition.None)
                .then(stepAside)
                .observePresses(onPress)
        )

        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            TransportGroup(
                tall = transport,
                seekStepSeconds = seekStepSeconds,
                isPlaying = isPlaying,
                isBuffering = isBuffering,
                onRewind = onRewind,
                onPauseToggle = onPauseToggle,
                onForward = onForward,
                modifier = Modifier
                    .animateEnterExit(enter = scaleIn(grow, initialScale = 0.86f), exit = ExitTransition.None)
                    .then(stepAside)
                    .observePresses(onPress)
            )
        }

        Column(
            Modifier
                .fillMaxWidth()
                .onSizeChanged { onFooterHeight(with(density) { it.height.toDp() }) }
                .animateEnterExit(enter = slideInVertically(slide) { it / 2 }, exit = ExitTransition.None)
                .observePresses(onPress)
                .padding(start = edge, end = edge, bottom = if (big) 16.dp else if (hasRow) 8.dp else 0.dp)
        ) {
            val fullscreen = HudAction(
                if (isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                stringResource(if (isFullscreen) R.string.player_exit_fullscreen else R.string.player_enter_fullscreen),
                onClick = onFullscreenToggle
            )
            Timeline(
                roomy = hasRow,
                currentTime = currentTime,
                totalTime = totalTime,
                onSeek = onSeek,
                onTimelineDrag = onTimelineDrag,
                onScrub = onScrub,
                look = timeline
            ) {
                if (!hasRow) HudGroup(listOf(fullscreen), small = true)
            }
            if (hasRow) TouchFooterRow(
                width = width,
                roomy = roomy,
                replayInWords = replayInWords,
                isFullscreen = isFullscreen,
                hasSubtitles = hasSubtitles,
                subtitlesEnabled = subtitlesEnabled,
                scrubTime = scrubTime,
                currentTime = currentTime,
                totalTime = totalTime,
                playbackSpeed = playbackSpeed,
                videoScale = videoScale,
                fullscreen = fullscreen,
                onSubtitlesClick = onSubtitlesClick,
                onReplayWithCaptions = onReplayWithCaptions,
                onEpisodesClick = onEpisodesClick,
                onNextClick = onNextClick,
                onVideoScaleClick = onVideoScaleClick,
                modifier = stepAside
            )
        }
    }
}
