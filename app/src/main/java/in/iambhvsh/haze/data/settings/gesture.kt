package `in`.iambhvsh.haze.data.settings

import kotlinx.serialization.Serializable

@Serializable
data class VideoGestureCustomization(
    val holdToSpeedUp: Boolean = true,
    val brightnessSwipe: Boolean = true,
    val volumeSwipe: Boolean = true,
    /** Starting rate; sliding the held finger still reaches the other presets. */
    val holdSpeed: Float = 2f,
    val controlsHideSeconds: Int = 4
) {
    val offCount: Int
        get() = listOf(holdToSpeedUp, brightnessSwipe, volumeSwipe).count { !it }

    companion object {
        val HOLD_SPEEDS = listOf(2f, 3f, 4f)
        val CONTROLS_HIDE_SECONDS = listOf(2, 4, 8)
    }
}
