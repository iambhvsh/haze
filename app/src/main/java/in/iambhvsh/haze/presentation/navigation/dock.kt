package `in`.iambhvsh.haze.presentation.navigation

import android.content.Context
import android.view.accessibility.AccessibilityManager
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.presentation.components.ArtworkTheme
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import `in`.iambhvsh.haze.ui.theme.AppMotion

enum class DockTab(val route: String, @StringRes val label: Int, val icon: ImageVector, val selectedIcon: ImageVector) {
    HOME("home", R.string.nav_home, Icons.Outlined.Home, Icons.Filled.Home),
    SEARCH("search", R.string.nav_search, Icons.Outlined.Search, Icons.Filled.Search),
    LIBRARY("library", R.string.nav_your_stuff, Icons.Outlined.VideoLibrary, Icons.Filled.VideoLibrary),
    SETTINGS("settings", R.string.st_title, Icons.Outlined.Settings, Icons.Filled.Settings);

    companion object {
        fun of(route: String?): DockTab? = when (route) {
            Screen.WatchLater.route, Screen.Downloads.route, Screen.History.route -> LIBRARY
            else -> entries.firstOrNull { it.route == route }
        }
    }
}

@Stable
class DockState(private val foldAfterPx: Float, private val unfoldAfterPx: Float, private val canFold: Boolean) {
    var folded by mutableStateOf(false)
        private set
    var lift by mutableFloatStateOf(0f)
    private var travel = 0f

    fun unfold() {
        folded = false
        travel = 0f
    }

    val connection = object : NestedScrollConnection {
        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
            if (!canFold || source != NestedScrollSource.UserInput || kotlin.math.abs(consumed.y) < 2f) {
                // Pushing against the top of a list always brings the dock back.
                if (source == NestedScrollSource.UserInput && available.y > 0f) unfold()
                return Offset.Zero
            }
            if ((consumed.y > 0f) != (travel > 0f)) travel = 0f
            travel += consumed.y
            if (travel < -foldAfterPx) folded = true
            if (travel > unfoldAfterPx) folded = false
            return Offset.Zero
        }
    }
}

@Composable
fun rememberDockState(): DockState {
    val density = LocalDensity.current
    val context = LocalContext.current
    return remember(density) {
        // With a screen reader on, tabs that come and go would be hard to find again.
        val reader = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
        with(density) { DockState(56.dp.toPx(), 28.dp.toPx(), canFold = reader?.isTouchExplorationEnabled != true) }
    }
}

/** Unified bottom dock hosting navigation tabs and the mini player; folds on downward scroll. */
@Composable
fun AppDock(
    state: DockState,
    showTabs: Boolean,
    showSettings: Boolean = true,
    selected: DockTab?,
    onTab: (DockTab) -> Unit,
    playingArtwork: String?,
    showPlayer: Boolean,
    modifier: Modifier = Modifier,
    player: @Composable () -> Unit
) {
    ArtworkTheme(path = playingArtwork.takeIf { showPlayer }) {
        val colors = MaterialTheme.colorScheme
        val container = if (showPlayer) colors.primaryContainer else colors.surfaceContainerHighest
        val content = if (showPlayer) colors.onPrimaryContainer else colors.onSurface
        val tabs = remember(showSettings) { DockTab.entries.filter { showSettings || it != DockTab.SETTINGS } }
        val compact = state.folded && !showPlayer
        val openTab = if (compact) FOLDED_TAB else openTabWidth(tabs)
        val closedTab = if (compact) FOLDED_TAB else CLOSED_TAB
        BoxWithConstraints(modifier.graphicsLayer { translationY = state.lift }, contentAlignment = Alignment.BottomCenter) {
            val playerWidth = minOf(maxWidth, 560.dp)
            // Under a video the tabs are as wide as the video is; on their own they sit close together.
            val tabsWidth = if (showPlayer) playerWidth - DOCK_PADDING * 2 else closedTab * (tabs.size - 1) + openTab
            val openWeight = if (showPlayer) OPEN_TAB_SHARE else openTab / closedTab
            val still = ExpressiveMotion.reducedMotion()
            val width by animateDpAsState(
                if (showPlayer) playerWidth else tabsWidth + DOCK_PADDING * 2,
                if (still) snap() else AppMotion.dockWidthSpec,
                label = "Dock width"
            )
            val expand = if (still) snap() else AppMotion.dockSizeSpec
            val fade = if (still) snap() else AppMotion.dockFadeSpec
            Surface(
                shape = RoundedCornerShape(32.dp),
                color = container,
                contentColor = content,
                shadowElevation = 0.dp,
                modifier = Modifier
                    .widthIn(max = width.coerceAtLeast(0.dp))
                    .fillMaxWidth()
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    AnimatedVisibility(
                        visible = showPlayer,
                        enter = expandVertically(expand, expandFrom = Alignment.Top) + fadeIn(fade),
                        exit = shrinkVertically(expand, shrinkTowards = Alignment.Top) + fadeOut(fade)
                    ) {
                        // Held open while the video leaves, so the dock closes smoothly over it.
                        Box(Modifier.fillMaxWidth().heightIn(min = 76.dp)) { player() }
                    }
                    AnimatedVisibility(
                        visible = showTabs && !(state.folded && showPlayer),
                        enter = expandVertically(expand, expandFrom = Alignment.Bottom) + fadeIn(fade),
                        exit = shrinkVertically(expand, shrinkTowards = Alignment.Bottom) + fadeOut(fade)
                    ) {
                        DockTabs(tabs = tabs, selected = selected, compact = compact, width = tabsWidth, openWeight = openWeight, filled = showPlayer, onTab = onTab)
                    }
                }
            }
        }
    }
}

internal val DOCK_PADDING = 6.dp
private val CLOSED_TAB = 58.dp
private val FOLDED_TAB = 54.dp

private const val OPEN_TAB_SHARE = 1.6f
internal val FILLED_GAP = 6.dp

/** Sized to the longest localized tab name so dock width stays constant across tabs. */
@Composable
private fun openTabWidth(tabs: List<DockTab>): Dp {
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
    val names = tabs.map { stringResource(it.label) }
    val density = LocalDensity.current
    val longest = remember(names, style, density) {
        with(density) { names.maxOf { measurer.measure(it, style, maxLines = 1, softWrap = false).size.width }.toDp() }
    }
    // The icon, the gap, and room at both ends.
    return (longest + 24.dp + 8.dp + 34.dp).coerceIn(100.dp, 200.dp)
}
