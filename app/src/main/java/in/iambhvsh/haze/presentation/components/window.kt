package `in`.iambhvsh.haze.presentation.components

import android.os.Build
import android.view.Window
import android.view.WindowManager
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.core.graphics.Insets
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

/** Provided at the app root so fullscreen screens can restore the user's choice. */
val LocalIgnoreSafeAreas = staticCompositionLocalOf { false }

/** Edge-to-edge always; [ignoreSafeAreas] also hides system bars so Android zeroes their insets. */
fun applyAppWindowChrome(window: Window, ignoreSafeAreas: Boolean) {
    WindowCompat.setDecorFitsSystemWindows(window, false)
    val controller = WindowInsetsControllerCompat(window, window.decorView)
    if (ignoreSafeAreas) {
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    } else {
        controller.show(WindowInsetsCompat.Type.systemBars())
    }
    setCutoutMode(window, drawIntoCutout = ignoreSafeAreas)
}

/** Fullscreen video: bars hidden until an edge swipe, picture into the cutout. */
fun applyImmersiveWindowChrome(window: Window) {
    WindowCompat.setDecorFitsSystemWindows(window, false)
    val controller = WindowInsetsControllerCompat(window, window.decorView)
    controller.hide(WindowInsetsCompat.Type.systemBars())
    controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    setCutoutMode(window, drawIntoCutout = true)
}

/** Re-hides bars after dialogs, sheets, keyboard, or recents bring them back on focus loss. */
fun reassertHiddenBars(window: Window) {
    WindowInsetsControllerCompat(window, window.decorView).hide(WindowInsetsCompat.Type.systemBars())
}

/** Clears only the display cutout inset, leaving bars, keyboard, and gesture areas intact. */
fun WindowInsetsCompat.withoutCutout(): WindowInsetsCompat =
    WindowInsetsCompat.Builder(this)
        .setInsets(WindowInsetsCompat.Type.displayCutout(), Insets.NONE)
        .build()

/** Uses shortEdges when off so Android 9-14 aren't letterboxed after exiting fullscreen. */
private fun setCutoutMode(window: Window, drawIntoCutout: Boolean) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
    val mode = when {
        !drawIntoCutout -> WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        else -> WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
    }
    if (window.attributes.layoutInDisplayCutoutMode != mode) {
        window.attributes = window.attributes.apply { layoutInDisplayCutoutMode = mode }
    }
}
