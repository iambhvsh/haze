package `in`.iambhvsh.haze.presentation.tv

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade

object TvLayout {
    val ContentStart: Dp = 96.dp
    val PageStart: Dp = 56.dp
    val ContentEnd: Dp = 48.dp
    val PosterWidth: Dp = 104.dp
    val PosterHeight: Dp = 156.dp
    val LandscapeWidth: Dp = 196.dp
    val LandscapeHeight: Dp = 110.dp
    val CardGap: Dp = 14.dp
    val CardShape = RoundedCornerShape(10.dp)
    /** Vertical headroom so focused cards can scale without clipping. */
    val RowFocusPadding: Dp = 12.dp
}

const val TV_POSTER_BASE = "https://image.tmdb.org/t/p/w342"
const val TV_STILL_BASE = "https://image.tmdb.org/t/p/w500"
const val TV_BACKDROP_BASE = "https://image.tmdb.org/t/p/w1280"
const val TV_BACKDROP_LOW_BASE = "https://image.tmdb.org/t/p/w780"

@Composable
fun TvBackdrop(url: String?, modifier: Modifier = Modifier) {
    val reducedMotion = LocalTvReducedMotion.current
    val context = LocalContext.current
    if (reducedMotion) {
        if (url != null) {
            AsyncImage(
                model = ImageRequest.Builder(context).data(url).crossfade(false).build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = modifier
            )
        } else {
            Box(modifier)
        }
    } else {
        Crossfade(targetState = url, animationSpec = tween(400), label = "backdrop", modifier = modifier) { shown ->
            if (shown != null) {
                AsyncImage(
                    model = ImageRequest.Builder(context).data(shown).crossfade(false).build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(Modifier.fillMaxSize())
            }
        }
    }
}

@Composable
fun TvBackdropScrims(modifier: Modifier = Modifier) {
    val background = MaterialTheme.colorScheme.background
    Box(
        modifier
            .fillMaxSize()
            .background(
                Brush.horizontalGradient(
                    0f to background,
                    0.3f to background.copy(alpha = 0.85f),
                    0.7f to Color.Transparent
                )
            )
    )
    Box(
        modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0.3f to Color.Transparent,
                    0.75f to background.copy(alpha = 0.9f),
                    1f to background
                )
            )
    )
}

/** Aligns focused rows consistently below the top edge instead of creeping per scroll. */
@OptIn(ExperimentalFoundationApi::class)
fun tvRowPivot(headerSpace: Float): BringIntoViewSpec = object : BringIntoViewSpec {
    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
        // Already on screen with room for its row title: leave the list where it is.
        if (offset >= headerSpace && offset + size <= containerSize) return 0f
        return offset - headerSpace
    }
}

@Composable
fun TvRowHeader(title: String, modifier: Modifier = Modifier, start: Dp = TvLayout.ContentStart) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = modifier
            .padding(start = start)
            .semantics { heading() }
    )
}

/** Horizontal rail that restores focus to the last focused card when returning vertically. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun TvRail(
    title: String,
    modifier: Modifier = Modifier,
    start: Dp = TvLayout.ContentStart,
    state: LazyListState = rememberLazyListState(),
    content: LazyListScope.() -> Unit
) {
    Column(modifier) {
        TvRowHeader(title, start = start)
        LazyRow(
            state = state,
            modifier = Modifier
                .fillMaxWidth()
                .focusRestorer(),
            contentPadding = PaddingValues(
                start = start,
                end = TvLayout.ContentEnd,
                top = TvLayout.RowFocusPadding,
                bottom = TvLayout.RowFocusPadding
            ),
            horizontalArrangement = Arrangement.spacedBy(TvLayout.CardGap),
            content = content
        )
    }
}
