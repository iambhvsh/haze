package `in`.iambhvsh.haze.presentation.player.components.exo

import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.type
import androidx.media3.exoplayer.ExoPlayer

internal fun handlePlayerDpadKey(
    event: KeyEvent,
    isLocked: Boolean,
    exoPlayer: ExoPlayer,
    onTogglePlayback: () -> Unit,
    onShowControls: () -> Unit,
    onSeekStep: (Int) -> Unit,
    onNextClick: (() -> Unit)?
): Boolean {
    if (isLocked) return false
    val code = event.nativeKeyEvent.keyCode
    val isDown = event.type == KeyEventType.KeyDown
    return when (code) {
        android.view.KeyEvent.KEYCODE_DPAD_CENTER,
        android.view.KeyEvent.KEYCODE_ENTER,
        android.view.KeyEvent.KEYCODE_NUMPAD_ENTER,
        android.view.KeyEvent.KEYCODE_SPACE,
        android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
            if (!isDown || event.nativeKeyEvent.repeatCount > 0) return false
            onTogglePlayback()
            true
        }
        android.view.KeyEvent.KEYCODE_MEDIA_PLAY -> {
            if (!isDown || event.nativeKeyEvent.repeatCount > 0) return false
            if (!exoPlayer.isPlaying) exoPlayer.play()
            onShowControls()
            true
        }
        android.view.KeyEvent.KEYCODE_MEDIA_PAUSE -> {
            if (!isDown || event.nativeKeyEvent.repeatCount > 0) return false
            if (exoPlayer.isPlaying) exoPlayer.pause()
            onShowControls()
            true
        }
        android.view.KeyEvent.KEYCODE_MEDIA_NEXT -> {
            if (!isDown || event.nativeKeyEvent.repeatCount > 0) return false
            onNextClick?.invoke()
            true
        }
        android.view.KeyEvent.KEYCODE_MEDIA_FAST_FORWARD,
        android.view.KeyEvent.KEYCODE_BUTTON_R1,
        android.view.KeyEvent.KEYCODE_DPAD_RIGHT -> {
            if (!isDown) return false
            onSeekStep(1)
            onShowControls()
            true
        }
        android.view.KeyEvent.KEYCODE_MEDIA_REWIND,
        android.view.KeyEvent.KEYCODE_BUTTON_L1,
        android.view.KeyEvent.KEYCODE_DPAD_LEFT -> {
            if (!isDown) return false
            onSeekStep(-1)
            onShowControls()
            true
        }
        android.view.KeyEvent.KEYCODE_DPAD_UP,
        android.view.KeyEvent.KEYCODE_DPAD_DOWN -> {
            if (!isDown) return false
            onShowControls()
            true
        }
        else -> false
    }
}
