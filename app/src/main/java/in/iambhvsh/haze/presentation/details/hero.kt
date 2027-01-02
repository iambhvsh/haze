package `in`.iambhvsh.haze.presentation.details

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import `in`.iambhvsh.haze.ui.theme.AppMotion
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.images.TmdbImages
import `in`.iambhvsh.haze.data.remote.model.AnimeDetailsDto
import `in`.iambhvsh.haze.data.repository.TitleArt
import `in`.iambhvsh.haze.presentation.components.MeltingArtwork
import `in`.iambhvsh.haze.presentation.components.SharedArtwork
import `in`.iambhvsh.haze.presentation.components.TitleLogo
import `in`.iambhvsh.haze.presentation.components.onArtwork
import `in`.iambhvsh.haze.presentation.components.overSharedArtwork
import `in`.iambhvsh.haze.presentation.components.rememberTravellingShape
import `in`.iambhvsh.haze.presentation.components.sharedArtwork
import java.util.Locale

/** Leaves the Play button and the actions on the first screen of a phone. */
internal val detailsHeroHeight: Dp
    @Composable get() {
        val config = LocalConfiguration.current
        val height = config.screenHeightDp.dp
        return if (config.screenWidthDp < 600) minOf(height * 0.64f, config.screenWidthDp.dp * 1.5f) else (height * 0.62f).coerceIn(320.dp, 580.dp)
    }

/**
 * The artwork with the title in its own lettering. It needs only what the tapped card knew, so it is
 * on screen from the first frame; [details] fills in the facts when they arrive.
 */
@Composable
internal fun DetailsHero(
    name: String,
    posterPath: String?,
    backdropPath: String?,
    art: TitleArt?,
    details: AnimeDetailsDto?,
    isMovie: Boolean,
    artwork: SharedArtwork?,
    toCard: Boolean,
    wide: Boolean,
    scrolled: () -> Float
) {
    val travelling = if (toCard) rememberTravellingShape(artwork) else RectangleShape
    Box(Modifier.fillMaxWidth().height(detailsHeroHeight)) {
        MeltingArtwork(
            modifier = Modifier.fillMaxSize().sharedArtwork(artwork, travelling),
            meltFrom = if (wide) 0.3f else 0.46f
        ) {
            val drift = Modifier.fillMaxSize().graphicsLayer { translationY = scrolled() * 0.4f }
            // The picture from the card is already in memory; the large one fades in over it.
            AsyncImage(
                model = TmdbImages.url("w342", posterPath ?: backdropPath),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
                modifier = drift
            )
            val large = if (wide) backdropPath ?: posterPath else art?.let { it.cleanPosterPath ?: posterPath ?: backdropPath }
            if (large != null) {
                val context = LocalContext.current
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(TmdbImages.url(if (wide) "w1280" else "w780", large))
                        .crossfade(AppMotion.HERO_CROSSFADE_MS)
                        .build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter,
                    modifier = drift
                )
            }
        }
        Column(
            horizontalAlignment = if (wide) Alignment.Start else Alignment.CenterHorizontally,
            modifier = Modifier
                .align(if (wide) Alignment.BottomStart else Alignment.BottomCenter)
                .padding(start = 20.dp, end = 20.dp, bottom = 16.dp)
                .widthIn(max = 520.dp)
                .overSharedArtwork(artwork)
        ) {
            TitleLogo(name = name, art = art, centered = !wide)
            if (details != null) {
                DetailsFacts(details, isMovie, Modifier.padding(top = 14.dp))
                details.tagline?.takeIf { it.isNotBlank() }?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyLarge,
                        color = onArtwork.copy(alpha = 0.82f),
                        textAlign = if (wide) TextAlign.Start else TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            } else {
                // Holds the line's place, so the logo doesn't jump when the facts land.
                Text("", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 14.dp))
            }
        }
    }
}

/** "8.4 · 2024 · 3 seasons · New episodes coming". */
@Composable
private fun DetailsFacts(details: AnimeDetailsDto, isMovie: Boolean, modifier: Modifier = Modifier) {
    val parts = buildList {
        details.date.take(4).takeIf { it.length == 4 }?.let(::add)
        if (isMovie) {
            details.runtime?.takeIf { it > 0 }?.let { add(formatRuntime(it)) }
        } else {
            details.numberOfSeasons?.takeIf { it > 0 }?.let {
                add(if (it == 1) stringResource(R.string.season_count_one) else stringResource(R.string.season_count_other, it))
            }
            details.friendlyStatus()?.let { add(it) }
        }
    }
    val rating = details.voteAverage.takeIf { it > 0 }?.let { String.format(LocalLocale.current.platformLocale, "%.1f", it) }
    val spoken = listOfNotNull(rating?.let { stringResource(R.string.cd_rated_format, it) }).plus(parts).joinToString(". ")
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.semantics(mergeDescendants = true) { contentDescription = spoken }
    ) {
        if (rating != null) {
            Icon(Icons.Default.Star, contentDescription = null, tint = onArtwork, modifier = Modifier.size(16.dp))
            Text(
                " $rating" + if (parts.isEmpty()) "" else "  ·  ",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = onArtwork
            )
        }
        Text(
            parts.joinToString("  ·  "),
            style = MaterialTheme.typography.labelLarge,
            color = onArtwork.copy(alpha = 0.88f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** What TMDB's status means to someone deciding whether to start a series. */
@Composable
internal fun AnimeDetailsDto.friendlyStatus(): String? = when (status) {
    "Returning Series", "In Production", "Planned", "Pilot" -> stringResource(R.string.series_going)
    "Ended" -> stringResource(R.string.series_finished)
    "Canceled" -> stringResource(R.string.status_cancelled)
    else -> null
}
