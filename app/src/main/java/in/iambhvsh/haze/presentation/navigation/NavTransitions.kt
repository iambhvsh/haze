package `in`.iambhvsh.haze.presentation.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.IntOffset
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInVertically
import androidx.navigation.NavBackStackEntry

/**
 * Screen-level motion inspired by shelf's directional spring slides:
 * - Switching tabs slides in the direction of the tab order (Home -> Search -> Library -> Settings)
 *   with a soft low-bounce spring on entry and a no-bounce 1/3 parallax slide on exit.
 * - Deep screens slide in from the end and back out on return with 1/3 parallax underneath.
 * - Title pages only fade around the flying shared-element poster.
 * - Player rises like a sheet from the mini player and hands off via VideoFlight on exit.
 * - Predictive back keeps the top card opaque while scaling it down cleanly over the page below.
 */
internal object NavTransitions {
    private val Emphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    private const val TAB_MS = 200
    private const val SLIDE_MS = 240
    private const val DETAILS_FADE_MS = 200
    private const val FADE_IN_MS = 140
    private const val FADE_OUT_MS = 80
    private val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
    private const val SHEET_IN_MS = 320

    const val PEEK_MS = 240

    /**
     * Unified non-tab page motion matching SettingsLayout's exact sub-page spec:
     * md.sys.motion.spring.default.spatial (stiffness 700, damping 0.9) and
     * md.sys.motion.spring.default.effects (stiffness 1600, damping 1), sliding +/- it/3.
     */
    private val pageSlideSpec = spring<IntOffset>(dampingRatio = 0.9f, stiffness = 700f)
    private val pageFadeSpec = spring<Float>(dampingRatio = 1f, stiffness = 1600f)
    private val tabEnterSpec = tween<Float>(durationMillis = 160, easing = EmphasizedDecelerate)
    private val tabExitSpec = tween<Float>(durationMillis = 120, easing = LinearEasing)

    private val tabOrder = listOf(
        Screen.Home.route,
        Screen.Search.route,
        Screen.Library.route,
        Screen.Settings.route
    )

    private fun tabIndex(route: String?): Int = tabOrder.indexOf(route)

    private fun AnimatedContentTransitionScope<NavBackStackEntry>.betweenTabs(): Boolean =
        tabIndex(initialState.destination.route) != -1 && tabIndex(targetState.destination.route) != -1

    private fun AnimatedContentTransitionScope<NavBackStackEntry>.openingPlayer(): Boolean =
        targetState.destination.route == Screen.Player.route && initialState.destination.route != Screen.Player.route

    private fun AnimatedContentTransitionScope<NavBackStackEntry>.closingPlayer(): Boolean =
        initialState.destination.route == Screen.Player.route && targetState.destination.route != Screen.Player.route

    fun AnimatedContentTransitionScope<NavBackStackEntry>.enter(
        animated: Boolean,
        playerFromMini: Boolean = false
    ): EnterTransition {
        if (!animated) return EnterTransition.None
        if (playerFromMini && openingPlayer()) {
            return slideInVertically(tween(SHEET_IN_MS, easing = EmphasizedDecelerate)) { it }
        }
        if (targetState.destination.route == Screen.Player.route) {
            return fadeIn(tween(FADE_IN_MS, easing = EmphasizedDecelerate)) +
                scaleIn(tween(FADE_IN_MS, easing = Emphasized), initialScale = 0.98f)
        }
        // Peer tabs crossfade cleanly so rapid switching never leaves one tab stuck sideways over another.
        if (betweenTabs()) return fadeIn(tabEnterSpec)
        return slideInHorizontally(pageSlideSpec) { it / 3 } + fadeIn(pageFadeSpec)
    }

    fun AnimatedContentTransitionScope<NavBackStackEntry>.exit(
        animated: Boolean,
        playerFromMini: Boolean = false
    ): ExitTransition {
        if (!animated) return ExitTransition.None
        // Stays still under the rising player instead of fading to the window background.
        if (playerFromMini && openingPlayer()) return ExitTransition.KeepUntilTransitionsFinished
        if (targetState.destination.route == Screen.Player.route) {
            return fadeOut(tween(FADE_OUT_MS))
        }
        if (betweenTabs()) return fadeOut(tabExitSpec)
        return slideOutHorizontally(pageSlideSpec) { -it / 3 } + fadeOut(pageFadeSpec)
    }

    fun AnimatedContentTransitionScope<NavBackStackEntry>.popEnter(animated: Boolean): EnterTransition {
        if (!animated) return EnterTransition.None
        // Already in place under the player as it clears.
        if (closingPlayer()) return EnterTransition.None
        if (betweenTabs()) return fadeIn(tabEnterSpec)
        return slideInHorizontally(pageSlideSpec) { -it / 3 } + fadeIn(pageFadeSpec)
    }

    fun AnimatedContentTransitionScope<NavBackStackEntry>.popExit(animated: Boolean): ExitTransition {
        if (!animated) return ExitTransition.None
        if (closingPlayer()) return ExitTransition.KeepUntilTransitionsFinished
        if (betweenTabs()) return fadeOut(tabExitSpec)
        return slideOutHorizontally(pageSlideSpec) { it / 3 } + fadeOut(pageFadeSpec)
    }

    /** Unified predictive back across every non-tab page matching SettingsLayout (+/- it/3 + fade). */
    fun AnimatedContentTransitionScope<NavBackStackEntry>.predictivePopEnter(): EnterTransition {
        if (closingPlayer()) return EnterTransition.None
        if (betweenTabs()) return fadeIn(tween(PEEK_MS, easing = LinearEasing))
        return slideInHorizontally(tween(PEEK_MS, easing = LinearEasing)) { -it / 3 } +
            fadeIn(tween(PEEK_MS, easing = LinearEasing))
    }

    /** Unified predictive back exit matching popExit on every non-tab page. */
    fun AnimatedContentTransitionScope<NavBackStackEntry>.predictivePopExit(animated: Boolean): ExitTransition {
        if (!animated) return ExitTransition.None
        if (closingPlayer()) return ExitTransition.KeepUntilTransitionsFinished
        if (betweenTabs()) return fadeOut(tween(PEEK_MS, easing = LinearEasing))
        return slideOutHorizontally(tween(PEEK_MS, easing = LinearEasing)) { it / 3 } +
            fadeOut(tween(PEEK_MS, easing = LinearEasing))
    }

    /** Pages that lift off as a card, which the poster and the video do for the other two. */
    fun peeks(route: String?): Boolean = route != Screen.Details.route && route != Screen.Player.route
}
