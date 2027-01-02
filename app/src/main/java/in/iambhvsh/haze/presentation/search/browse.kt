@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FilterVintage
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Nightlight
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SentimentVerySatisfied
import androidx.compose.material.icons.filled.TheaterComedy
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.remote.model.AnimeDto
import `in`.iambhvsh.haze.domain.model.BrowseGenre
import `in`.iambhvsh.haze.presentation.components.PosterCard
import `in`.iambhvsh.haze.ui.theme.ExpressiveShapes
import `in`.iambhvsh.haze.ui.theme.onScrim

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
internal fun LazyGridScope.browseContent(
    state: SearchUiState,
    genreArt: Map<BrowseGenre, AnimeDto>,
    onRecent: (String) -> Unit,
    onRemoveRecent: (String) -> Unit,
    onOpened: (OpenedTitle) -> Unit,
    onRemoveOpened: (OpenedTitle) -> Unit,
    onClearRecent: () -> Unit,
    onOpen: (AnimeDto) -> Unit,
    onGenre: (BrowseGenre) -> Unit
) {
    if (state.recent.isNotEmpty() || state.opened.isNotEmpty()) {
        item(key = "recent", span = FullWidth) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SectionLabel(stringResource(R.string.search_recent), Modifier.weight(1f))
                    TextButton(onClick = onClearRecent) { Text(stringResource(R.string.action_clear)) }
                }
                if (state.opened.isNotEmpty()) {
                    OpenedRow(state.opened, onOpened, onRemoveOpened)
                    if (state.recentWords.isNotEmpty()) Spacer(Modifier.height(14.dp))
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.recentWords.forEach { query ->
                        InputChip(
                            selected = false,
                            onClick = { onRecent(query) },
                            label = { Text(query) },
                            leadingIcon = { Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            trailingIcon = {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = stringResource(R.string.cd_remove_query, query),
                                    modifier = Modifier
                                        .clickable { onRemoveRecent(query) }
                                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                        .padding(15.dp)
                                )
                            },
                            shape = ExpressiveShapes.small
                        )
                    }
                }
            }
        }
    }

    item(key = "genres", span = FullWidth) {
        Column {
            SectionLabel(stringResource(R.string.search_mood))
            GenreWall(genreArt, icon = { it.icon() }, onGenre = onGenre)
        }
    }

    if (state.trending.isNotEmpty()) {
        item(key = "trending", span = FullWidth) { TrendingRow(state.trending, onOpen) }
    }
}

@Composable
internal fun TrendingRow(titles: List<AnimeDto>, onOpen: (AnimeDto) -> Unit) {
    Column {
        SectionLabel(stringResource(R.string.search_everyone_watching))
        LazyRow(
            modifier = Modifier.edgeToEdge(),
            contentPadding = PaddingValues(horizontal = PageEdge),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(titles, key = { "${it.isMovie}:${it.id}" }) { item ->
                PosterCard(
                    mediaType = if (item.isMovie) "movie" else "tv",
                    id = item.id,
                    title = item.name,
                    posterPath = item.posterPath,
                    backdropPath = item.backdropPath,
                    row = "search-trending",
                    onOpen = { onOpen(item) },
                    modifier = Modifier.width(132.dp)
                )
            }
        }
    }
}

/** The titles that recent searches led to. */
@Composable
private fun OpenedRow(titles: List<OpenedTitle>, onOpen: (OpenedTitle) -> Unit, onRemove: (OpenedTitle) -> Unit) {
    LazyRow(
        modifier = Modifier.edgeToEdge(),
        contentPadding = PaddingValues(horizontal = PageEdge),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(titles, key = { "${it.mediaType}:${it.id}" }) { title ->
            PosterCard(
                mediaType = title.mediaType,
                id = title.id,
                title = title.name,
                posterPath = title.posterPath,
                backdropPath = title.backdropPath,
                row = "search-opened",
                onOpen = { onOpen(title) },
                modifier = Modifier.animateItem().width(108.dp)
            ) {
                IconButton(onClick = { onRemove(title) }, modifier = Modifier.align(Alignment.TopEnd).size(48.dp)) {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.scrim.copy(alpha = 0.6f), contentColor = MaterialTheme.colorScheme.onScrim) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.cd_remove_query, title.name), modifier = Modifier.padding(6.dp).size(16.dp))
                    }
                }
            }
        }
    }
}

private fun BrowseGenre.icon(): ImageVector = when (this) {
    BrowseGenre.ANIME -> Icons.Default.FilterVintage
    BrowseGenre.ACTION -> Icons.Default.LocalFireDepartment
    BrowseGenre.COMEDY -> Icons.Default.SentimentVerySatisfied
    BrowseGenre.DRAMA -> Icons.Default.TheaterComedy
    BrowseGenre.SCI_FI -> Icons.Default.RocketLaunch
    BrowseGenre.ROMANCE -> Icons.Default.Favorite
    BrowseGenre.HORROR -> Icons.Default.Nightlight
    BrowseGenre.MYSTERY -> Icons.Default.Search
    BrowseGenre.CRIME -> Icons.Default.Gavel
    BrowseGenre.THRILLER -> Icons.Default.Bolt
    BrowseGenre.ANIMATION -> Icons.Default.Animation
    BrowseGenre.FAMILY -> Icons.Default.FamilyRestroom
    BrowseGenre.DOCUMENTARY -> Icons.Default.Videocam
}
