package `in`.iambhvsh.haze.presentation.history

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.domain.model.WatchProgress
import `in`.iambhvsh.haze.presentation.stats.watchedFor
import `in`.iambhvsh.haze.ui.theme.ExpressiveShapes
import `in`.iambhvsh.haze.ui.theme.onScrim
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun HistoryRow(
    entry: WatchProgress,
    index: Int,
    count: Int,
    onResume: () -> Unit,
    onOpenDetails: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuOpen by remember { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    val time = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(entry.updatedAt))
    val status = when {
        entry.completed -> stringResource(R.string.details_watched)
        entry.durationMs > 0 -> stringResource(R.string.details_minutes_left, ((entry.durationMs - entry.positionMs) / 60_000L).coerceAtLeast(1))
        else -> null
    }

    Box(modifier = modifier.padding(horizontal = 16.dp)) {
        SegmentedListItem(
            onClick = onResume,
            onLongClick = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                menuOpen = true
            },
            onLongClickLabel = stringResource(R.string.misc_more_options),
            shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
            colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.padding(vertical = 1.dp),
            leadingContent = { Thumbnail(entry) },
            supportingContent = {
                Text(
                    text = listOfNotNull(
                        if (entry.isMovie) stringResource(R.string.details_movie) else stringResource(R.string.episode_in_words, entry.season, entry.episode),
                        status,
                        time
                    ).joinToString("  ·  "),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        ) {
            Text(entry.title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(text = { Text(if (entry.completed) stringResource(R.string.action_watch_again) else stringResource(R.string.hero_keep_watching)) }, onClick = { menuOpen = false; onResume() })
            DropdownMenuItem(text = { Text(stringResource(R.string.hero_about)) }, onClick = { menuOpen = false; onOpenDetails() })
            DropdownMenuItem(text = { Text(stringResource(R.string.action_remove_from_history)) }, onClick = { menuOpen = false; onRemove() })
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun HistoryCard(
    entry: WatchProgress,
    onResume: () -> Unit,
    onOpenDetails: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuOpen by remember { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    val time = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(entry.updatedAt))
    val minutesLeft = ((entry.durationMs - entry.positionMs) / 60_000L).coerceAtLeast(1)

    Box(modifier = modifier.padding(horizontal = 8.dp, vertical = 8.dp)) {
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(28.dp))
                .combinedClickable(
                    onClick = onResume,
                    onClickLabel = if (entry.completed) stringResource(R.string.action_watch_again) else stringResource(R.string.hero_keep_watching),
                    onLongClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        menuOpen = true
                    },
                    onLongClickLabel = stringResource(R.string.misc_more_options)
                )
                .padding(bottom = 10.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(28.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            ) {
                AsyncImage(
                    model = (entry.stillPath ?: entry.backdropPath ?: entry.posterPath)?.let { "https://image.tmdb.org/t/p/w500$it" },
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(0.55f to Color.Transparent, 1f to MaterialTheme.colorScheme.scrim.copy(alpha = 0.7f)))
                )
                Surface(
                    shape = ExpressiveShapes.small,
                    color = if (entry.completed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.scrim.copy(alpha = 0.65f),
                    contentColor = if (entry.completed) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onScrim,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp)
                ) {
                    Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (entry.completed) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(14.dp))
                            Text(stringResource(R.string.details_watched), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        } else if (entry.durationMs > 0) {
                            Text(stringResource(R.string.details_minutes_left, minutesLeft), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        } else {
                            Text(time, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                if (!entry.completed && entry.fraction > 0f) {
                    LinearWavyProgressIndicator(
                        progress = { entry.fraction },
                        trackColor = MaterialTheme.colorScheme.onScrim.copy(alpha = 0.25f),
                        modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                    )
                }
            }
            Text(
                text = entry.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 6.dp, end = 6.dp, top = 10.dp)
            )
            Text(
                text = listOfNotNull(
                    if (entry.isMovie) stringResource(R.string.details_movie) else stringResource(R.string.episode_in_words, entry.season, entry.episode),
                    time
                ).joinToString("  ·  "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(text = { Text(if (entry.completed) stringResource(R.string.action_watch_again) else stringResource(R.string.hero_keep_watching)) }, onClick = { menuOpen = false; onResume() })
            DropdownMenuItem(text = { Text(stringResource(R.string.hero_about)) }, onClick = { menuOpen = false; onOpenDetails() })
            DropdownMenuItem(text = { Text(stringResource(R.string.action_remove_from_history)) }, onClick = { menuOpen = false; onRemove() })
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun Thumbnail(entry: WatchProgress) {
    Box(
        modifier = Modifier
            .width(112.dp)
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
    ) {
        AsyncImage(
            model = (entry.stillPath ?: entry.backdropPath ?: entry.posterPath)?.let { "https://image.tmdb.org/t/p/w300$it" },
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        if (entry.completed) {
            Box(
                modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.4f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
        } else if (entry.fraction > 0f) {
            LinearWavyProgressIndicator(
                progress = { entry.fraction },
                trackColor = MaterialTheme.colorScheme.scrim.copy(alpha = 0.45f),
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(start = 10.dp, end = 10.dp, bottom = 6.dp)
            )
        }
    }
}

@Composable
internal fun formatDuration(ms: Long): String = watchedFor(ms)
