package `in`.iambhvsh.haze.presentation.player.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.positionChange
import kotlin.math.abs

internal enum class DragAxis { HORIZONTAL, VERTICAL }

/**
 * Claims a drag only once travel exceeds touch slop and [axis] leads the other by [DOMINANCE].
 * Mirrored rules ensure concurrent horizontal and vertical detectors never both claim a gesture.
 */
internal suspend fun PointerInputScope.detectAxisDragGestures(
    axis: DragAxis,
    onDragStart: (Offset) -> Unit = {},
    onDragEnd: () -> Unit = {},
    onDragCancel: () -> Unit = {},
    onDrag: (change: PointerInputChange, dragAmount: Float) -> Unit
) = awaitEachGesture {
    val down = awaitFirstDown(requireUnconsumed = false)
    val pointer = down.id
    val slop = viewConfiguration.touchSlop
    var travel = Offset.Zero

    // Phase one: watch without consuming until the direction is clear.
    var claimed: PointerInputChange? = null
    while (claimed == null) {
        val event = awaitPointerEvent()
        if (event.changes.count { it.pressed } > 1) return@awaitEachGesture
        val change = event.changes.firstOrNull { it.id == pointer } ?: return@awaitEachGesture
        if (!change.pressed || change.isConsumed) return@awaitEachGesture
        travel += change.positionChange()
        val along = abs(travel.along(axis))
        val across = abs(travel.across(axis))
        when {
            travel.getDistance() < slop -> Unit
            along > across * DOMINANCE -> claimed = change
            // The other axis won on this event; never claim later if the finger curves.
            across > along * DOMINANCE -> return@awaitEachGesture
            travel.getDistance() > slop * UNDECIDED_LIMIT -> return@awaitEachGesture
        }
    }

    claimed.consume()
    onDragStart(down.position)
    onDrag(claimed, travel.along(axis))

    // Phase two: the drag owns the gesture.
    while (true) {
        val event = awaitPointerEvent()
        val change = event.changes.firstOrNull { it.id == pointer }
        if (change == null || event.changes.count { it.pressed } > 1) {
            onDragCancel()
            return@awaitEachGesture
        }
        if (!change.pressed) {
            change.consume()
            onDragEnd()
            return@awaitEachGesture
        }
        val delta = change.positionChange().along(axis)
        change.consume()
        if (delta != 0f) onDrag(change, delta)
    }
}

private fun Offset.along(axis: DragAxis) = if (axis == DragAxis.HORIZONTAL) x else y
private fun Offset.across(axis: DragAxis) = if (axis == DragAxis.HORIZONTAL) y else x

private const val DOMINANCE = 1.5f
private const val UNDECIDED_LIMIT = 2.5f
