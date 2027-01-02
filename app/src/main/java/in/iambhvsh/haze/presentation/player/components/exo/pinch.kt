package `in`.iambhvsh.haze.presentation.player.components.exo

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.media3.exoplayer.ExoPlayer

internal fun Modifier.playerPinchGestures(
    exoPlayer: ExoPlayer,
    panelOpen: Boolean,
    haptics: HapticFeedback,
    handlers: PlayerGestureHandlers
): Modifier = this.pointerInput(exoPlayer, panelOpen) {
    if (panelOpen) return@pointerInput
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        if (handlers.isLocked() || handlers.dpadControls()) return@awaitEachGesture
        var zoom = 1f
        var pinching = false
        try {
            do {
                val event = awaitPointerEvent()
                if (event.changes.count { it.pressed } >= 2 && !handlers.isLocked()) {
                    pinching = true
                    zoom = (zoom * event.calculateZoom()).coerceIn(0.85f, 1.3f)
                    handlers.setPinchPreview(zoom)
                    event.changes.forEach { it.consume() }
                }
            } while (event.changes.any { it.pressed })
        } finally {
            handlers.setPinchPreview(1f)
        }
        if (pinching && !handlers.isLocked()) {
            when {
                zoom > 1.1f && handlers.videoScale() != VideoScale.ZOOM -> {
                    // A fill is refused when it would crop more than the picture can
                    // spare: a portrait clip in a landscape window keeps its letterbox.
                    // A shape nobody has reported yet is taken on trust here, as the
                    // HUD takes it; the revocation gives the picture back if the fill
                    // turns out to be one this clip cannot afford.
                    val video = handlers.videoAspect()
                    if (video == null || isZoomToFillAvailable(
                            video,
                            size.width.toFloat() / size.height
                        )
                    ) {
                        handlers.changeVideoScale(VideoScale.ZOOM)
                    } else {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                }
                zoom < 0.9f && handlers.videoScale() != VideoScale.FIT -> handlers.changeVideoScale(VideoScale.FIT)
            }
        }
    }
}
