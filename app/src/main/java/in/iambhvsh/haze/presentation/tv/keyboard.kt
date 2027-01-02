package `in`.iambhvsh.haze.presentation.tv

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.Surface
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.remote.model.AnimeDto
import `in`.iambhvsh.haze.data.remote.model.distinctTitles
import `in`.iambhvsh.haze.data.remote.model.listKey
import `in`.iambhvsh.haze.domain.model.BrowseGenre

/** What has been typed, large, with a line under it like a text field. */
@Composable
internal fun QueryLine(query: String, genreLabel: String?) {
    Column {
        Text(
            text = when {
                query.isNotEmpty() -> query
                genreLabel != null -> genreLabel
                else -> stringResource(R.string.search_hint)
            },
            style = MaterialTheme.typography.headlineSmall,
            color = if (query.isEmpty() && genreLabel == null) MaterialTheme.colorScheme.onSurfaceVariant
            else MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
        )
        Spacer(Modifier.height(8.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(MaterialTheme.colorScheme.primary)
        )
    }
}

@Composable
internal fun Key(
    width: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    icon: ImageVector? = null,
    contentDescription: String? = null
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .size(width, KEY_SIZE)
            .then(if (contentDescription != null) Modifier.semantics { this.contentDescription = contentDescription } else Modifier),
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(10.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
            focusedContainerColor = MaterialTheme.colorScheme.onSurface,
            focusedContentColor = MaterialTheme.colorScheme.surface
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.12f)
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            } else if (label != null) {
                androidx.tv.material3.Text(label, style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
internal fun BrowsePane(
    recent: List<String>,
    trending: List<AnimeDto>,
    onSearchRecent: (String) -> Unit,
    onGenre: (BrowseGenre) -> Unit,
    onOpen: (AnimeDto) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(top = 36.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        if (recent.isNotEmpty()) {
            item(key = "recent") {
                PillRow(title = stringResource(R.string.search_recent)) {
                    items(recent, key = { it }) { query ->
                        TvPill(label = query, icon = Icons.Default.History, onClick = { onSearchRecent(query) })
                    }
                }
            }
        }
        item(key = "genres") {
            PillRow(title = stringResource(R.string.search_browse_genre)) {
                items(BrowseGenre.entries.toList(), key = { it.name }) { genre ->
                    TvPill(label = stringResource(genre.labelRes), onClick = { onGenre(genre) })
                }
            }
        }
        if (trending.isNotEmpty()) {
            item(key = "trending") {
                TvRail(title = stringResource(R.string.home_trending_now), start = 8.dp) {
                    items(trending.distinctTitles(), key = { it.listKey() }) { item ->
                        TvPosterCard(title = item.name, posterPath = item.posterPath, onClick = { onOpen(item) })
                    }
                }
            }
        }
    }
}

@Composable
private fun PillRow(title: String, content: LazyListScope.() -> Unit) {
    Column {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier
                .padding(start = 8.dp)
                .semantics { heading() }
        )
        LazyRow(
            contentPadding = PaddingValues(start = 8.dp, end = TvLayout.ContentEnd, top = 10.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
    }
}
