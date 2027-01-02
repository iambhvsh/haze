@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.profiles

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.luminance
import `in`.iambhvsh.haze.domain.model.StreamFace
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

internal const val LEFT_EYE = 0.36f
internal const val RIGHT_EYE = 0.64f
internal const val EYE_LINE = 0.46f
internal const val MOUTH_LINE = 0.61f

internal const val CAT_EARS = 1
internal const val BEAR_EARS = 2
internal const val CINEMA_GLASSES = 3
internal const val POPCORN = 4
internal const val ANTENNAS = 5
internal const val MASK = 6
internal const val CROWN = 7
internal const val BOW = 8
internal const val SPROUT = 9
internal const val HEADPHONES = 10
internal const val GLASSES = 11
internal const val BERET = 12

internal val Red = Color(0xFFE5383B)
internal val Blue = Color(0xFF1FA9E0)
internal val Gold = Color(0xFFF7BE2C)
internal val Butter = Color(0xFFFFF3CF)
internal val MaskPupil = Color(0xFF26222C)

/** Draws in body units: 0 to 1 is the body, and less than 0 is above it. */
internal class Pen(val scope: DrawScope) {
    val unit = scope.size.minDimension * BODY
    private val left = scope.size.width * BODY_LEFT
    private val top = scope.size.height * BODY_TOP
    private var zoom = 1f
    private var pivotX = 0.5f
    private var pivotY = 0.5f

    /** Draws bigger from here on, around a point. */
    fun zoom(by: Float, x: Float = 0.5f, y: Float = 0.5f) {
        zoom = by
        pivotX = x
        pivotY = y
    }

    fun at(x: Float, y: Float) = Offset(left + (pivotX + (x - pivotX) * zoom) * unit, top + (pivotY + (y - pivotY) * zoom) * unit)
    fun length(value: Float) = value * zoom * unit
    private fun size(w: Float, h: Float) = Size(length(w), length(h))
    private fun stroke(width: Float) = Stroke(length(width), cap = StrokeCap.Round, join = StrokeJoin.Round)

    fun circle(x: Float, y: Float, radius: Float, color: Color) = scope.drawCircle(color, length(radius), at(x, y))
    fun ring(x: Float, y: Float, radius: Float, width: Float, color: Color) = scope.drawCircle(color, length(radius), at(x, y), style = stroke(width))
    fun oval(x: Float, y: Float, w: Float, h: Float, color: Color) = scope.drawOval(color, at(x, y), size(w, h))
    fun arc(x: Float, y: Float, w: Float, h: Float, start: Float, sweep: Float, color: Color, width: Float = 0.035f) =
        scope.drawArc(color, start, sweep, false, at(x, y), size(w, h), style = stroke(width))

    /** The lower half of an oval, filled. */
    fun bowl(x: Float, y: Float, w: Float, h: Float, color: Color) = scope.drawArc(color, 0f, 180f, true, at(x, y), size(w, h))
    fun box(x: Float, y: Float, w: Float, h: Float, corner: Float, color: Color) =
        scope.drawRoundRect(color, at(x, y), size(w, h), CornerRadius(length(corner)))

    private fun path(points: List<Offset>) = Path().apply {
        points.forEachIndexed { i, p -> at(p.x, p.y).let { if (i == 0) moveTo(it.x, it.y) else lineTo(it.x, it.y) } }
    }

    fun fill(color: Color, points: List<Offset>) = scope.drawPath(path(points).apply { close() }, color)
    fun line(color: Color, width: Float, points: List<Offset>) = scope.drawPath(path(points), color, style = stroke(width))
}

internal fun points(vararg xy: Float) = List(xy.size / 2) { Offset(xy[it * 2], xy[it * 2 + 1]) }

/** [lids] is how open they are. Eyes drawn as a line are shut already and don't blink. */
internal fun Pen.eyes(kind: Int, y: Float, ink: Color, shine: Color, lids: Float) {
    val both = floatArrayOf(LEFT_EYE, RIGHT_EYE)
    fun lidded(draw: () -> Unit) = scope.scale(1f, lids.coerceIn(0.14f, 1f), at(0.5f, y)) { draw() }
    fun smile(x: Float) = arc(x - 0.06f, y - 0.035f, 0.12f, 0.095f, 200f, 140f, ink)
    when (Math.floorMod(kind, StreamFace.EYES)) {
        0 -> lidded { both.forEach { circle(it, y, 0.048f, ink) } }
        1 -> both.forEach(::smile)
        2 -> {
            lidded { circle(LEFT_EYE, y, 0.048f, ink) }
            smile(RIGHT_EYE)
        }
        3 -> lidded {
            both.forEach { x ->
                circle(x, y, 0.074f, ink)
                circle(x + 0.024f, y - 0.027f, 0.026f, shine)
                circle(x - 0.026f, y + 0.03f, 0.013f, shine)
            }
        }
        4 -> both.forEach { x -> arc(x - 0.055f, y - 0.05f, 0.11f, 0.09f, 20f, 140f, ink) }
        5 -> lidded { both.forEach { x -> oval(x - 0.036f, y - 0.065f, 0.072f, 0.13f, ink) } }
        else -> {
            line(ink, 0.035f, points(LEFT_EYE - 0.04f, y - 0.04f, LEFT_EYE + 0.035f, y, LEFT_EYE - 0.04f, y + 0.04f))
            line(ink, 0.035f, points(RIGHT_EYE + 0.04f, y - 0.04f, RIGHT_EYE - 0.035f, y, RIGHT_EYE + 0.04f, y + 0.04f))
        }
    }
}

internal fun Pen.dizzyEyes(y: Float, ink: Color, turn: Float) {
    for ((x, way) in listOf(LEFT_EYE to 1f, RIGHT_EYE to -1f)) line(ink, 0.024f, List(31) {
        val angle = (it / 30f * 2.25f * 2f * PI.toFloat() + turn / 180f * PI.toFloat()) * way
        Offset(x + cos(angle) * 0.085f * it / 30f, y + sin(angle) * 0.085f * it / 30f)
    })
}

internal fun Pen.mouth(kind: Int, y: Float, colors: FaceColor) {
    val ink = colors.ink
    when (Math.floorMod(kind, StreamFace.MOUTHS)) {
        0 -> arc(0.42f, y - 0.06f, 0.16f, 0.11f, 20f, 140f, ink)
        1 -> {
            bowl(0.405f, y - 0.08f, 0.19f, 0.17f, ink)
            bowl(0.45f, y - 0.01f, 0.10f, 0.075f, colors.accent)
        }
        2 -> {
            arc(0.42f, y - 0.035f, 0.08f, 0.07f, 0f, 180f, ink)
            arc(0.50f, y - 0.035f, 0.08f, 0.07f, 0f, 180f, ink)
        }
        3 -> line(ink, 0.035f, points(0.45f, y + 0.01f, 0.55f, y + 0.01f))
        4 -> oval(0.465f, y - 0.025f, 0.07f, 0.08f, ink)
        5 -> {
            bowl(0.475f, y - 0.005f, 0.085f, 0.12f, colors.accent)
            arc(0.41f, y - 0.07f, 0.18f, 0.12f, 20f, 140f, ink)
        }
        else -> {
            arc(0.42f, y - 0.06f, 0.16f, 0.11f, 20f, 140f, ink)
            fill(if (ink.luminance() < 0.5f) Color.White else colors.accent, points(0.455f, y + 0.035f, 0.495f, y + 0.048f, 0.472f, y + 0.085f))
        }
    }
}

internal fun Pen.mask(y: Float, color: Color) {
    val top = List(41) { Offset(0.17f + 0.66f * it / 40f, y - 0.085f - 0.02f * cos(it / 40f * 4f * PI.toFloat())) }
    val bottom = List(41) {
        val t = 1f - it / 40f
        Offset(0.17f + 0.66f * t, y + 0.10f - 0.055f * exp(-((t - 0.5f) / 0.1f).pow(2)) - 0.05f * abs(2 * t - 1).pow(3))
    }
    fill(color, top + bottom)
    for (x in floatArrayOf(LEFT_EYE, RIGHT_EYE)) oval(x - 0.085f, y - 0.075f, 0.17f, 0.15f, Color.White)
}

internal fun Pen.cinemaGlasses(y: Float) {
    box(0.17f, y - 0.115f, 0.66f, 0.05f, 0.025f, Color.White)
    for ((x, lens) in listOf(LEFT_EYE to Red, RIGHT_EYE to Blue)) {
        box(x - 0.135f, y - 0.115f, 0.27f, 0.21f, 0.05f, Color.White)
        box(x - 0.105f, y - 0.085f, 0.21f, 0.15f, 0.03f, lens)
        line(Color.White.copy(alpha = 0.6f), 0.022f, points(x - 0.055f, y + 0.02f, x, y - 0.045f))
    }
}
