package `in`.iambhvsh.haze.presentation.components

import android.provider.Settings
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/** Shared theme motion specs that become instant when animator duration scale is 0. */
object ExpressiveMotion {
    /** True when the system animator scale is 0: motion must be instant. */
    @Composable
    fun reducedMotion(): Boolean {
        val context = LocalContext.current
        return remember {
            runCatching {
                Settings.Global.getFloat(
                    context.contentResolver,
                    Settings.Global.ANIMATOR_DURATION_SCALE, 1f
                ) == 0f
            }.getOrDefault(false)
        }
    }

    @Composable
    fun <T> effectsSpec(): AnimationSpec<T> =
        if (reducedMotion()) snap() else MaterialTheme.motionScheme.defaultEffectsSpec()

    @Composable
    fun <T> spatialSpec(): AnimationSpec<T> =
        if (reducedMotion()) snap() else MaterialTheme.motionScheme.defaultSpatialSpec()

    @Composable
    fun <T> fastEffectsSpec(): AnimationSpec<T> =
        if (reducedMotion()) snap() else MaterialTheme.motionScheme.fastEffectsSpec()

    @Composable
    fun finiteEffectsSpec(): FiniteAnimationSpec<Float> =
        if (reducedMotion()) snap() else MaterialTheme.motionScheme.defaultEffectsSpec()

    @Composable
    fun finiteSpatialSpec(): FiniteAnimationSpec<IntOffset> =
        if (reducedMotion()) snap() else MaterialTheme.motionScheme.defaultSpatialSpec()

    /** No overshoot so neighbouring layout shifts smoothly. */
    @Composable
    fun finiteSizeSpec(): FiniteAnimationSpec<IntSize> =
        if (reducedMotion()) snap() else spring(stiffness = 500f, dampingRatio = 1f)
}
