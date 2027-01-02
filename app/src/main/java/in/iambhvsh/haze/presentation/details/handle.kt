package `in`.iambhvsh.haze.presentation.details

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.verticalDrag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.data.remote.model.EpisodeDto
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlin.math.roundToInt

/**
 * The handle at the edge of a long list. Pressing it brings out a bubble with the episode number, whose
 * scalloped edge rolls along as it is dragged. Screen readers skip it: the search box does the same job.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ScrollHandle(list: LazyListState, shown: List<EpisodeDto>, dragging: Boolean, onDragging: (Boolean) -> Unit, modifier: Modifier) {
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val latestShown by rememberUpdatedState(shown)
    val latestDragging by rememberUpdatedState(onDragging)
    var dragged by remember { mutableFloatStateOf(0f) }
    var target by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(list) { snapshotFlow { target }.filterNotNull().collectLatest { list.scrollToItem(it) } }
    val scrolled by remember(list) {
        derivedStateOf {
            val info = list.layoutInfo
            val room = info.totalItemsCount - info.visibleItemsInfo.size
            if (room <= 0) 0f else (list.firstVisibleItemIndex / room.toFloat()).coerceIn(0f, 1f)
        }
    }
    val thick by animateDpAsState(if (dragging) 14.dp else 6.dp, ExpressiveMotion.spatialSpec(), label = "Handle width")
    val bubble by animateFloatAsState(if (dragging) 1f else 0f, ExpressiveMotion.spatialSpec(), label = "Bubble")

    BoxWithConstraints(
        modifier
            .fillMaxHeight()
            .width(HANDLE_LANE)
            .clearAndSetSemantics { }
            .pointerInput(Unit) {
                val handle = HANDLE_HEIGHT.toPx()
                fun moveTo(y: Float) {
                    dragged = ((y - handle / 2f) / (size.height - handle).coerceAtLeast(1f)).coerceIn(0f, 1f)
                    val index = (dragged * latestShown.lastIndex).roundToInt().coerceAtLeast(0)
                    if (index != target) {
                        target = index
                        haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                    }
                }
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    latestDragging(true)
                    try {
                        moveTo(down.position.y)
                        verticalDrag(down.id) { change ->
                            change.consume()
                            moveTo(change.position.y)
                        }
                    } finally {
                        latestDragging(false)
                        target = null
                    }
                }
            }
    ) {
        val travel = with(density) { (maxHeight - HANDLE_HEIGHT).toPx() }
        val at: () -> Float = { if (dragging) dragged else scrolled }
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .offset { IntOffset(0, (at() * travel).roundToInt()) }
                .size(thick.coerceAtLeast(2.dp), HANDLE_HEIGHT)
                .background(if (dragging) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, CircleShape)
        )
        if (bubble > 0.01f) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset { IntOffset(-HANDLE_LANE.roundToPx(), (at() * travel + (HANDLE_HEIGHT - BUBBLE).toPx() / 2f).roundToInt()) }
                    // Wider than the lane it hangs from.
                    .requiredSize(BUBBLE)
                    .graphicsLayer {
                        translationX = -(BUBBLE - HANDLE_LANE).toPx() / 2f
                        scaleX = bubble
                        scaleY = bubble
                        alpha = bubble.coerceIn(0f, 1f)
                    }
            ) {
                Box(Modifier.fillMaxSize().graphicsLayer { rotationZ = at() * 720f }.background(MaterialTheme.colorScheme.primary, MaterialShapes.Cookie9Sided.toShape()))
                val index = (at() * shown.lastIndex).roundToInt().coerceIn(0, shown.lastIndex.coerceAtLeast(0))
                Text(
                    "${shown.getOrNull(index)?.episodeNumber ?: ""}",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onPrimary,
                    maxLines = 1
                )
            }
        }
    }
}

internal val HANDLE_LANE = 36.dp
private val HANDLE_HEIGHT = 56.dp
private val BUBBLE = 96.dp
