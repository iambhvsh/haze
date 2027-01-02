package `in`.iambhvsh.haze.presentation.player.components.touch

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.ClosedCaptionDisabled
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.ui.theme.onScrim
import `in`.iambhvsh.haze.presentation.player.components.exo.VideoScale

@Composable
internal fun TouchHeaderRow(
    isFullscreen: Boolean,
    big: Boolean,
    hasRow: Boolean,
    roomy: Boolean,
    castUp: Boolean,
    edge: Dp,
    title: String,
    subtitle: String,
    sourceLabel: String?,
    qualityLabel: String,
    hasSubtitles: Boolean,
    subtitlesEnabled: Boolean,
    isRotationLocked: Boolean,
    videoScale: VideoScale,
    overflowOpen: Boolean,
    onOverflowChange: (Boolean) -> Unit,
    onBackClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onSourcesClick: () -> Unit,
    onQualityClick: () -> Unit,
    onSubtitlesClick: () -> Unit,
    onLockClick: () -> Unit,
    onRotationLockToggle: () -> Unit,
    onVideoScaleClick: () -> Unit,
    onReplayWithCaptions: (() -> Unit)?,
    onEpisodesClick: (() -> Unit)?,
    onNextClick: (() -> Unit)?,
    onCastClick: (() -> Unit)?,
    onPictureInPictureClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = edge, end = edge, top = if (big) 12.dp else if (hasRow) 8.dp else 4.dp, bottom = 4.dp)
    ) {
        HudGroup(listOf(HudAction(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.cd_back), onClick = onBackClick)), small = !hasRow)
        if (!isFullscreen) Spacer(Modifier.weight(1f))
        else Column(Modifier.weight(1f).padding(start = 14.dp, end = 12.dp)) {
            Text(
                text = title,
                style = if (big) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onScrim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle.isNotBlank()) Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onScrim.copy(alpha = 0.82f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box {
            val lockLabel = stringResource(R.string.player_lock_screen)
            val castLabel = stringResource(R.string.player_cast_to_tv)
            val subtitlesLabel = stringResource(R.string.player_subtitles)
            val lockUp = isFullscreen && roomy
            val settings = HudAction(Icons.Default.Settings, stringResource(R.string.player_playback_settings), onClick = onSettingsClick)
            val more = HudAction(Icons.Default.MoreVert, stringResource(R.string.misc_more_options)) { onOverflowChange(true) }
            HudGroup(
                buildList {
                    if (!hasRow && hasSubtitles) add(
                        HudAction(
                            if (subtitlesEnabled) Icons.Default.ClosedCaption else Icons.Default.ClosedCaptionDisabled,
                            subtitlesLabel,
                            lit = subtitlesEnabled,
                            onClick = onSubtitlesClick
                        )
                    )
                    if (castUp) onCastClick?.let { add(HudAction(Icons.Default.Cast, castLabel, onClick = it)) }
                    if (lockUp) add(HudAction(Icons.Default.Lock, lockLabel, onClick = onLockClick))
                    add(settings)
                    add(more)
                },
                small = !hasRow
            )
            TouchOverflowMenu(
                expanded = overflowOpen,
                isFullscreen = isFullscreen,
                roomy = roomy,
                hasRow = hasRow,
                castUp = castUp,
                lockUp = lockUp,
                castLabel = castLabel,
                lockLabel = lockLabel,
                qualityLabel = qualityLabel,
                sourceLabel = sourceLabel,
                isRotationLocked = isRotationLocked,
                videoScale = videoScale,
                onDismiss = { onOverflowChange(false) },
                onReplayWithCaptions = onReplayWithCaptions,
                onEpisodesClick = onEpisodesClick,
                onNextClick = onNextClick,
                onCastClick = onCastClick,
                onLockClick = onLockClick,
                onQualityClick = onQualityClick,
                onSourcesClick = onSourcesClick,
                onPictureInPictureClick = onPictureInPictureClick,
                onVideoScaleClick = onVideoScaleClick,
                onRotationLockToggle = onRotationLockToggle
            )
        }
    }
}
