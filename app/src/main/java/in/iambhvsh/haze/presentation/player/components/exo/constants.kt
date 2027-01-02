@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.player.components.exo

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.media3.ui.AspectRatioFrameLayout
import `in`.iambhvsh.haze.R
import kotlin.math.roundToInt

internal const val BOOST_SPEED_MIN = 2f
internal const val BOOST_SPEED_MAX = 4f
internal const val BOOST_SPEED_STEP = 0.1f
internal val BOOST_SPEED_STEP_TRAVEL = 20.dp
// Longer than the platform long-press timeout so brief holds don't trigger speed boost.
internal const val SPEED_BOOST_HOLD_MS = 650L

// Long hold avoids accidental pocket unlocks.
internal const val SCREEN_LOCK_HOLD_MS = 1_500L
internal const val SCREEN_LOCK_PILL_MS = 2_000L
internal const val UNLOCK_BUTTON_VISIBLE_MS = 2_500L
internal const val RESUME_CHIP_VISIBLE_MS = 5_000L
internal const val SLOW_CONNECTION_MS = 10_000L
internal const val LIGHTER_OFFER_LINGER_MS = 6_000L

// Refuse zoom-to-fill when cropping would exceed 25% (e.g. portrait clip in landscape).
internal const val MAX_ACCEPTABLE_CROP = 0.25f

internal fun zoomFillCropFraction(videoAspect: Float, containerAspect: Float): Float {
    require(videoAspect > 0f && containerAspect > 0f) {
        "Aspects must be positive, got video=$videoAspect container=$containerAspect"
    }
    return 1f - (minOf(videoAspect, containerAspect) / maxOf(videoAspect, containerAspect))
}

internal fun isZoomToFillAvailable(videoAspect: Float, containerAspect: Float): Boolean =
    zoomFillCropFraction(videoAspect, containerAspect) <= MAX_ACCEPTABLE_CROP

internal fun formatBoostRate(rate: Float): String {
    val whole = rate.toInt()
    val tenth = ((rate - whole) * 10f).roundToInt()
    return if (tenth == 0) "${whole}x" else "$whole.${tenth}x"
}

/** Fallback opening skip length when AniSkip has no segments. */
const val MANUAL_SKIP_MS = 85_000L
internal const val MANUAL_SKIP_WINDOW_MS = 10 * 60_000L

internal enum class VerticalSwipe { NONE, BRIGHTNESS, VOLUME, FULLSCREEN }

internal const val SWIPE_ACTION_FRACTION = 0.12f

internal const val LEVEL_SWIPE_STEPS = 10f

internal fun tapZone(x: Float, width: Int): Int = when {
    x < width * 0.35f -> -1
    x > width * 0.65f -> 1
    else -> 0
}

internal const val SCRUB_FULL_WIDTH_MS = 180_000L

enum class VideoScale(val resizeMode: Int, val label: String, @StringRes val labelRes: Int, val icon: ImageVector) {
    FIT(AspectRatioFrameLayout.RESIZE_MODE_FIT, "Fit", R.string.scale_fit, Icons.Default.FitScreen),
    ZOOM(AspectRatioFrameLayout.RESIZE_MODE_ZOOM, "Zoom to fill", R.string.player_zoom_fill, Icons.Default.ZoomOutMap),
    STRETCH(AspectRatioFrameLayout.RESIZE_MODE_FILL, "Stretch", R.string.scale_stretch, Icons.Default.AspectRatio);

    fun next(): VideoScale = entries[(ordinal + 1) % entries.size]
}
