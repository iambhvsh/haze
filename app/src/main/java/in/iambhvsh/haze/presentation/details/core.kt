package `in`.iambhvsh.haze.presentation.details

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.local.entity.DownloadEntity
import `in`.iambhvsh.haze.data.remote.model.EpisodeDto
import `in`.iambhvsh.haze.domain.model.WatchProgress
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import `in`.iambhvsh.haze.presentation.components.squish

/**
 * One episode. The card itself fills with colour as the episode is watched. The one to watch next is
 * [featured]: a big still with a play button, so it is found without reading.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun EpisodeCard(
    episode: EpisodeDto,
    progress: WatchProgress?,
    download: DownloadEntity?,
    featured: Boolean,
    onPlay: () -> Unit,
    onDownload: () -> Unit,
    onDownloadLongPress: () -> Unit,
    onSetWatched: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    showOverview: Boolean = true
) {
    val released = episode.isReleased()
    val watched = progress?.completed == true
    var menuOpen by remember { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val markWatchedLabel = stringResource(if (watched) R.string.episode_not_seen else R.string.episode_seen)
    val downloadLabel = stringResource(R.string.action_download)
    val chooseSourceLabel = stringResource(R.string.dl_choose_source)
    val fill by animateFloatAsState(if (watched) 1f else progress?.fraction ?: 0f, ExpressiveMotion.effectsSpec(), label = "Watched")
    val fillColor = MaterialTheme.colorScheme.secondaryContainer
    val shape = RoundedCornerShape(if (featured) 36.dp else 28.dp)

    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier
            .fillMaxWidth()
            .squish(interaction, 0.98f)
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                enabled = released,
                onClick = onPlay,
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    menuOpen = true
                },
                onClickLabel = stringResource(R.string.play_episode, episode.episodeNumber),
                onLongClickLabel = stringResource(R.string.misc_more_options)
            )
            .semantics(mergeDescendants = true) {
                customActions = listOf(
                    CustomAccessibilityAction(markWatchedLabel) { onSetWatched(!watched); true },
                    CustomAccessibilityAction(downloadLabel) { onDownload(); true },
                    CustomAccessibilityAction(chooseSourceLabel) { onDownloadLongPress(); true }
                )
            }
    ) {
        Column(
            Modifier
                .drawBehind {
                    val width = size.width * fill.coerceIn(0f, 1f)
                    if (width > 0f) drawRect(fillColor, topLeft = Offset(if (rtl) size.width - width else 0f, 0f), size = Size(width, size.height))
                }
                .graphicsLayer { alpha = if (released) 1f else 0.6f }
                .padding(10.dp)
        ) {
            if (featured) {
                EpisodeStill(episode, watched, big = true, Modifier.fillMaxWidth())
                Row(Modifier.padding(start = 10.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    EpisodeWords(episode, progress, released, Modifier.weight(1f), big = true)
                    if (released) EpisodeDownloadAction(download, onDownload, onDownloadLongPress)
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    EpisodeStill(episode, watched, big = false, Modifier.width(136.dp))
                    EpisodeWords(episode, progress, released, Modifier.weight(1f).padding(start = 14.dp), big = false)
                    if (released) EpisodeDownloadAction(download, onDownload, onDownloadLongPress)
                }
            }
            if (showOverview && episode.overview.isNotBlank()) {
                Text(
                    text = episode.overview,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = if (featured) 3 else 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 10.dp, start = 8.dp, end = 8.dp, bottom = 4.dp)
                )
            }
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(
                text = { Text(markWatchedLabel) },
                leadingIcon = { Icon(Icons.Default.CheckCircle, contentDescription = null) },
                onClick = {
                    menuOpen = false
                    onSetWatched(!watched)
                }
            )
            DropdownMenuItem(
                text = { Text(downloadLabel) },
                leadingIcon = { Icon(Icons.Default.Download, contentDescription = null) },
                onClick = {
                    menuOpen = false
                    onDownload()
                }
            )
            DropdownMenuItem(
                text = { Text(chooseSourceLabel) },
                leadingIcon = { Icon(Icons.Default.Tune, contentDescription = null) },
                onClick = {
                    menuOpen = false
                    onDownloadLongPress()
                }
            )
        }
    }
}
