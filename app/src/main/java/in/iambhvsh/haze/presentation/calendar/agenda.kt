package `in`.iambhvsh.haze.presentation.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.images.TmdbImages
import `in`.iambhvsh.haze.data.remote.model.AnimeDto
import `in`.iambhvsh.haze.data.repository.UpcomingItem
import `in`.iambhvsh.haze.data.repository.UpcomingKind
import `in`.iambhvsh.haze.presentation.components.LibraryEmptyState
import `in`.iambhvsh.haze.presentation.components.PosterCard
import `in`.iambhvsh.haze.ui.theme.ExpressiveShapes
import java.time.LocalDate

@Composable
internal fun AgendaRow(
    item: UpcomingItem,
    today: LocalDate,
    reminded: Boolean,
    onOpen: () -> Unit,
    onPlay: () -> Unit,
    onToggleReminder: () -> Unit,
    modifier: Modifier = Modifier
) {
    val released = !item.airDate.isAfter(today)
    val isNew = released && item.airDate.isAfter(today.minusDays(NEW_BADGE_DAYS))
    val line = episodeLine(item)
    val isMovie = item.kind == UpcomingKind.MOVIE
    Surface(
        onClick = onOpen,
        shape = ExpressiveShapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AsyncImage(
                model = TmdbImages.url("w300", item.stillPath ?: item.backdropPath ?: item.posterPath),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(width = 112.dp, height = 64.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            )
            Column(Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (line != null) {
                    Text(
                        text = line,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = if (isNew) stringResource(R.string.calendar_new_badge) else CalendarFormat.relative(item.airDate, today),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (isNew) FontWeight.Bold else FontWeight.Normal,
                    color = if (isNew) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            when {
                released && !isMovie -> FilledIconButton(onClick = onPlay, modifier = Modifier.size(48.dp)) {
                    Icon(
                        Icons.Default.PlayArrow,
                        contentDescription = stringResource(R.string.calendar_watch_now_cd, item.title)
                    )
                }
                isMovie && !released -> FilledTonalIconToggleButton(
                    checked = reminded,
                    onCheckedChange = { onToggleReminder() },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        if (reminded) Icons.Default.Notifications else Icons.Outlined.NotificationsNone,
                        contentDescription = stringResource(if (reminded) R.string.remind_on else R.string.remind_me)
                    )
                }
            }
        }
    }
}

@Composable
internal fun EmptyCalendar(state: CalendarUiState, onRetry: () -> Unit, onOpenSuggestion: (AnimeDto) -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LibraryEmptyState(
            icon = if (state.loadFailed) Icons.Default.CloudOff else Icons.Default.Event,
            title = stringResource(
                when {
                    state.loadFailed -> R.string.details_error_title
                    state.followedCount == 0 -> R.string.upcoming_none_title
                    state.items.isNotEmpty() -> R.string.nothing_here_title
                    else -> R.string.upcoming_quiet_title
                }
            ),
            body = stringResource(
                when {
                    state.loadFailed -> R.string.details_error_body
                    state.followedCount == 0 -> R.string.upcoming_none_body
                    state.items.isNotEmpty() -> R.string.upcoming_filter_body
                    else -> R.string.upcoming_quiet_body
                }
            ),
            action = {
                if (state.loadFailed) Button(onClick = onRetry, shapes = ButtonDefaults.shapes()) { Text(stringResource(R.string.action_try_again)) }
            }
        )
        if (state.suggestions.isNotEmpty()) {
            Box(Modifier.fillMaxWidth()) {
                SectionHeading(stringResource(R.string.calendar_suggestions))
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(top = 6.dp)
            ) {
                items(state.suggestions, key = { it.id }) { show ->
                    PosterCard(
                        mediaType = "tv",
                        id = show.id,
                        title = show.name,
                        posterPath = show.posterPath,
                        backdropPath = show.backdropPath,
                        row = "upcoming",
                        onOpen = { onOpenSuggestion(show) },
                        modifier = Modifier.width(132.dp)
                    )
                }
            }
        }
    }
}

private const val NEW_BADGE_DAYS = 3L
