package `in`.iambhvsh.haze.data.settings

import androidx.annotation.StringRes
import `in`.iambhvsh.haze.R
import kotlinx.serialization.Serializable

@Serializable
data class CaptionStyleSettings(
    val textSizeSp: Float = DEFAULT_TEXT_SIZE_SP,
    val backgroundOpacity: Float = DEFAULT_BACKGROUND_OPACITY,
    val textColor: CaptionTextColor = CaptionTextColor.WHITE,
    val placement: CaptionPlacement = CaptionPlacement.BOTTOM,
    /** Fraction of player height; positive moves captions away from their edge. */
    val verticalOffset: Float = DEFAULT_VERTICAL_OFFSET,
    val edge: CaptionEdge = CaptionEdge.SHADOW,
    val font: CaptionFont = CaptionFont.DEFAULT,
    val bold: Boolean = true
) {
    companion object {
        const val DEFAULT_TEXT_SIZE_SP = 16f
        const val DEFAULT_BACKGROUND_OPACITY = 0.6f

        const val MIN_TEXT_SIZE_SP = 12f
        const val MAX_TEXT_SIZE_SP = 32f

        const val DEFAULT_VERTICAL_OFFSET = 0f
        const val MIN_VERTICAL_OFFSET = -0.1f
        const val MAX_VERTICAL_OFFSET = 0.4f

        const val VERTICAL_OFFSET_STEPS = 9
    }
}

@Serializable
enum class CaptionTextColor(val argb: Int, @StringRes val labelRes: Int) {
    WHITE(0xFFFFFFFF.toInt(), R.string.caption_color_white),
    YELLOW(0xFFFFEB3B.toInt(), R.string.caption_color_yellow),
    CYAN(0xFF4DD0E1.toInt(), R.string.caption_color_cyan),
    GREEN(0xFF69F0AE.toInt(), R.string.caption_color_green)
}

@Serializable
enum class CaptionPlacement(@StringRes val labelRes: Int) {
    BOTTOM(R.string.caption_placement_bottom),
    TOP(R.string.caption_placement_top)
}

@Serializable
enum class CaptionEdge(@StringRes val labelRes: Int) {
    SHADOW(R.string.caption_edge_shadow),
    OUTLINE(R.string.caption_edge_outline),
    NONE(R.string.caption_edge_none)
}

@Serializable
enum class CaptionFont(@StringRes val labelRes: Int) {
    DEFAULT(R.string.caption_font_default),
    SERIF(R.string.caption_font_serif),
    MONOSPACE(R.string.caption_font_monospace)
}
