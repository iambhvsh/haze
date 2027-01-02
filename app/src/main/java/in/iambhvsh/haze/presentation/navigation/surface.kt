package `in`.iambhvsh.haze.presentation.navigation

import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.navigation.NamedNavArgument
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.presentation.components.LocalScreenTransition
import `in`.iambhvsh.haze.ui.theme.AppMotion
import `in`.iambhvsh.haze.ui.theme.ExpressiveShapes

internal val LocalNavController = staticCompositionLocalOf<NavController?> { null }

/** A page of the app. Wraps content in an opaque surface and swallows touches while exiting. */
internal fun NavGraphBuilder.screen(
    route: String,
    arguments: List<NamedNavArgument> = emptyList(),
    content: @Composable AnimatedContentScope.(NavBackStackEntry) -> Unit
) = composable(route = route, arguments = arguments) { entry ->
    val navController = LocalNavController.current
    CompositionLocalProvider(LocalScreenTransition provides this) {
        if (route == Screen.Player.route) {
            content(entry)
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface)
                    .pointerInput(entry, navController) {
                        if (navController == null) return@pointerInput
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                if (navController.currentBackStackEntry?.id != entry.id) {
                                    event.changes.forEach { it.consume() }
                                }
                            }
                        }
                    }
            ) {
                content(entry)
            }
        }
    }
}

/** Rounds a page off while a back gesture shrinks it, and at no other time. */
@Composable
internal fun AnimatedContentScope.roundedWhileHeld(entry: NavBackStackEntry): Modifier {
    val navController = LocalNavController.current
    val held = remember(transition.targetState) {
        transition.targetState == EnterExitState.PostExit && navController?.currentBackStackEntry?.id == entry.id
    }
    val away = transition.animateFloat(
        transitionSpec = { tween(AppMotion.PEEK_MS, easing = LinearEasing) },
        label = "Page corners"
    ) { state -> if (held && state == EnterExitState.PostExit) 1f else 0f }
    return Modifier.graphicsLayer {
        shape = RoundedCornerShape((40 * away.value).dp)
        clip = away.value > 0f
    }
}

@Composable
internal fun OfflineBanner(showDownloadsAction: Boolean, onOpenDownloads: () -> Unit) {
    Surface(
        shape = ExpressiveShapes.extraLarge,
        color = MaterialTheme.colorScheme.inverseSurface,
        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
        shadowElevation = 6.dp,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Default.CloudOff, contentDescription = null, modifier = Modifier.size(20.dp))
            Text(stringResource(R.string.offline_banner), style = MaterialTheme.typography.labelLarge)
            if (showDownloadsAction) {
                TextButton(onClick = onOpenDownloads) {
                    Text(stringResource(R.string.nav_downloads), color = MaterialTheme.colorScheme.inversePrimary)
                }
            } else {
                Spacer(Modifier.size(width = 10.dp, height = 40.dp))
            }
        }
    }
}
