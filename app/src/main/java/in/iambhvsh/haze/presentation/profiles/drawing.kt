@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.profiles

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.luminance
import androidx.graphics.shapes.RoundedPolygon
import `in`.iambhvsh.haze.domain.model.StreamFace
import kotlin.math.PI
import kotlin.math.sin

/** Theme-independent face palette; [accent] tints cheeks, clothes, and profile pages. */
internal class FaceColor(val fill: Color, val ink: Color, val accent: Color)

/** Saved by place: add to the end only. */
internal val FaceColors = listOf(
    FaceColor(Color(0xFFFFC59E), Color(0xFF5A2E1F), Color(0xFFFF7A4D)), // apricot
    FaceColor(Color(0xFFFF8F7F), Color(0xFF4A1512), Color(0xFFD93A3A)), // tomato
    FaceColor(Color(0xFFFFE07A), Color(0xFF5C4300), Color(0xFFF2932E)), // butter
    FaceColor(Color(0xFF9FD0FF), Color(0xFF12345C), Color(0xFF3F86E0)), // sky
    FaceColor(Color(0xFFC9B2FF), Color(0xFF33216B), Color(0xFF8A5CF0)), // grape
    FaceColor(Color(0xFFFFADD0), Color(0xFF5E1A3C), Color(0xFFF0508F)), // bubblegum
    FaceColor(Color(0xFFBFE08A), Color(0xFF2F4512), Color(0xFF6FA52E)), // apple
    FaceColor(Color(0xFF8FE3DC), Color(0xFF0C4446), Color(0xFF1FA39D)), // lagoon
    FaceColor(Color(0xFFEDB0F5), Color(0xFF51195C), Color(0xFFBF4CD4)), // orchid
    FaceColor(Color(0xFFFBEBD3), Color(0xFF4A3B2A), Color(0xFFE0A15C)), // cream
    FaceColor(Color(0xFF2B2F55), Color(0xFFEEF0FF), Color(0xFF7C83F5)), // midnight
    FaceColor(Color(0xFF3A343F), Color(0xFFF5EFFA), Color(0xFFE8697A)) // cinema dark
)

internal val StreamFace.colors: FaceColor get() = FaceColors[Math.floorMod(color, FaceColors.size)]

/** Saved by place: add to the end only. */
private val FaceShapes: List<() -> RoundedPolygon> = listOf(
    { MaterialShapes.Circle },
    { MaterialShapes.Cookie9Sided },
    { MaterialShapes.Sunny },
    { MaterialShapes.Clover4Leaf },
    { MaterialShapes.Pill },
    { MaterialShapes.Flower },
    { MaterialShapes.Gem },
    { MaterialShapes.Cookie6Sided },
    { MaterialShapes.SoftBurst },
    { MaterialShapes.Puffy },
    { MaterialShapes.Ghostish },
    { MaterialShapes.Heart },
    { MaterialShapes.Arch },
    { MaterialShapes.Cookie4Sided },
    { MaterialShapes.Bun }
)

private const val HEART = 11

internal val StreamFace.polygon: RoundedPolygon get() = FaceShapes[Math.floorMod(shape, FaceShapes.size)]()

/** Body fraction and origin; remaining margin holds ears and hats. */
internal const val BODY = 0.80f
internal const val BODY_LEFT = 0.10f
internal const val BODY_TOP = 0.20f

/** Samples a shape's top edge so ears and hats sit flush on any polygon. */
internal class FaceHead(polygon: RoundedPolygon) {
    private val points = polygon.cubics.flatMap { c ->
        List(12) { step ->
            val t = step / 12f
            val u = 1 - t
            Offset(
                u * u * u * c.anchor0X + 3 * u * u * t * c.control0X + 3 * u * t * t * c.control1X + t * t * t * c.anchor1X,
                u * u * u * c.anchor0Y + 3 * u * u * t * c.control0Y + 3 * u * t * t * c.control1Y + t * t * t * c.anchor1Y
            )
        }
    }

    private fun topAt(x: Float): Float = points.indices.mapNotNull { i ->
        val a = points[i]
        val b = points[(i + 1) % points.size]
        if (a.x == b.x || (a.x - x) * (b.x - x) > 0) null else a.y + (b.y - a.y) * (x - a.x) / (b.x - a.x)
    }.minOrNull() ?: 0f

    val middle = topAt(0.5f)
    val catEars = floatArrayOf(topAt(0.25f), topAt(0.75f))
    val bearEars = floatArrayOf(topAt(0.21f), topAt(0.79f))
    val bow = topAt(0.70f)
}

/** Draws [face] into the scope; [edge] outlines bodies that would blend into the page. */
internal fun DrawScope.drawStreamFace(face: StreamFace, body: Outline, head: FaceHead, life: FaceLife?, mood: FaceMood, edge: Color?) {
    val pen = Pen(this)
    val colors = face.colors
    val extra = Math.floorMod(face.extra, StreamFace.EXTRAS)
    // A heart is widest higher up.
    val lift = if (Math.floorMod(face.shape, StreamFace.SHAPES) == HEART) -0.03f else 0f
    val gazeX = life?.gazeX?.value ?: 0f
    val gazeY = life?.gazeY?.value ?: 0f

    pen.wornBehind(extra, head, colors)
    translate(size.width * BODY_LEFT, size.height * BODY_TOP) {
        drawOutline(body, colors.fill)
        if (edge != null) drawOutline(body, edge, style = Stroke(size.minDimension * 0.012f))
    }

    pen.zoom(1.16f, y = 0.53f + lift)
    if (face.blush) for (x in floatArrayOf(0.24f, 0.76f)) {
        pen.oval(x - 0.065f, MOUTH_LINE + lift - 0.075f, 0.13f, 0.095f, colors.accent.copy(alpha = 0.45f))
    }
    val eyeLine = EYE_LINE + lift
    if (extra == MASK) pen.mask(eyeLine, colors.accent)
    if (extra == CINEMA_GLASSES) pen.cinemaGlasses(eyeLine)
    else {
        val ink = if (extra == MASK) MaskPupil else colors.ink
        val shine = if (extra == MASK || ink.luminance() < 0.5f) Color.White else colors.fill
        // The mouth goes part of the way with the eyes, which reads as the head turning.
        translate(pen.length(0.04f) * gazeX, pen.length(0.03f) * gazeY) {
            when (mood) {
                FaceMood.Startled -> for (x in floatArrayOf(LEFT_EYE, RIGHT_EYE)) {
                    pen.circle(x, eyeLine - 0.01f, 0.078f, ink)
                    pen.circle(x + 0.026f, eyeLine - 0.04f, 0.028f, shine)
                }
                FaceMood.Dizzy -> pen.dizzyEyes(eyeLine, ink, (life?.spell?.value ?: 0f) * 1080f)
                FaceMood.EyesShut -> pen.eyes(4, eyeLine, ink, shine, 1f)
                FaceMood.Own -> pen.eyes(face.eyes, eyeLine, ink, shine, life?.lids?.value ?: 1f)
            }
        }
    }
    translate(pen.length(0.018f) * gazeX, pen.length(0.013f) * gazeY) {
        val mouthLine = MOUTH_LINE + lift
        when (mood) {
            FaceMood.Startled -> pen.mouth(4, mouthLine, colors)
            FaceMood.Dizzy -> pen.line(colors.ink, 0.032f, List(25) { Offset(0.41f + 0.0075f * it, mouthLine + 0.02f + 0.018f * sin(it / 24f * 6f * PI.toFloat())) })
            else -> pen.mouth(face.mouth, mouthLine, colors)
        }
    }
    if (extra == GLASSES) {
        for (x in floatArrayOf(LEFT_EYE, RIGHT_EYE)) pen.ring(x, eyeLine, 0.105f, 0.026f, colors.ink)
        pen.arc(0.465f, eyeLine - 0.03f, 0.07f, 0.05f, 180f, 180f, colors.ink, 0.026f)
    }
    pen.wornOnTop(extra, head, colors)
}
