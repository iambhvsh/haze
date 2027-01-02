package `in`.iambhvsh.haze.presentation.profiles

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal fun Pen.wornBehind(extra: Int, head: FaceHead, colors: FaceColor) {
    when (extra) {
        CAT_EARS -> for ((i, d) in floatArrayOf(-1f, 1f).withIndex()) {
            val x = 0.5f + d * 0.25f
            val y = head.catEars[i]
            fill(colors.fill, points(x - d * 0.13f, y + 0.07f, x + d * 0.01f, y - 0.17f, x + d * 0.045f, y - 0.19f, x + d * 0.07f, y - 0.17f, x + d * 0.15f, y + 0.16f))
            fill(colors.accent, points(x - d * 0.055f, y + 0.04f, x + d * 0.045f, y - 0.115f, x + d * 0.095f, y + 0.09f))
        }
        BEAR_EARS -> for ((i, d) in floatArrayOf(-1f, 1f).withIndex()) {
            circle(0.5f + d * 0.29f, head.bearEars[i] + 0.02f, 0.12f, colors.fill)
            circle(0.5f + d * 0.29f, head.bearEars[i] + 0.02f, 0.065f, colors.accent)
        }
        ANTENNAS -> for (d in floatArrayOf(-1f, 1f)) {
            line(colors.accent, 0.034f, points(0.5f + d * 0.03f, head.middle + 0.06f, 0.5f + d * 0.19f, head.middle - 0.15f))
            circle(0.5f + d * 0.19f, head.middle - 0.15f, 0.045f, colors.accent)
        }
        HEADPHONES -> arc(0.06f, head.middle - 0.075f, 0.88f, 0.9f, 195f, 150f, colors.accent, 0.055f)
    }
}

internal fun Pen.wornOnTop(extra: Int, head: FaceHead, colors: FaceColor) {
    val top = head.middle
    zoom(1.22f, y = top + 0.05f)
    when (extra) {
        POPCORN -> {
            val base = top + 0.07f
            for ((x, y) in listOf(0.40f to 0.185f, 0.5f to 0.215f, 0.60f to 0.185f, 0.45f to 0.16f, 0.55f to 0.16f)) circle(x, base - y, 0.057f, Butter)
            for ((x, y) in listOf(0.42f to 0.2f, 0.52f to 0.235f, 0.6f to 0.2f)) circle(x, base - y, 0.02f, Gold)
            repeat(5) { stripe ->
                fun x(edge: Int, width: Float) = 0.5f + (edge / 5f - 0.5f) * width
                fill(
                    if (stripe % 2 == 0) Red else Color.White,
                    points(x(stripe, 0.28f), base - 0.15f, x(stripe + 1, 0.28f), base - 0.15f, x(stripe + 1, 0.21f), base + 0.02f, x(stripe, 0.21f), base + 0.02f)
                )
            }
        }
        CROWN -> {
            val base = top + 0.06f
            fill(Gold, points(0.36f, base, 0.335f, base - 0.17f, 0.425f, base - 0.095f, 0.5f, base - 0.21f, 0.575f, base - 0.095f, 0.665f, base - 0.17f, 0.64f, base))
            circle(0.335f, base - 0.17f, 0.024f, Gold)
            circle(0.5f, base - 0.21f, 0.024f, Gold)
            circle(0.665f, base - 0.17f, 0.024f, Gold)
            circle(0.43f, base - 0.04f, 0.018f, Red)
            circle(0.5f, base - 0.04f, 0.018f, Blue)
            circle(0.57f, base - 0.04f, 0.018f, Red)
        }
        BOW -> {
            val x = 0.66f
            val y = head.bow + 0.03f
            for (d in floatArrayOf(-1f, 1f)) fill(
                colors.accent,
                points(x + d * 0.01f, y - 0.025f, x + d * 0.10f, y - 0.09f, x + d * 0.145f, y - 0.07f, x + d * 0.145f, y + 0.07f, x + d * 0.10f, y + 0.09f, x + d * 0.01f, y + 0.025f)
            )
            circle(x, y, 0.036f, colors.ink)
        }
        SPROUT -> {
            line(Color(0xFF3F7D2C), 0.03f, points(0.5f, top + 0.03f, 0.5f, top - 0.09f))
            for (d in floatArrayOf(-1f, 1f)) fill(
                Color(0xFF6DBB45),
                List(34) {
                    val upper = it < 17
                    val t = if (upper) it / 16f else (33 - it) / 16f
                    val bend = sin(PI.toFloat() * t) * if (upper) -0.075f else 0.045f
                    Offset(0.5f + d * 0.17f * t, top - 0.09f - 0.05f * t + bend)
                }
            )
        }
        BERET -> {
            val base = top + 0.05f
            line(colors.accent, 0.03f, points(0.52f, base - 0.13f, 0.545f, base - 0.19f))
            fill(colors.accent, List(60) {
                val a = it / 30f * PI.toFloat()
                Offset(0.5f + 0.27f * cos(a) + 0.03f * sin(a), base - 0.05f + 0.095f * sin(a) - 0.02f * cos(a))
            })
        }
        HEADPHONES -> {
            zoom(1f)
            box(0f, 0.36f, 0.12f, 0.25f, 0.055f, colors.accent)
            box(0.88f, 0.36f, 0.12f, 0.25f, 0.055f, colors.accent)
        }
    }
}
