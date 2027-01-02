package `in`.iambhvsh.haze.presentation.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.calculateTargetValue
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import `in`.iambhvsh.haze.R
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
internal fun Ruler(position: Animatable<Float, *>, time: Int, still: Boolean, modifier: Modifier) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val gap = with(density) { 16.dp.toPx() }
    // Dragging pulls the ruler along, so the time goes the other way.
    val way = if (LocalLayoutDirection.current == LayoutDirection.Rtl) 1f else -1f
    val focus = remember { MutableInteractionSource() }
    val focused by focus.collectIsFocusedAsState()
    val colors = MaterialTheme.colorScheme
    val measurer = rememberTextMeasurer()
    val label = MaterialTheme.typography.labelLarge
    val question = stringResource(R.string.time_question)
    val words = lengthInWords(time)
    val names = (LEAST_MINUTES..MOST_MINUTES step STEP_MINUTES).map { if (it % LABEL_EVERY == 0) lengthInWords(it) else null }
    fun goTo(mark: Int, speed: Float = 0f) {
        val target = mark.coerceIn(0, LAST_MARK).toFloat()
        scope.launch {
            if (still) position.snapTo(target)
            else position.animateTo(target, spring(dampingRatio = 0.85f, stiffness = 160f), speed)
        }
    }
    Canvas(
        modifier
            .fillMaxWidth()
            .height(92.dp)
            .then(if (focused) Modifier.border(3.dp, colors.primary, RoundedCornerShape(28.dp)) else Modifier)
            .clearAndSetSemantics {
                contentDescription = question
                stateDescription = words
                progressBarRangeInfo = ProgressBarRangeInfo(time.toFloat(), LEAST_MINUTES.toFloat()..MOST_MINUTES.toFloat(), LAST_MARK - 1)
                setProgress { goTo(((it - LEAST_MINUTES) / STEP_MINUTES).roundToInt()); true }
            }
            .onKeyEvent { event ->
                val by = when (event.key) {
                    Key.DirectionLeft -> way.toInt()
                    Key.DirectionRight -> -way.toInt()
                    else -> return@onKeyEvent false
                }
                if (event.type == KeyEventType.KeyDown) goTo(position.targetValue.roundToInt() + by)
                true
            }
            .focusable(interactionSource = focus)
            .pointerInput(way, gap) {
                detectTapGestures { tap -> goTo((position.value - way * (tap.x - size.width / 2f) / gap).roundToInt()) }
            }
            .draggable(
                state = rememberDraggableState { moved -> scope.launch { position.snapTo(position.value + way * moved / gap) } },
                orientation = Orientation.Horizontal,
                startDragImmediately = position.isRunning,
                onDragStopped = { velocity ->
                    val speed = way * velocity / gap
                    goTo(exponentialDecay<Float>(frictionMultiplier = 0.8f).calculateTargetValue(position.value, speed).roundToInt(), speed)
                }
            )
    ) {
        val at = position.value
        val middle = size.width / 2f
        val foot = 60.dp.toPx()
        for (mark in 0..LAST_MARK) {
            val away = abs(mark - at)
            val x = middle - way * (mark - at) * gap
            if (x < 0f || x > size.width) continue
            // Marks stand up as they come to the middle and fade towards the edges.
            val near = (1f - away / 5f).coerceAtLeast(0f).let { it * it }
            val seen = 1f - (abs(x - middle) / middle).let { it * it }
            val name = names[mark]
            val tall = lerp(if (name != null) 24.dp.toPx() else 14.dp.toPx(), 56.dp.toPx(), near)
            val wide = lerp(4.dp.toPx(), 9.dp.toPx(), near)
            val spent = mark <= at + 0.5f
            drawRoundRect(
                color = if (spent) colors.primary else colors.onSurfaceVariant,
                topLeft = Offset(x - wide / 2f, foot - tall),
                size = Size(wide, tall),
                cornerRadius = CornerRadius(wide / 2f),
                alpha = seen * if (spent) 1f else 0.4f
            )
            if (name != null) {
                val text = measurer.measure(name, label)
                drawText(
                    text,
                    color = if (near > 0.6f) colors.primary else colors.onSurfaceVariant,
                    topLeft = Offset(x - text.size.width / 2f, foot + 8.dp.toPx()),
                    alpha = seen
                )
            }
        }
    }
}
