package `in`.iambhvsh.haze.presentation.home

import android.graphics.Typeface
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.res.ResourcesCompat
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import `in`.iambhvsh.haze.presentation.components.Lettering
import `in`.iambhvsh.haze.presentation.components.lit
import `in`.iambhvsh.haze.presentation.components.rememberArtworkSeed

internal class Numeral(val outline: Path, val width: Dp, val height: Dp)

/** Subsetted Shrikhand digits (license in assets/licenses), normalized to [height]. */
@Composable
internal fun rememberNumeral(number: Int, height: Dp): Numeral {
    val context = LocalContext.current
    val density = LocalDensity.current
    return remember(number, height, density) {
        val lettering = Lettering(runCatching { ResourcesCompat.getFont(context, R.font.numerals) }.getOrNull() ?: Typeface.DEFAULT_BOLD)
        with(density) {
            val scale = height.toPx() / lettering.outline("0").getBounds().height
            val path = lettering.outline("$number").apply { transform(Matrix().apply { scale(scale, scale) }) }
            val bounds = path.getBounds()
            path.translate(-bounds.topLeft)
            Numeral(path, bounds.width.toDp(), bounds.height.toDp())
        }
    }
}

/** BlendMode.Clear needs a parent layer; while [travelling] above the page, paint the edge in background color instead. */
@Composable
internal fun RankNumeral(numeral: Numeral, artwork: String?, travelling: () -> Boolean, modifier: Modifier = Modifier) {
    val seed = rememberArtworkSeed(artwork) ?: MaterialTheme.colorScheme.primary
    val page = MaterialTheme.colorScheme.background
    val dark = page.luminance() < 0.5f
    val top by animateColorAsState(seed.lit(if (dark) 0.84f else 0.46f), ExpressiveMotion.effectsSpec(), label = "Numeral top")
    val foot by animateColorAsState(seed.lit(if (dark) 0.52f else 0.28f), ExpressiveMotion.effectsSpec(), label = "Numeral foot")
    Canvas(modifier.size(numeral.width, numeral.height)) {
        val flying = travelling()
        drawPath(
            path = numeral.outline,
            color = if (flying) page else Color.Black,
            style = Stroke(width = 11.dp.toPx(), join = StrokeJoin.Round),
            blendMode = if (flying) BlendMode.SrcOver else BlendMode.Clear
        )
        drawPath(numeral.outline, Brush.verticalGradient(listOf(top, foot)))
    }
}
