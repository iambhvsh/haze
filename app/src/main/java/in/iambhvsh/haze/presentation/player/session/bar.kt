package `in`.iambhvsh.haze.presentation.player.session

import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.util.UnstableApi
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion

@kotlin.OptIn(ExperimentalMaterial3ExpressiveApi::class)
@OptIn(UnstableApi::class)
@Composable
internal fun MiniPlayerContent(
    item: NowPlaying,
    session: PlaybackSession,
    isPlaying: Boolean,
    isCasting: Boolean,
    deviceName: String?,
    nativeHdr: Boolean,
    generation: Int,
    videoReady: Boolean,
    flight: VideoFlight?,
    smoothedProgress: Float,
    onTogglePlayback: () -> Unit,
    onDismiss: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    Column {
        Row(
            modifier = Modifier.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MiniVideoPreview(
                item = item,
                session = session,
                isCasting = isCasting,
                nativeHdr = nativeHdr,
                generation = generation,
                videoReady = videoReady,
                flight = flight
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 14.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val detail = deviceName?.let { stringResource(R.string.cast_casting_to, it) } ?: item.subtitle
                if (detail.isNotEmpty()) {
                    Text(
                        text = detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = LocalContentColor.current.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            // Round while paused, squarer while it plays, and it gives under the finger.
            val corner by animateDpAsState(if (isPlaying) 16.dp else 24.dp, ExpressiveMotion.spatialSpec(), label = "Mini play shape")
            FilledIconButton(
                onClick = {
                    haptics.performHapticFeedback(if (isPlaying) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn)
                    onTogglePlayback()
                },
                shapes = IconButtonDefaults.shapes(
                    shape = RoundedCornerShape(corner.coerceAtLeast(0.dp)),
                    pressedShape = RoundedCornerShape(12.dp)
                ),
                modifier = Modifier.size(48.dp),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                AnimatedContent(targetState = isPlaying, label = "miniPlayPause") { playing ->
                    Icon(
                        if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (playing) stringResource(R.string.cd_pause) else stringResource(R.string.cd_play)
                    )
                }
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Default.Close, contentDescription = stringResource(R.string.action_stop_playback))
            }
        }
        LinearProgressIndicator(
            progress = { smoothedProgress },
            trackColor = LocalContentColor.current.copy(alpha = 0.2f),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, bottom = 6.dp)
        )
    }
}
