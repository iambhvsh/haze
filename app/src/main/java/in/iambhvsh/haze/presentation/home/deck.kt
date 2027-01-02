package `in`.iambhvsh.haze.presentation.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.images.TmdbImages
import `in`.iambhvsh.haze.data.remote.model.AnimeDto
import `in`.iambhvsh.haze.presentation.components.ConnectedChoiceGroup
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion

internal const val PILE = 3
internal const val DEALS = 10
internal const val FACES = 7
internal const val LOAD_LIMIT_MS = 2_500L

internal enum class PickKind { ANYTHING, MOVIE, SERIES }
internal data class DeckCard(val id: Int, val item: AnimeDto)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun CloseButton(onClose: () -> Unit) {
    FilledTonalIconButton(onClick = onClose, shapes = IconButtonDefaults.shapes(), modifier = Modifier.size(48.dp)) {
        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.cd_close))
    }
}

@Composable
internal fun KindChoice(kind: PickKind, onSelect: (PickKind) -> Unit, modifier: Modifier) {
    ConnectedChoiceGroup(
        options = PickKind.entries,
        selected = kind,
        label = {
            stringResource(when (it) { PickKind.ANYTHING -> R.string.pick_anything; PickKind.MOVIE -> R.string.pick_movie; PickKind.SERIES -> R.string.pick_series })
        },
        onSelect = onSelect,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun Deck(pile: List<DeckCard>, settled: Boolean, dealt: () -> Float, pop: () -> Float, modifier: Modifier) {
    val fan by animateFloatAsState(if (settled) 1f else 0f, ExpressiveMotion.spatialSpec(), label = "Fan")
    val shape = RoundedCornerShape(32.dp)
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val width = minOf(maxWidth * 0.82f, maxHeight * 0.68f, 360.dp)
        val card = Modifier.size(width, width / 0.68f)
        if (pile.isEmpty()) {
            Box(card.clip(shape).background(MaterialTheme.colorScheme.surfaceContainerHigh), contentAlignment = Alignment.Center) {
                LoadingIndicator(Modifier.size(64.dp))
            }
        }
        pile.asReversed().forEach { entry ->
            key(entry.id) {
                val place = pile.indexOf(entry)
                val side = if (entry.id % 2 == 0) 1f else -1f
                AsyncImage(
                    model = TmdbImages.url("w500", entry.item.posterPath),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = card
                        .graphicsLayer {
                            val out = dealt()
                            if (place == 0) {
                                translationX = side * out * size.width * 1.3f
                                rotationZ = side * out * 16f
                                alpha = 1f - out * out * out
                                scaleX = pop()
                                scaleY = pop()
                            } else {
                                val depth = place - out
                                val scale = 1f - 0.05f * depth
                                scaleX = scale
                                scaleY = scale
                                rotationZ = side * depth.coerceAtMost(1f) * (4f + 4f * fan)
                                alpha = (PILE - depth).coerceIn(0f, 1f)
                            }
                        }
                        .clip(shape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                )
            }
        }
    }
}

@Composable
internal fun PickWords(picked: AnimeDto?, centered: Boolean, modifier: Modifier = Modifier) {
    val align = if (centered) TextAlign.Center else TextAlign.Start
    AnimatedContent(
        targetState = picked,
        transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(90)) },
        contentKey = { it?.titleKey },
        label = "Pick",
        modifier = modifier
    ) { item ->
        Column {
            Text(
                text = item?.name ?: stringResource(R.string.pick_shuffling),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Black,
                textAlign = align,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().semantics { if (item != null) liveRegion = LiveRegionMode.Polite }
            )
            Text(
                text = item?.overview.orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = align,
                minLines = 3,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun PickButtons(picked: AnimeDto?, onPlay: (AnimeDto) -> Unit, onOpen: (AnimeDto) -> Unit, onAgain: () -> Unit, modifier: Modifier) {
    val ready = picked != null
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = { picked?.let(onPlay) }, enabled = ready, shapes = ButtonDefaults.shapesFor(64.dp), modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp)) {
            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(30.dp))
            Text(stringResource(R.string.pick_play), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 8.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(onClick = onAgain, enabled = ready, shapes = ButtonDefaults.shapesFor(56.dp), contentPadding = PaddingValues(horizontal = 16.dp), modifier = Modifier.weight(1.4f).heightIn(min = 56.dp)) {
                Icon(Icons.Default.Casino, contentDescription = null)
                Text(stringResource(R.string.pick_again), style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 8.dp))
            }
            FilledTonalButton(onClick = { picked?.let(onOpen) }, enabled = ready, shapes = ButtonDefaults.shapesFor(56.dp), contentPadding = PaddingValues(horizontal = 16.dp), modifier = Modifier.weight(1f).heightIn(min = 56.dp)) {
                Icon(Icons.Outlined.Info, contentDescription = null)
                Text(stringResource(R.string.hero_about), style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
}
