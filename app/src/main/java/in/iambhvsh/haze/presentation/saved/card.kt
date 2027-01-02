package `in`.iambhvsh.haze.presentation.saved

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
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
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.presentation.components.PosterCard

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SavedCard(item: SavedItem, onOpen: () -> Unit, onRemove: () -> Unit, modifier: Modifier = Modifier) {
    var menuOpen by remember { mutableStateOf(false) }
    val entry = item.entry
    val latest = item.latest
    Box(modifier = modifier) {
        Column {
            PosterCard(
                mediaType = entry.mediaType,
                id = entry.id,
                title = entry.title,
                posterPath = entry.posterPath,
                row = "saved",
                onOpen = onOpen,
                onLongPress = { menuOpen = true },
                modifier = Modifier.fillMaxWidth(),
                overlay = {
                    if (latest != null && !latest.completed && latest.fraction > 0f) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.align(Alignment.BottomCenter).padding(8.dp)
                        ) {
                            LinearWavyProgressIndicator(progress = { latest.fraction }, modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp))
                        }
                    }
                }
            )
            latest?.let {
                Text(
                    text = when {
                        it.completed && it.isMovie -> stringResource(R.string.details_watched)
                        it.isMovie -> stringResource(R.string.details_minutes_left, ((it.durationMs - it.positionMs) / 60_000L).coerceAtLeast(1L))
                        it.completed -> stringResource(R.string.saved_last_watched, it.season, it.episode)
                        else -> stringResource(R.string.saved_you_are_on, it.season, it.episode)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(text = { Text(stringResource(R.string.action_open)) }, onClick = { menuOpen = false; onOpen() })
            DropdownMenuItem(text = { Text(stringResource(R.string.action_remove_from_saved)) }, onClick = { menuOpen = false; onRemove() })
        }
    }
}

/** Lets a full-width grid row reach the screen edges past the grid's side padding. */
internal fun Modifier.bleed(horizontal: Dp): Modifier = layout { measurable, constraints ->
    val extra = horizontal.roundToPx() * 2
    val placeable = measurable.measure(
        constraints.copy(minWidth = constraints.minWidth + extra, maxWidth = constraints.maxWidth + extra)
    )
    layout(placeable.width - extra, placeable.height) { placeable.place(-horizontal.roundToPx(), 0) }
}
