package `in`.iambhvsh.haze.presentation.tv

import android.app.ActivityManager
import android.app.UiModeManager
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember

/** True when reduced motion is enabled in settings or system animator scale is 0. */
val LocalTvReducedMotion = compositionLocalOf { false }

/** True on low-RAM TVs or when reduced animations are enabled (lighter images and fewer transitions). */
val LocalTvLowPerf = compositionLocalOf { false }

/** True on Android TV / Google TV devices driven by a remote rather than touch. */
object TvDetect {
    fun isTv(context: Context): Boolean {
        val pm = context.packageManager
        if (pm.hasSystemFeature(PackageManager.FEATURE_LEANBACK)) return true
        val uiMode = (context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager)
            ?.currentModeType ?: Configuration.UI_MODE_TYPE_UNDEFINED
        return uiMode == Configuration.UI_MODE_TYPE_TELEVISION
    }

    /** True on devices flagged low-RAM by Android (common on older TV sticks and boxes). */
    fun isLowRam(context: Context): Boolean {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        return am?.isLowRamDevice == true
    }

    /** Honor the system animator scale: no focus zoom when the user disabled animation. */
    fun animationsEnabled(context: Context): Boolean = runCatching {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE, 1f
        ) != 0f
    }.getOrDefault(true)
}

/** Remembers whether this device is a TV; TV mode never changes at runtime. */
@Composable
fun rememberTvMode(): Boolean {
    val context = androidx.compose.ui.platform.LocalContext.current
    return remember { TvDetect.isTv(context) }
}
