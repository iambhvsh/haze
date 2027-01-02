package `in`.iambhvsh.haze.presentation.player

import android.app.Activity
import android.content.pm.ActivityInfo
import android.hardware.display.DisplayManager
import android.os.Build
import android.view.Display
import android.view.Surface
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import `in`.iambhvsh.haze.presentation.components.applyAppWindowChrome
import `in`.iambhvsh.haze.presentation.components.applyImmersiveWindowChrome

internal fun enterPlayerFullscreen(activity: Activity?, onFullscreenChange: (Boolean) -> Unit) {
    activity?.let { act ->
        act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        applyImmersiveWindowChrome(act.window)
    }
    onFullscreenChange(true)
}

internal fun togglePlayerRotationLock(
    activity: Activity?,
    isRotationLocked: Boolean,
    onRotationLockChange: (Boolean) -> Unit
) {
    val act = activity ?: return
    val next = !isRotationLocked
    onRotationLockChange(next)
    act.requestedOrientation = if (next) {
        val rotation = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            act.display?.rotation
        } else {
            act.getSystemService(DisplayManager::class.java)?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation
        }
        if (rotation == Surface.ROTATION_270) {
            ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        }
    } else {
        ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
    }
}

internal fun exitPlayerFullscreen(
    activity: Activity?,
    ignoreSafeAreas: Boolean,
    onRotationLockChange: (Boolean) -> Unit,
    onFullscreenChange: (Boolean) -> Unit
) {
    onRotationLockChange(false)
    activity?.let { act ->
        act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        // Respect ignoreSafeAreas instead of forcing system bars back on.
        applyAppWindowChrome(act.window, ignoreSafeAreas)
    }
    onFullscreenChange(false)
}

/** Keeps fullscreen and orientation intact when replacing the player route for another episode. */
internal object PlayerFullscreenMemory {
    private var pending: Boolean = false
    private var fullscreen: Boolean = false
    private var rotationLocked: Boolean = false

    val isTransitioning: Boolean get() = pending

    fun saveForNextEpisode(isFullscreen: Boolean, isRotationLocked: Boolean) {
        if (!isFullscreen && !isRotationLocked) return
        pending = true
        fullscreen = isFullscreen
        rotationLocked = isRotationLocked
    }

    fun consume(): Pair<Boolean, Boolean> {
        val result = fullscreen to rotationLocked
        pending = false
        fullscreen = false
        rotationLocked = false
        return result
    }
}

@Composable
internal fun PlayerWindowEffects(
    activity: Activity?,
    tvControls: Boolean,
    isFullscreen: Boolean,
    isCasting: Boolean,
    nativeHdr: Boolean,
    showServerPicker: Boolean,
    ignoreSafeAreas: () -> Boolean,
    onEnterFullscreen: () -> Unit,
    onExitFullscreen: () -> Unit,
    onDismissServerPicker: () -> Unit
) {
    LaunchedEffect(isCasting) {
        if (isCasting && isFullscreen) onExitFullscreen()
    }

    LaunchedEffect(tvControls, isFullscreen) {
        if ((tvControls || isFullscreen) && !isCasting) onEnterFullscreen()
    }

    DisposableEffect(activity, nativeHdr, isCasting) {
        val window = activity?.window
        val previous = window?.colorMode
        if (nativeHdr && !isCasting) window?.colorMode = ActivityInfo.COLOR_MODE_HDR
        onDispose {
            if (window != null && previous != null && nativeHdr && !isCasting) window.colorMode = previous
        }
    }

    BackHandler(enabled = !tvControls && isFullscreen) {
        onExitFullscreen()
    }
    BackHandler(enabled = tvControls && showServerPicker) {
        onDismissServerPicker()
    }

    DisposableEffect(Unit) {
        onDispose {
            if (PlayerFullscreenMemory.isTransitioning) return@onDispose
            activity?.let { act ->
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                val window = act.window
                applyAppWindowChrome(window, ignoreSafeAreas())
                window.attributes = window.attributes.apply {
                    screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                }
            }
        }
    }
}
