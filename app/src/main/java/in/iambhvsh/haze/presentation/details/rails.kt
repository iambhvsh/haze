package `in`.iambhvsh.haze.presentation.details

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.images.TmdbImages
import `in`.iambhvsh.haze.data.remote.model.AnimeDto
import `in`.iambhvsh.haze.data.remote.model.CastDto
import `in`.iambhvsh.haze.data.remote.model.VideoDto
import `in`.iambhvsh.haze.data.remote.model.distinctTitles
import `in`.iambhvsh.haze.data.remote.model.listKey
import `in`.iambhvsh.haze.presentation.components.PosterCard
import `in`.iambhvsh.haze.presentation.components.squish

/** Portraits in a run of different shapes, so a row of faces doesn't read as a row of buttons. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun CastRail(cast: List<CastDto>, onOpenPerson: (Int) -> Unit) {
    val shapes = listOf(
        MaterialShapes.Cookie9Sided.toShape(),
        MaterialShapes.Circle.toShape(),
        MaterialShapes.Cookie6Sided.toShape(),
        MaterialShapes.Square.toShape(),
        MaterialShapes.Cookie12Sided.toShape(),
        MaterialShapes.Gem.toShape()
    )
    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        itemsIndexed(cast, key = { _, person -> person.id }) { index, person ->
            val interaction = remember { MutableInteractionSource() }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(112.dp)
                    .squish(interaction)
                    .clickable(interaction, indication = null, onClickLabel = stringResource(R.string.misc_open_title, person.name)) { onOpenPerson(person.id) }
                    .semantics(mergeDescendants = true) {}
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(104.dp).clip(shapes[index % shapes.size]).background(MaterialTheme.colorScheme.secondaryContainer)
                ) {
                    if (person.profilePath == null) {
                        Text(
                            person.name.split(' ').mapNotNull { it.firstOrNull()?.uppercase() }.take(2).joinToString(""),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    AsyncImage(
                        model = TmdbImages.url("w185", person.profilePath),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        // Faces sit in the upper part of a portrait.
                        alignment = Alignment.TopCenter,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Text(
                    person.name,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 8.dp)
                )
                person.role?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun TrailerRail(trailers: List<VideoDto>, onPlay: (VideoDto) -> Unit) {
    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(trailers, key = { it.id }) { video ->
            val interaction = remember { MutableInteractionSource() }
            Column(
                Modifier
                    .width(264.dp)
                    .squish(interaction)
                    .clickable(interaction, indication = null, onClickLabel = stringResource(R.string.trailer_play, video.name)) { onPlay(video) }
            ) {
                Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(28.dp)).background(MaterialTheme.colorScheme.surfaceContainerHighest)) {
                    AsyncImage(
                        model = "https://img.youtube.com/vi/${video.key}/hqdefault.jpg",
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Surface(
                        shape = MaterialShapes.Cookie9Sided.toShape(),
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.align(Alignment.Center).size(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(30.dp)) }
                    }
                }
                Text(
                    video.name,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 8.dp, start = 8.dp, end = 8.dp)
                )
            }
        }
    }
}

@Composable
internal fun RecommendationRail(items: List<AnimeDto>, defaultMediaType: String, row: String, onOpen: (Int, String) -> Unit) {
    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(items.distinctTitles(defaultMediaType), key = { it.listKey(defaultMediaType) }) { item ->
            val type = item.mediaType?.takeIf { it == "movie" || it == "tv" } ?: defaultMediaType
            PosterCard(
                mediaType = type,
                id = item.id,
                title = item.name,
                posterPath = item.posterPath,
                backdropPath = item.backdropPath,
                row = row,
                onOpen = { onOpen(item.id, type) },
                modifier = Modifier.width(132.dp)
            )
        }
    }
}
