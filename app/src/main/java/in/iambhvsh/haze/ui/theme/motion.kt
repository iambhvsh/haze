package `in`.iambhvsh.haze.ui.theme

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize

object AppMotion {
    val Emphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)

    const val TAB_ENTER_MS = 220
    const val TAB_EXIT_MS = 220
    val tabEnterFade: FiniteAnimationSpec<Float> = tween(TAB_ENTER_MS, easing = FastOutSlowInEasing)
    val tabExitFade: FiniteAnimationSpec<Float> = tween(TAB_EXIT_MS, easing = FastOutSlowInEasing)

    const val PAGE_OFFSET_FRACTION = 3
    val pageSlideSpec: FiniteAnimationSpec<IntOffset> = spring(dampingRatio = 0.9f, stiffness = 700f)
    val pageFadeSpec: FiniteAnimationSpec<Float> = spring(dampingRatio = 1f, stiffness = 1600f)

    const val PEEK_MS = 240
    const val HERO_CROSSFADE_MS = 260
    const val TITLE_CROSSFADE_MS = 260
    val titleFadeSpec: FiniteAnimationSpec<Float> = tween(TITLE_CROSSFADE_MS, easing = FastOutSlowInEasing)

    const val PLAYER_SHEET_IN_MS = 320
    const val PLAYER_FADE_IN_MS = 140
    const val PLAYER_FADE_OUT_MS = 80

    val dockPillQuick: FiniteAnimationSpec<Float> = spring(dampingRatio = 0.75f, stiffness = 700f)
    val dockPillSlow: FiniteAnimationSpec<Float> = spring(dampingRatio = 0.75f, stiffness = 260f)
    val dockWidthSpec: FiniteAnimationSpec<Dp> = spring(dampingRatio = 0.9f, stiffness = 700f)
    val dockSizeSpec: FiniteAnimationSpec<IntSize> = spring(dampingRatio = 0.9f, stiffness = 700f)
    val dockFadeSpec: FiniteAnimationSpec<Float> = tween(160, easing = FastOutSlowInEasing)
    val tabTintSpec: FiniteAnimationSpec<Color> = tween(120)
    val cornerMorphSpec: FiniteAnimationSpec<Dp> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    fun pageEnter(forward: Boolean = true): EnterTransition {
        val sign = if (forward) 1 else -1
        return slideInHorizontally(pageSlideSpec) { sign * it / PAGE_OFFSET_FRACTION } + fadeIn(pageFadeSpec)
    }

    fun pageExit(forward: Boolean = true): ExitTransition {
        val sign = if (forward) -1 else 1
        return slideOutHorizontally(pageSlideSpec) { sign * it / PAGE_OFFSET_FRACTION } + fadeOut(pageFadeSpec)
    }

    fun predictiveEnter(): EnterTransition =
        slideInHorizontally(tween(PEEK_MS, easing = LinearEasing)) { -it / PAGE_OFFSET_FRACTION } +
            fadeIn(tween(PEEK_MS, easing = LinearEasing))

    fun predictiveExit(): ExitTransition =
        slideOutHorizontally(tween(PEEK_MS, easing = LinearEasing)) { it / PAGE_OFFSET_FRACTION } +
            fadeOut(tween(PEEK_MS, easing = LinearEasing))

    fun pageTransform(forward: Boolean): ContentTransform =
        pageEnter(forward) togetherWith pageExit(forward)
}
