package `in`.iambhvsh.haze.presentation.player.session

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import kotlin.math.abs

private enum class DragAxis { Horizontal, Vertical }

/** Tracks mini-player drags in the stationary parent so moving the card does not feed back into deltas. */
internal fun Modifier.miniPlayerDrag(
    key: String,
    expandDistance: Float,
    flingSpeed: Float,
    haptics: HapticFeedback,
    isTransitionStarted: () -> Boolean,
    currentOffset: () -> Offset,
    onCancelSettle: () -> Unit,
    onDragPosition: (Offset) -> Unit,
    onExpand: () -> Unit,
    onSettle: (target: Offset, velocity: Offset, dismiss: Boolean) -> Unit
): Modifier = pointerInput(key, expandDistance, flingSpeed) {
    val tracker = VelocityTracker()
    var axis: DragAxis? = null
    var total = Offset.Zero
    var start = Offset.Zero
    var active: Offset? = null
    detectDragGestures(
        onDragStart = {
            if (!isTransitionStarted()) {
                onCancelSettle()
                start = currentOffset()
                active = start
                onDragPosition(start)
                tracker.resetTracking()
                axis = null
                total = Offset.Zero
            }
        },
        onDragEnd = {
            val current = active
            if (current != null && !isTransitionStarted()) {
                val velocity = tracker.calculateVelocity()
                val x = current.x
                val flyingSideways = abs(velocity.x) > flingSpeed &&
                    abs(total.x) > expandDistance / 3f && velocity.x * x > 0
                val flyingUp = velocity.y < -flingSpeed && total.y < -expandDistance / 3f
                active = null
                when {
                    axis == DragAxis.Vertical && (total.y < -expandDistance || flyingUp) -> {
                        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                        onExpand()
                    }
                    axis == DragAxis.Horizontal && (abs(x) > size.width * 0.30f || flyingSideways) -> {
                        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                        val edge = if (x < 0) -size.width.toFloat() else size.width.toFloat()
                        onSettle(Offset(edge, 0f), Offset(velocity.x, 0f), true)
                    }
                    else -> onSettle(
                        Offset.Zero,
                        when (axis) {
                            DragAxis.Horizontal -> Offset(velocity.x, 0f)
                            DragAxis.Vertical -> Offset(0f, velocity.y * 0.55f)
                            null -> Offset.Zero
                        },
                        false
                    )
                }
            }
        },
        onDragCancel = {
            if (!isTransitionStarted() && active != null) {
                active = null
                onSettle(Offset.Zero, Offset.Zero, false)
            }
        }
    ) { change, delta ->
        if (!isTransitionStarted() && active != null) {
            change.consume()
            tracker.addPosition(change.uptimeMillis, change.position)
            total += delta
            val currentAxis = axis ?: run {
                // Sideways dismisses and stops playback, so it needs a clearly sideways
                // hand; anything near diagonal is the far more common pull up to open.
                val resolved = if (abs(total.x) > abs(total.y) * 1.5f) DragAxis.Horizontal else DragAxis.Vertical
                axis = resolved
                resolved
            }
            val next = when (currentAxis) {
                DragAxis.Horizontal -> Offset(start.x + total.x, start.y)
                DragAxis.Vertical -> Offset(
                    start.x,
                    (start.y + total.y * 0.55f).coerceIn(-size.height * 0.65f, 0f)
                )
            }
            active = next
            onDragPosition(next)
        }
    }
}
