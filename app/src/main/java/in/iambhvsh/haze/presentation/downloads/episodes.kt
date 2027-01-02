@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.downloads

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.local.entity.DownloadEntity
import `in`.iambhvsh.haze.domain.model.WatchProgress
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion

@Composable
internal fun episodeCount(count: Int): String =
    if (count == 1) stringResource(R.string.season_one_episode) else stringResource(R.string.season_episodes, count)

/** One episode. Tapping plays it; the dots open what else can be done, right under it. */
@Composable
internal fun EpisodeCard(
    episode: DownloadEntity,
    index: Int,
    count: Int,
    progress: WatchProgress?,
    subtitles: Int,
    open: Boolean,
    onOpenChange: (Boolean) -> Unit,
    onPlay: () -> Unit,
    onSubtitles: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onPlay,
        shape = ListItemDefaults.segmentedShapes(index = index, count = count).shape,
        color = if (open) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
        contentColor = if (open) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(Modifier.animateContentSize(ExpressiveMotion.finiteSizeSpec())) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 10.dp, top = 10.dp, bottom = 10.dp, end = 4.dp)) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.width(112.dp)) {
                    Still(episode, Modifier.fillMaxWidth())
                    if (progress?.completed == true) Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.padding(6.dp).size(20.dp))
                    } else if (progress != null && progress.fraction > 0f) {
                        SeenBar(progress.fraction, Modifier.align(Alignment.BottomCenter).padding(8.dp))
                    }
                }
                Column(Modifier.weight(1f).padding(start = 14.dp)) {
                    Text(
                        stringResource(R.string.misc_episode_number, episode.episode.toString()),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black
                    )
                    episode.episodeTitle?.takeIf { it.isNotBlank() }?.let {
                        Text(it, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text(
                        progress?.let { watchedLine(it) } ?: formatBytes(episode.sizeBytes),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { onOpenChange(!open) }, shapes = IconButtonDefaults.shapes(), modifier = Modifier.size(48.dp)) {
                    Icon(
                        if (open) Icons.Default.Close else Icons.Default.MoreVert,
                        contentDescription = stringResource(if (open) R.string.dl_collapse else R.string.down_more_episode, episode.episode)
                    )
                }
            }
            if (open) FileButtons(subtitles, onSubtitles, onDelete, Modifier.padding(start = 10.dp, end = 10.dp, bottom = 10.dp))
        }
    }
}

@Composable
internal fun FileButtons(subtitles: Int, onSubtitles: () -> Unit, onDelete: () -> Unit, modifier: Modifier = Modifier) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = modifier) {
        FilledTonalButton(
            onClick = onSubtitles,
            shapes = ButtonDefaults.shapes(),
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceBright,
                contentColor = MaterialTheme.colorScheme.onSurface
            ),
            modifier = Modifier.weight(1f).heightIn(min = 52.dp)
        ) {
            Text(
                if (subtitles == 0) stringResource(R.string.down_add_subtitles) else stringResource(R.string.down_subtitles_count, subtitles),
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        }
        FilledTonalButton(
            onClick = onDelete,
            shapes = ButtonDefaults.shapes(),
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceBright,
                contentColor = MaterialTheme.colorScheme.error
            ),
            modifier = Modifier.weight(1f).heightIn(min = 52.dp)
        ) { Text(stringResource(R.string.action_delete), fontWeight = FontWeight.Bold) }
    }
}

/** "Watched" or how long is left; null when it was never started. */
@Composable
internal fun watchedLine(progress: WatchProgress): String? = when {
    progress.completed -> stringResource(R.string.details_watched)
    progress.positionMs <= 0 || progress.durationMs <= 0 -> null
    else -> stringResource(R.string.details_minutes_left, ((progress.durationMs - progress.positionMs) / 60_000).toInt().coerceAtLeast(1))
}
