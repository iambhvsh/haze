package `in`.iambhvsh.haze.presentation.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.carousel.CarouselItemScope
import androidx.compose.material3.carousel.HorizontalMultiBrowseCarousel
import androidx.compose.material3.carousel.HorizontalUncontainedCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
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
import `in`.iambhvsh.haze.presentation.components.artworkOrigin
import `in`.iambhvsh.haze.presentation.components.byWidth
import `in`.iambhvsh.haze.presentation.components.isCompactWidth
import `in`.iambhvsh.haze.presentation.components.overSharedArtwork
import `in`.iambhvsh.haze.presentation.components.rememberSharedArtwork
import `in`.iambhvsh.haze.ui.theme.ExpressiveShapes
import `in`.iambhvsh.haze.ui.theme.onScrim

@OptIn(ExperimentalMaterial3Api::class)
private val CarouselItemScope.focus: Float
    get() {
        val info = carouselItemDrawInfo
        return if (info.maxSize > info.minSize) {
            ((info.size - info.minSize) / (info.maxSize - info.minSize)).coerceIn(0f, 1f)
        } else {
            1f
        }
    }

@Composable
internal fun RankedRail(row: String, items: List<AnimeDto>, onOpen: (AnimeDto) -> Unit, onHide: (AnimeDto) -> Unit) {
    val distinctItems = remember(items) { items.distinctTitles() }
    val posterWidth = byWidth(compact = 138.dp, medium = 160.dp, expanded = 176.dp)
    val posterHeight = posterWidth / 0.68f
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        itemsIndexed(distinctItems, key = { _, anime -> anime.listKey() }, contentType = { _, _ -> "ranked" }) { index, anime ->
            var menuOpen by remember { mutableStateOf(false) }
            val artwork = rememberSharedArtwork(artworkOrigin(row, anime.kind, anime.id))
            val numeral = rememberNumeral(index + 1, posterHeight * 0.46f)
            Box(
                Modifier
                    .size(width = posterWidth + numeral.width * 0.55f, height = posterHeight + 9.dp)
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            ) {
                PosterCard(
                    mediaType = anime.kind,
                    id = anime.id,
                    title = stringResource(R.string.ranked_title, index + 1, anime.name),
                    posterPath = anime.posterPath,
                    backdropPath = anime.backdropPath,
                    row = row,
                    showTitle = false,
                    onOpen = { onOpen(anime) },
                    onLongPress = { menuOpen = true },
                    modifier = Modifier.align(Alignment.TopEnd).width(posterWidth),
                    artwork = artwork
                )
                RankNumeral(
                    numeral = numeral,
                    artwork = anime.posterPath,
                    travelling = { artwork?.travelling == true },
                    modifier = Modifier.align(Alignment.BottomStart).overSharedArtwork(artwork)
                )
                NotInterestedMenu(menuOpen, onDismiss = { menuOpen = false }, onHide = { onHide(anime) })
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LandscapeRail(items: List<AnimeDto>, onOpen: (AnimeDto) -> Unit, onHide: (AnimeDto) -> Unit) {
    val card: @Composable CarouselItemScope.(Int) -> Unit = { index -> LandscapeCard(items[index], onOpen, onHide) }
    if (isCompactWidth) {
        HorizontalUncontainedCarousel(
            state = rememberCarouselState { items.size },
            itemWidth = 296.dp,
            itemSpacing = 8.dp,
            contentPadding = PaddingValues(horizontal = 16.dp),
            modifier = Modifier.fillMaxWidth().height(176.dp),
            content = card
        )
    } else {
        HorizontalMultiBrowseCarousel(
            state = rememberCarouselState { items.size },
            preferredItemWidth = byWidth(compact = 300.dp, medium = 380.dp, expanded = 420.dp),
            itemSpacing = 8.dp,
            contentPadding = PaddingValues(horizontal = 16.dp),
            modifier = Modifier.fillMaxWidth().height(byWidth(compact = 176.dp, medium = 220.dp, expanded = 240.dp)),
            content = card
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CarouselItemScope.LandscapeCard(anime: AnimeDto, onOpen: (AnimeDto) -> Unit, onHide: (AnimeDto) -> Unit) {
    var menuOpen by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .maskClip(ExpressiveShapes.extraLarge)
            .titleClickable(anime, onOpen) { menuOpen = true }
    ) {
        NotInterestedMenu(menuOpen, onDismiss = { menuOpen = false }, onHide = { onHide(anime) })
        AsyncImage(
            model = "https://image.tmdb.org/t/p/w780${anime.backdropPath}",
            contentDescription = anime.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(0.5f to Color.Transparent, 1f to MaterialTheme.colorScheme.scrim.copy(alpha = 0.8f)))
        )
        Text(
            text = anime.name,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onScrim,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.align(Alignment.BottomStart).padding(horizontal = 20.dp, vertical = 16.dp).graphicsLayer { alpha = focus }
        )
    }
}
