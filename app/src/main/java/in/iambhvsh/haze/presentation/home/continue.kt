package `in`.iambhvsh.haze.presentation.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import `in`.iambhvsh.haze.domain.model.WatchProgress
import `in`.iambhvsh.haze.presentation.components.byWidth
import `in`.iambhvsh.haze.presentation.components.isCompactWidth

/**
 * What the viewer is part way through. A phone shows the latest as one big card with the others
 * stacked behind it, to be swiped off like a pile of tickets; a tablet has room for a row.
 */
@Composable
fun ContinueWatchingRail(
    items: List<WatchProgress>,
    left: Map<String, LeftToWatch>,
    onResume: (WatchProgress) -> Unit,
    onOpenDetails: (WatchProgress) -> Unit,
    onRemove: (WatchProgress) -> Unit
) {
    if (!isCompactWidth) {
        val width = byWidth(compact = 300.dp, medium = 340.dp, expanded = 380.dp)
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(items, key = { "${it.mediaType}:${it.tmdbId}" }) { item ->
                ContinueCard(item, left[item.key]?.finishLine(), left[item.key]?.episodes ?: 0, { onResume(item) }, { onOpenDetails(item) }, { onRemove(item) }, Modifier.width(width).animateItem())
            }
        }
        return
    }
    val pager = rememberPagerState { items.size }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // Room at the end for the edges of the next cards.
        val peek = if (items.size > 1) 26.dp else 0.dp
        val cardWidth = maxWidth - 32.dp - peek
        HorizontalPager(
            state = pager,
            key = { items.getOrNull(it)?.let { item -> "${item.mediaType}:${item.tmdbId}" } ?: it },
            pageSize = PageSize.Fixed(cardWidth),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp + peek),
            beyondViewportPageCount = 1,
            modifier = Modifier.fillMaxWidth()
        ) { page ->
            val item = items.getOrNull(page) ?: return@HorizontalPager
            ContinueCard(
                item = item,
                finish = left[item.key]?.finishLine(),
                episodesLeft = left[item.key]?.episodes ?: 0,
                onResume = { onResume(item) },
                onOpenDetails = { onOpenDetails(item) },
                onRemove = { onRemove(item) },
                modifier = Modifier
                    .zIndex(-page.toFloat())
                    .graphicsLayer {
                        // How many cards down the pile this one is; negative once it has been swiped off.
                        val depth = page - pager.currentPage - pager.currentPageOffsetFraction
                        if (depth > 0f) {
                            val scale = 1f - 0.07f * depth.coerceAtMost(3f)
                            scaleX = scale
                            scaleY = scale
                            // Back to the top card's place, then out by one edge per card.
                            val shrink = size.width * (1f - scale) / 2f
                            val shift = -depth * size.width + shrink + 13.dp.toPx() * depth.coerceAtMost(2f)
                            translationX = if (rtl) -shift else shift
                            alpha = (3f - depth).coerceIn(0f, 1f)
                        }
                    }
            )
        }
    }
}
