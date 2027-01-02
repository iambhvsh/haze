package `in`.iambhvsh.haze.presentation.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.navigation.NavBackStackEntry
import `in`.iambhvsh.haze.ui.theme.AppMotion

/**
 * Navigation transition router powered entirely by [AppMotion].
 * Edit durations, springs, or slide offsets in `ui/theme/motion.kt`.
 */
internal object NavTransitions {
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
            return slideInVertically(tween(AppMotion.PLAYER_SHEET_IN_MS, easing = AppMotion.EmphasizedDecelerate)) { it }
        }
        if (targetState.destination.route == Screen.Player.route) {
            return fadeIn(tween(AppMotion.PLAYER_FADE_IN_MS, easing = AppMotion.EmphasizedDecelerate)) +
                scaleIn(tween(AppMotion.PLAYER_FADE_IN_MS, easing = AppMotion.Emphasized), initialScale = 0.98f)
        }
        return if (betweenTabs()) fadeIn(AppMotion.tabEnterFade) else AppMotion.pageEnter(forward = true)
    }

    fun AnimatedContentTransitionScope<NavBackStackEntry>.exit(
        animated: Boolean,
        playerFromMini: Boolean = false
    ): ExitTransition {
        if (!animated) return ExitTransition.None
        if (playerFromMini && openingPlayer()) return ExitTransition.KeepUntilTransitionsFinished
        if (targetState.destination.route == Screen.Player.route) {
            return fadeOut(tween(AppMotion.PLAYER_FADE_OUT_MS))
        }
        return if (betweenTabs()) fadeOut(AppMotion.tabExitFade) else AppMotion.pageExit(forward = true)
    }

    fun AnimatedContentTransitionScope<NavBackStackEntry>.popEnter(animated: Boolean): EnterTransition {
        if (!animated || closingPlayer()) return EnterTransition.None
        return if (betweenTabs()) fadeIn(AppMotion.tabEnterFade) else AppMotion.pageEnter(forward = false)
    }

    fun AnimatedContentTransitionScope<NavBackStackEntry>.popExit(animated: Boolean): ExitTransition {
        if (!animated) return ExitTransition.None
        if (closingPlayer()) return ExitTransition.KeepUntilTransitionsFinished
        return if (betweenTabs()) fadeOut(AppMotion.tabExitFade) else AppMotion.pageExit(forward = false)
    }

    fun AnimatedContentTransitionScope<NavBackStackEntry>.predictivePopEnter(): EnterTransition {
        if (closingPlayer()) return EnterTransition.None
        return if (betweenTabs()) fadeIn(tween(AppMotion.PEEK_MS, easing = LinearEasing)) else AppMotion.predictiveEnter()
    }

    fun AnimatedContentTransitionScope<NavBackStackEntry>.predictivePopExit(animated: Boolean): ExitTransition {
        if (!animated) return ExitTransition.None
        if (closingPlayer()) return ExitTransition.KeepUntilTransitionsFinished
        return if (betweenTabs()) fadeOut(tween(AppMotion.PEEK_MS, easing = LinearEasing)) else AppMotion.predictiveExit()
    }
}
