package `in`.iambhvsh.haze.presentation.player.components.info

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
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
import `in`.iambhvsh.haze.data.remote.model.AnimeDto
import `in`.iambhvsh.haze.data.remote.model.distinctTitles
import `in`.iambhvsh.haze.data.remote.model.listKey
import `in`.iambhvsh.haze.presentation.components.PosterCard
import `in`.iambhvsh.haze.ui.theme.ExpressiveShapes
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun RecommendationRow(items: List<AnimeDto>, onOpen: (Int, String) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(items.distinctTitles(), key = { it.listKey() }) { anime ->
            PosterCard(
                mediaType = if (anime.mediaType == "tv") "tv" else "movie",
                id = anime.id,
                title = anime.name,
                posterPath = anime.posterPath,
                backdropPath = anime.backdropPath,
                row = "player",
                onOpen = { onOpen(anime.id, if (anime.mediaType == "tv") "tv" else "movie") },
                modifier = Modifier.width(132.dp)
            )
        }
    }
}

@Composable
internal fun RecommendationListItem(anime: AnimeDto, onOpen: (Int, String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp)
            .clip(ExpressiveShapes.medium)
            .clickable(onClickLabel = stringResource(R.string.misc_open_title, anime.name)) {
                onOpen(anime.id, if (anime.mediaType == "tv") "tv" else "movie")
            }
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = "https://image.tmdb.org/t/p/w185${anime.posterPath}",
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .width(64.dp)
                .aspectRatio(0.68f)
                .clip(ExpressiveShapes.small)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
        )
        Column(modifier = Modifier.padding(start = 14.dp)) {
            Text(
                text = anime.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            val meta = listOfNotNull(
                anime.date.take(4).takeIf { it.length == 4 },
                anime.voteAverage?.takeIf { it > 0 }?.let { String.format(Locale.US, "★ %.1f", it) }
            ).joinToString("  ·  ")
            if (meta.isNotEmpty()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
internal fun formatMinutes(minutes: Int) =
    if (minutes >= 60) stringResource(R.string.misc_duration_hm, minutes / 60, minutes % 60)
    else stringResource(R.string.misc_duration_m, minutes)

internal fun formatDay(isoDate: String): String =
    runCatching { LocalDate.parse(isoDate).format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault())) }
        .getOrDefault(isoDate)
