package `in`.iambhvsh.haze.presentation.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.images.TmdbImages
import `in`.iambhvsh.haze.data.remote.model.AnimeDto
import `in`.iambhvsh.haze.domain.model.WatchProgress
import `in`.iambhvsh.haze.presentation.components.ConnectedChoiceGroup
import `in`.iambhvsh.haze.presentation.components.LibraryEmptyState
import `in`.iambhvsh.haze.presentation.components.PosterCard
import `in`.iambhvsh.haze.presentation.components.ShelfHeader
import `in`.iambhvsh.haze.presentation.components.SkeletonBox
import `in`.iambhvsh.haze.presentation.components.byWidth
import `in`.iambhvsh.haze.presentation.components.squish

internal data class TimeShelves(val anime: Boolean, val time: Int, val fitting: List<WatchProgress>, val found: TimedPicks)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun AnimeChoice(anime: Boolean, onSelect: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
        ConnectedChoiceGroup(
            options = listOf(false, true),
            selected = anime,
            label = { stringResource(if (it) R.string.genre_anime else R.string.pick_anything) },
            onSelect = onSelect,
            modifier = Modifier.widthIn(max = 480.dp),
            colors = ToggleButtonDefaults.colors(
                containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f),
                contentColor = MaterialTheme.colorScheme.onSurface
            )
        )
    }
}

@Composable
internal fun ShelvesInTurn(
    shelves: TimeShelves,
    chosen: Boolean,
    left: Map<String, LeftToWatch>,
    onRetry: () -> Unit,
    onResume: (WatchProgress) -> Unit,
    onOpen: (AnimeDto) -> Unit
) {
    AnimatedContent(
        targetState = shelves,
        contentKey = { it.anime },
        transitionSpec = { fadeIn(tween(300, delayMillis = 120)) togetherWith fadeOut(tween(120)) using SizeTransform(clip = false) },
        label = "Shelves",
        modifier = Modifier.fillMaxWidth()
    ) { state ->
        val waiting = state.anime != chosen
        val strength by animateFloatAsState(if (waiting) 0.5f else 1f, tween(200, delayMillis = if (waiting) 150 else 0), label = "Waiting")
        ShelfColumn(state, left, onRetry, onResume, onOpen, Modifier.graphicsLayer { alpha = strength })
    }
}

@Composable
private fun ShelfColumn(
    shelves: TimeShelves,
    left: Map<String, LeftToWatch>,
    onRetry: () -> Unit,
    onResume: (WatchProgress) -> Unit,
    onOpen: (AnimeDto) -> Unit,
    modifier: Modifier
) {
    val (anime, time, fitting, found) = shelves
    val picks = found.picks.filter { it.fits(time, found.time) }
    val loading = found.loading || found.time != time
    val row = if (anime) "anime-" else ""
    Column(modifier.fillMaxWidth()) {
        Shelf(fitting) { begun ->
            Column {
                ShelfHeader(stringResource(R.string.home_pick_up), top = 20.dp)
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(begun, key = { it.key }) { item ->
                        BegunCard(item, left[item.key], time, { onResume(item) }, Modifier.animateItem())
                    }
                }
            }
        }
        Shelf(picks.filter { it.item.isMovie }) { films ->
            PickShelf("${row}films", stringResource(if (anime) R.string.home_anime_movies else R.string.time_films), films, large = true, onOpen)
        }
        Shelf(picks.filter { !it.item.isMovie }) { series ->
            PickShelf("${row}series", stringResource(if (anime) R.string.time_anime_series else R.string.time_series), series, large = false, onOpen)
        }
        when {
            picks.isNotEmpty() -> Unit
            loading -> Row(Modifier.padding(start = 16.dp, top = 28.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                repeat(2) { SkeletonBox(Modifier.weight(1f).aspectRatio(0.68f), shape = RoundedCornerShape(28.dp)) }
            }
            found.failed -> LibraryEmptyState(
                icon = Icons.Default.CloudOff,
                title = stringResource(R.string.home_error_title),
                body = stringResource(R.string.home_error_body),
                action = { Button(onClick = onRetry, shapes = ButtonDefaults.shapes()) { Text(stringResource(R.string.action_try_again)) } }
            )
            fitting.isEmpty() -> LibraryEmptyState(icon = Icons.Default.Timer, title = stringResource(R.string.time_none_title), body = stringResource(R.string.time_none_body))
        }
    }
}

@Composable
private fun <T> Shelf(items: List<T>, content: @Composable (List<T>) -> Unit) {
    val last = remember { mutableListOf(items) }
    if (items.isNotEmpty()) last[0] = items
    AnimatedVisibility(visible = items.isNotEmpty(), enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
        content(last[0])
    }
}

@Composable
private fun PickShelf(row: String, title: String, picks: List<TimedPick>, large: Boolean, onOpen: (AnimeDto) -> Unit) {
    val width = if (large) byWidth(compact = 184.dp, medium = 204.dp, expanded = 220.dp) else byWidth(compact = 136.dp, medium = 152.dp, expanded = 164.dp)
    Column {
        ShelfHeader(title, top = 24.dp)
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(picks, key = { it.item.titleKey }) { pick ->
                PosterCard(
                    mediaType = pick.item.kind,
                    id = pick.item.id,
                    title = pick.item.name,
                    posterPath = pick.item.posterPath,
                    backdropPath = pick.item.backdropPath,
                    row = "time/$row",
                    onOpen = { onOpen(pick.item) },
                    overlay = {
                        if (pick.minutes != null) Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.align(Alignment.BottomStart).padding(10.dp)
                        ) {
                            Text(
                                lengthInWords(pick.minutes),
                                style = if (large) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    },
                    modifier = Modifier.width(width).animateItem()
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun BegunCard(item: WatchProgress, left: LeftToWatch?, time: Int, onClick: () -> Unit, modifier: Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val room = left?.episodesIn(time)?.takeIf { it > 1 }
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = RoundedCornerShape(32.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        contentColor = Color.White,
        modifier = modifier.width(byWidth(compact = 304.dp, medium = 340.dp)).aspectRatio(16f / 9f).squish(interaction, 0.975f)
    ) {
        Box {
            AsyncImage(model = TmdbImages.url("w780", item.stillPath ?: item.backdropPath ?: item.posterPath), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.25f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.85f))))
            Row(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(start = 18.dp, end = 12.dp, bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(item.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(text = if (room != null) stringResource(R.string.time_room, room) else item.whereYouAre(), style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (item.fraction > 0f) {
                        LinearWavyProgressIndicator(
                            progress = { item.fraction },
                            color = MaterialTheme.colorScheme.primaryContainer,
                            trackColor = Color.White.copy(alpha = 0.3f),
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                        )
                    }
                }
                Surface(shape = MaterialShapes.Cookie9Sided.toShape(), color = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(56.dp)) {
                    Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(30.dp)) }
                }
            }
        }
    }
}
