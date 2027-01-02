package `in`.iambhvsh.haze.presentation.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.VisibilityOff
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.remote.model.AnimeDto
import `in`.iambhvsh.haze.data.remote.model.distinctTitles
import `in`.iambhvsh.haze.data.remote.model.listKey
import `in`.iambhvsh.haze.presentation.components.PosterCard
import `in`.iambhvsh.haze.presentation.components.TitlePreview
import `in`.iambhvsh.haze.presentation.components.TitlePreviews
import `in`.iambhvsh.haze.presentation.components.byWidth

@Composable
internal fun PosterRail(row: String, items: List<AnimeDto>, onOpen: (AnimeDto) -> Unit, onHide: (AnimeDto) -> Unit) {
    val distinctItems = remember(items) { items.distinctTitles() }
    val posterWidth = byWidth(compact = 132.dp, medium = 152.dp, expanded = 164.dp)
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(distinctItems, key = { it.listKey() }, contentType = { "poster" }) { anime ->
            var menuOpen by remember { mutableStateOf(false) }
            Box(Modifier.animateItem()) {
                PosterCard(
                    mediaType = anime.kind,
                    id = anime.id,
                    title = anime.name,
                    posterPath = anime.posterPath,
                    backdropPath = anime.backdropPath,
                    row = row,
                    onOpen = { onOpen(anime) },
                    onLongPress = { menuOpen = true },
                    modifier = Modifier.width(posterWidth)
                )
                NotInterestedMenu(menuOpen, onDismiss = { menuOpen = false }, onHide = { onHide(anime) })
            }
        }
    }
}

@Composable
internal fun MatchRail(matches: List<MatchUi>, onOpen: (AnimeDto) -> Unit) {
    val posterWidth = byWidth(compact = 148.dp, medium = 164.dp, expanded = 176.dp)
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(matches, key = { it.key }) { match ->
            Column(modifier = Modifier.width(posterWidth).animateItem()) {
                PosterCard(
                    mediaType = match.item.kind,
                    id = match.item.id,
                    title = match.item.name,
                    posterPath = match.item.posterPath,
                    backdropPath = match.item.backdropPath,
                    row = "matches",
                    onOpen = { onOpen(match.item) },
                    overlay = {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.tertiary,
                            contentColor = MaterialTheme.colorScheme.onTertiary,
                            modifier = Modifier.align(Alignment.TopStart).padding(8.dp)
                        ) {
                            Text(
                                stringResource(R.string.match_percent, match.percent),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                )
                match.becauseName?.let { name ->
                    Text(
                        text = stringResource(R.string.match_because, name),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp, start = 6.dp, end = 6.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun Modifier.titleClickable(anime: AnimeDto, onOpen: (AnimeDto) -> Unit, onLongPress: () -> Unit): Modifier {
    val haptics = LocalHapticFeedback.current
    return combinedClickable(
        onClickLabel = stringResource(R.string.misc_open_title, anime.name),
        onLongClickLabel = stringResource(R.string.misc_more_options),
        onLongClick = {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onLongPress()
        },
        onClick = {
            TitlePreviews.remember(anime.kind, anime.id, TitlePreview(anime.name, anime.posterPath, anime.backdropPath))
            onOpen(anime)
        }
    )
}

@Composable
internal fun NotInterestedMenu(expanded: Boolean, onDismiss: () -> Unit, onHide: () -> Unit) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        DropdownMenuItem(
            text = { Text(stringResource(R.string.home_not_interested)) },
            leadingIcon = { Icon(Icons.Default.VisibilityOff, contentDescription = null) },
            onClick = { onDismiss(); onHide() }
        )
    }
}
