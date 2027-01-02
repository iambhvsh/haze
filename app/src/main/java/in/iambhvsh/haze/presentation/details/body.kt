package `in`.iambhvsh.haze.presentation.details

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.remote.model.AnimeDetailsDto
import `in`.iambhvsh.haze.data.remote.model.VideoDto
import `in`.iambhvsh.haze.presentation.components.ShelfHeader

internal fun LazyListScope.detailsLowerItems(
    details: AnimeDetailsDto,
    isMovie: Boolean,
    mediaType: String,
    animeId: Int,
    rating: Int?,
    trailers: List<VideoDto>,
    onRate: (Int) -> Unit,
    onOpenPerson: (Int) -> Unit,
    onPlayTrailer: (VideoDto) -> Unit,
    onOpenTitle: (Int, String) -> Unit
) {
    item(key = "rating") {
        RatingCard(rating, onRate, Modifier.widthIn(max = 720.dp).padding(start = 16.dp, end = 16.dp, top = 28.dp))
    }
    if (details.cast.isNotEmpty()) {
        item(key = "cast") {
            ShelfHeader(stringResource(R.string.cast_title))
            CastRail(details.cast.take(20), onOpenPerson)
        }
    }
    if (trailers.isNotEmpty()) {
        item(key = "trailers") {
            ShelfHeader(stringResource(R.string.trailers_title))
            TrailerRail(trailers, onPlay = onPlayTrailer)
        }
    }
    val recommendations = details.recommendations?.results.orEmpty().filter { it.posterPath != null }
    if (recommendations.isNotEmpty()) {
        item(key = "more-like-this") {
            ShelfHeader(stringResource(R.string.details_more_like_this))
            RecommendationRail(recommendations, mediaType, "more-of-$animeId", onOpenTitle)
        }
    }
    item(key = "info") {
        ShelfHeader(stringResource(R.string.details_good_to_know))
        // A readable row length on tablets instead of label and value a screen apart.
        Box(Modifier.widthIn(max = 720.dp)) { InfoList(details, isMovie) }
    }
}
