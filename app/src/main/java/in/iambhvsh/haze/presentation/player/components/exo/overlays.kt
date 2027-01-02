@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.player.components.exo

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.BrightnessLow
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.ui.theme.ExpressiveShapes
import `in`.iambhvsh.haze.presentation.player.components.controls.formatTime
import `in`.iambhvsh.haze.presentation.player.components.touch.LevelBar

@Composable
internal fun BoxScope.ResumePositionChip(
    visible: Boolean,
    dpadControls: Boolean,
    isFullscreen: Boolean,
    areControlsVisible: Boolean,
    touchFooterHeight: Dp,
    resumedFromMs: Long?,
    onPlayFromStart: () -> Unit
) {
    // Resumed position: an offer to skip it, gone as soon as it is taken or scrubbed past.
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        // TV: top left, since the TV controls fill the lower third. Up from the controls reaches it.
        modifier = if (dpadControls) {
            Modifier
                .align(Alignment.TopStart)
                .padding(start = 56.dp, top = 32.dp)
        } else {
            Modifier
                .align(Alignment.BottomStart)
                .padding(
                    start = if (isFullscreen) 20.dp else 16.dp,
                    bottom = when {
                        areControlsVisible && touchFooterHeight > 0.dp -> touchFooterHeight + 8.dp
                        isFullscreen -> 96.dp
                        else -> 56.dp
                    }
                )
        }
    ) {
        // One small pill: the whole thing is the button. The resumed time is in the spoken label
        // rather than on screen, where the seek bar already shows it.
        val resumedLabel = stringResource(R.string.vp_resumed_from, formatTime(resumedFromMs ?: 0L))
        val playFromStart = stringResource(R.string.vp_play_from_start)
        Surface(
            onClick = onPlayFromStart,
            shape = ExpressiveShapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
            contentColor = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .semantics { contentDescription = "$resumedLabel. $playFromStart" }
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Replay,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Text(playFromStart, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
internal fun BoxScope.GestureLevelOverlays(
    showBrightnessOverlay: Boolean,
    brightness: Float,
    showVolumeOverlay: Boolean,
    volume: Float,
    showScaleFeedback: Boolean,
    videoScale: VideoScale
) {
    AnimatedVisibility(
        visible = showBrightnessOverlay,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.align(Alignment.CenterStart).padding(horizontal = 32.dp)
    ) {
        LevelBar(
            icon = when {
                brightness < 0.34f -> Icons.Default.BrightnessLow
                brightness < 0.67f -> Icons.Default.BrightnessMedium
                else -> Icons.Default.BrightnessHigh
            },
            value = brightness,
            label = stringResource(R.string.sheet_brightness)
        )
    }

    AnimatedVisibility(
        visible = showVolumeOverlay,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.align(Alignment.CenterEnd).padding(horizontal = 32.dp)
    ) {
        LevelBar(
            icon = when {
                volume <= 0f -> Icons.AutoMirrored.Filled.VolumeOff
                volume < 0.5f -> Icons.AutoMirrored.Filled.VolumeDown
                else -> Icons.AutoMirrored.Filled.VolumeUp
            },
            value = volume,
            label = stringResource(R.string.sheet_volume)
        )
    }

    AnimatedVisibility(
        visible = showScaleFeedback,
        enter = scaleIn() + fadeIn(),
        exit = scaleOut() + fadeOut(),
        modifier = Modifier.align(Alignment.Center)
    ) {
        Surface(
            shape = ExpressiveShapes.extraLarge,
            color = Color.Black.copy(alpha = 0.62f),
            contentColor = Color.White
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(videoScale.icon, contentDescription = null, modifier = Modifier.size(24.dp))
                Text(
                    stringResource(videoScale.labelRes),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
internal fun BoxScope.PlayPauseFeedbackOverlay(
    visible: Boolean,
    isPlaying: Boolean
) {
    AnimatedVisibility(
        visible = visible,
        enter = scaleIn() + fadeIn(),
        exit = scaleOut() + fadeOut(),
        modifier = Modifier.align(Alignment.Center)
    ) {
        FeedbackPill(shape = CircleShape, color = Color.Black.copy(alpha = 0.55f)) {
            Icon(
                if (isPlaying) Icons.Default.PlayArrow else Icons.Default.Pause,
                contentDescription = null,
                modifier = Modifier
                    .padding(18.dp)
                    .size(40.dp)
            )
        }
    }
}
