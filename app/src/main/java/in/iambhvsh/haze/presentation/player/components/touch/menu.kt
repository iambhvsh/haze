package `in`.iambhvsh.haze.presentation.player.components.touch

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.ClosedCaptionDisabled
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.ScreenLockRotation
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.domain.model.SkipSegment
import `in`.iambhvsh.haze.ui.theme.artworkColorScheme
import `in`.iambhvsh.haze.presentation.player.components.controls.EndsAtLabel
import `in`.iambhvsh.haze.presentation.player.components.controls.PlayerMenuItem
import `in`.iambhvsh.haze.presentation.player.components.exo.VideoScale

internal class TimelineLook(
    val buffered: Float,
    val segments: List<SkipSegment>
)

/** Forces dark accents for overlays drawn over video without changing tree identity. */
@Composable
internal fun VideoTheme(enabled: Boolean, content: @Composable () -> Unit) {
    val base = MaterialTheme.colorScheme
    val scheme = remember(base, enabled) {
        if (!enabled || base.background.luminance() < 0.5f) base else artworkColorScheme(base.primary, true)
    }
    MaterialTheme(colorScheme = scheme, content = content)
}

@Composable
internal fun TouchOverflowMenu(
    expanded: Boolean,
    isFullscreen: Boolean,
    roomy: Boolean,
    hasRow: Boolean,
    castUp: Boolean,
    lockUp: Boolean,
    castLabel: String,
    lockLabel: String,
    qualityLabel: String,
    sourceLabel: String?,
    isRotationLocked: Boolean,
    videoScale: VideoScale,
    onDismiss: () -> Unit,
    onReplayWithCaptions: (() -> Unit)?,
    onEpisodesClick: (() -> Unit)?,
    onNextClick: (() -> Unit)?,
    onCastClick: (() -> Unit)?,
    onLockClick: () -> Unit,
    onQualityClick: () -> Unit,
    onSourcesClick: () -> Unit,
    onPictureInPictureClick: (() -> Unit)?,
    onVideoScaleClick: () -> Unit,
    onRotationLockToggle: () -> Unit
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        if (!roomy || !hasRow) onReplayWithCaptions?.let { PlayerMenuItem(Icons.Default.Hearing, stringResource(R.string.replay_title), onDismiss, it) }
        if (!hasRow) {
            onEpisodesClick?.let { PlayerMenuItem(Icons.Default.ViewCarousel, stringResource(R.string.details_episodes), onDismiss, it) }
            onNextClick?.let { PlayerMenuItem(Icons.Default.SkipNext, stringResource(R.string.action_next_episode), onDismiss, it) }
        }
        if (!castUp) onCastClick?.let { PlayerMenuItem(Icons.Default.Cast, castLabel, onDismiss, it) }
        if (isFullscreen && !lockUp) PlayerMenuItem(Icons.Default.Lock, lockLabel, onDismiss, onLockClick)
        PlayerMenuItem(Icons.Default.HighQuality, stringResource(R.string.player_quality_action, qualityLabel), onDismiss, onQualityClick)
        sourceLabel?.let { PlayerMenuItem(Icons.Default.Dns, stringResource(R.string.player_change_source, it), onDismiss, onSourcesClick) }
        onPictureInPictureClick?.let { PlayerMenuItem(Icons.Default.PictureInPictureAlt, stringResource(R.string.player_pip), onDismiss, it) }
        if (isFullscreen && !hasRow) PlayerMenuItem(
            videoScale.icon,
            stringResource(R.string.cd_video_size, stringResource(videoScale.labelRes)),
            onDismiss,
            onVideoScaleClick
        )
        if (isFullscreen) PlayerMenuItem(
            if (isRotationLocked) Icons.Default.ScreenLockRotation else Icons.Default.ScreenRotation,
            stringResource(if (isRotationLocked) R.string.player_unlock_rotation else R.string.player_lock_rotation),
            onDismiss,
            onRotationLockToggle
        )
    }
}

@Composable
internal fun TouchFooterRow(
    width: Dp,
    roomy: Boolean,
    replayInWords: Boolean,
    isFullscreen: Boolean,
    hasSubtitles: Boolean,
    subtitlesEnabled: Boolean,
    scrubTime: Long?,
    currentTime: Long,
    totalTime: Long,
    playbackSpeed: Float,
    videoScale: VideoScale,
    fullscreen: HudAction,
    onSubtitlesClick: () -> Unit,
    onReplayWithCaptions: (() -> Unit)?,
    onEpisodesClick: (() -> Unit)?,
    onNextClick: (() -> Unit)?,
    onVideoScaleClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        val subtitles = stringResource(R.string.player_subtitles)
        val replay = stringResource(R.string.replay_title)
        HudGroup(
            buildList {
                if (hasSubtitles) add(
                    HudAction(
                        if (subtitlesEnabled) Icons.Default.ClosedCaption else Icons.Default.ClosedCaptionDisabled,
                        subtitles,
                        inWords = roomy,
                        lit = subtitlesEnabled,
                        onClick = onSubtitlesClick
                    )
                )
                if (roomy) onReplayWithCaptions?.let { add(HudAction(Icons.Default.Hearing, replay, inWords = replayInWords, onClick = it)) }
            }
        )
        Spacer(Modifier.weight(1f))
        if (width >= 700.dp) EndsAtLabel(positionMs = scrubTime ?: currentTime, durationMs = totalTime, speed = playbackSpeed)
        val episodes = stringResource(R.string.details_episodes)
        val next = stringResource(R.string.action_next_episode)
        HudGroup(
            buildList {
                onEpisodesClick?.let { add(HudAction(Icons.Default.ViewCarousel, episodes, inWords = roomy, onClick = it)) }
                onNextClick?.let { add(HudAction(Icons.Default.SkipNext, next, onClick = it)) }
            },
            Modifier.padding(start = 4.dp)
        )
        HudGroup(
            listOfNotNull(
                if (isFullscreen) HudAction(videoScale.icon, stringResource(R.string.cd_video_size, stringResource(videoScale.labelRes)), onClick = onVideoScaleClick) else null,
                fullscreen
            ),
            Modifier.padding(start = 8.dp)
        )
    }
}
