package `in`.iambhvsh.haze.presentation.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.material3.WideNavigationRail
import androidx.compose.material3.WideNavigationRailDefaults
import androidx.compose.material3.WideNavigationRailItem
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import `in`.iambhvsh.haze.presentation.components.PageTint

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun AppRail(
    visible: Boolean,
    showSettings: Boolean,
    selectedTab: DockTab,
    pageTint: PageTint,
    onTab: (DockTab) -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInHorizontally { -it } + fadeIn(),
        exit = slideOutHorizontally { -it } + fadeOut()
    ) {
        Box(Modifier.background(MaterialTheme.colorScheme.background)) {
            Crossfade(
                pageTint.paint,
                animationSpec = ExpressiveMotion.finiteEffectsSpec(),
                label = "Rail colour",
                modifier = Modifier.matchParentSize()
            ) { paint ->
                Box(Modifier.fillMaxSize().drawBehind { paint?.invoke(this) })
            }
            WideNavigationRail(
                modifier = Modifier.fillMaxHeight(),
                windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start),
                colors = WideNavigationRailDefaults.colors(containerColor = Color.Transparent),
                arrangement = Arrangement.Center
            ) {
                DockTab.entries.filter { showSettings || it != DockTab.SETTINGS }.forEach { tab ->
                    val selected = tab == selectedTab
                    WideNavigationRailItem(
                        selected = selected,
                        railExpanded = false,
                        onClick = { onTab(tab) },
                        icon = { Icon(if (selected) tab.selectedIcon else tab.icon, contentDescription = null) },
                        label = { Text(stringResource(tab.label)) }
                    )
                }
            }
        }
    }
}

@Composable
internal fun DockedNavBar(
    visible: Boolean,
    showSettings: Boolean,
    selectedTab: DockTab,
    onTab: (DockTab) -> Unit,
    onHeightChanged: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically { it } + fadeIn(),
        exit = slideOutVertically { it } + fadeOut(),
        modifier = modifier
    ) {
        ShortNavigationBar(
            modifier = Modifier.onSizeChanged { onHeightChanged(it.height) }
        ) {
            DockTab.entries.filter { showSettings || it != DockTab.SETTINGS }.forEach { tab ->
                val selected = tab == selectedTab
                ShortNavigationBarItem(
                    selected = selected,
                    onClick = { onTab(tab) },
                    icon = { Icon(if (selected) tab.selectedIcon else tab.icon, contentDescription = null) },
                    label = { Text(stringResource(tab.label)) }
                )
            }
        }
    }
}
