package `in`.iambhvsh.haze.presentation.player.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.ClosedCaptionDisabled
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import `in`.iambhvsh.haze.presentation.player.components.controls.forwardIcon
import `in`.iambhvsh.haze.presentation.player.components.controls.rewindIcon
import `in`.iambhvsh.haze.presentation.player.components.exo.VideoScale

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TvPlayerControls(
    isVisible: Boolean,
    isPlaying: Boolean,
    isBuffering: Boolean,
    title: String,
    subtitle: String,
    sourceLabel: String?,
    qualityLabel: String,
    hasSubtitles: Boolean,
    subtitlesEnabled: Boolean,
    currentTime: Long,
    totalTime: Long,
    seekStepSeconds: Int,
    videoScale: VideoScale,
    onPauseToggle: () -> Unit,
    onForward: () -> Unit,
    onRewind: () -> Unit,
    onNextClick: (() -> Unit)?,
    onSubtitlesClick: () -> Unit,
    onSourcesClick: () -> Unit,
    onQualityClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onVideoScaleClick: () -> Unit,
    onInteraction: () -> Unit,
    playFocusRequester: FocusRequester,
    skipFocusRequester: FocusRequester? = null,
    modifier: Modifier = Modifier
) {
    val chromeFade = ExpressiveMotion.finiteEffectsSpec()
    AnimatedVisibility(visible = isVisible, enter = fadeIn(chromeFade), exit = fadeOut(chromeFade), modifier = modifier) {
        val scrim = MaterialTheme.colorScheme.scrim
        Box(
            Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(0f to scrim.copy(alpha = 0.45f), 0.2f to Color.Transparent, 0.45f to Color.Transparent, 1f to scrim.copy(alpha = 0.9f)))
                .onPreviewKeyEvent { if (it.type == KeyEventType.KeyDown) onInteraction(); false }
        ) {
            Column(modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(start = 56.dp, end = 56.dp, bottom = 32.dp)) {
                Text(text = title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (subtitle.isNotBlank()) {
                    Text(text = subtitle, style = MaterialTheme.typography.titleMedium, color = Color.White.copy(alpha = 0.75f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.height(16.dp))
                TvSeekBar(currentTime, totalTime, onRewind, onForward, onPauseToggle, skipFocusRequester)
                Spacer(Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TvPlayPauseButton(isPlaying, isBuffering, onPauseToggle, Modifier.focusRequester(playFocusRequester))
                    TvHudIconButton(rewindIcon(seekStepSeconds), stringResource(R.string.player_rewind_seconds, seekStepSeconds), onRewind)
                    TvHudIconButton(forwardIcon(seekStepSeconds), stringResource(R.string.cd_forward_seconds, seekStepSeconds), onForward)
                    if (onNextClick != null) {
                        TvHudButton(stringResource(R.string.action_next_episode), onNextClick, Icons.Default.SkipNext)
                    }
                    Spacer(Modifier.weight(1f))
                    if (hasSubtitles) {
                        TvHudIconButton(
                            if (subtitlesEnabled) Icons.Default.ClosedCaption else Icons.Default.ClosedCaptionDisabled,
                            stringResource(R.string.player_subtitles),
                            onSubtitlesClick
                        )
                    }
                    if (sourceLabel != null) {
                        TvHudButton(sourceLabel, onSourcesClick, Icons.Default.Dns, stringResource(R.string.player_change_source, sourceLabel))
                    }
                    TvHudButton(qualityLabel, onQualityClick)
                    TvHudIconButton(videoScale.icon, stringResource(R.string.cd_video_size, stringResource(videoScale.labelRes)), onVideoScaleClick)
                    TvHudIconButton(Icons.Default.Settings, stringResource(R.string.player_playback_settings), onSettingsClick)
                }
            }
        }
    }
}
