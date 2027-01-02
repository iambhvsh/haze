package `in`.iambhvsh.haze.presentation.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import `in`.iambhvsh.haze.data.local.entity.LOCAL_MEDIA_TYPE
import `in`.iambhvsh.haze.data.settings.NavBarStyle
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import `in`.iambhvsh.haze.presentation.player.session.MiniPlayer
import `in`.iambhvsh.haze.presentation.player.session.MiniPlayerViewModel
import `in`.iambhvsh.haze.presentation.player.session.NowPlaying
import `in`.iambhvsh.haze.presentation.player.session.RisingDock
import `in`.iambhvsh.haze.presentation.player.session.VideoFlight
import `in`.iambhvsh.haze.ui.theme.AppMotion

private val DockedBarFallbackHeight = 64.dp

@Composable
internal fun BoxScope.DockOverlay(
    navController: NavHostController,
    dockState: DockState,
    flight: VideoFlight,
    miniPlayerViewModel: MiniPlayerViewModel,
    nowPlaying: NowPlaying?,
    pendingItem: NowPlaying?,
    isOnPlayer: Boolean,
    playerOnScreen: Boolean,
    isCompact: Boolean,
    pageCovered: Boolean,
    currentTab: DockTab?,
    lastTab: DockTab,
    showSettings: Boolean,
    navBarStyle: NavBarStyle,
    dockedBarHeightPx: Int,
    onDockedBarHeight: (Int) -> Unit,
    onTab: (DockTab) -> Unit,
    onExpandFromMini: () -> Unit
) {
    val dockedNavBar = navBarStyle == NavBarStyle.DOCKED
    val dockTab = if (isOnPlayer && flight.active) DockTab.of(navController.previousBackStackEntry?.destination?.route) else currentTab
    val showTabs = dockTab != null && isCompact && !pageCovered
    val dockInsets = WindowInsets.safeDrawing.union(WindowInsets.navigationBarsIgnoringVisibility)
    val safeBottom = dockInsets.asPaddingValues().calculateBottomPadding()
    val dockedHeight = with(LocalDensity.current) { if (dockedBarHeightPx > 0) dockedBarHeightPx.toDp() else safeBottom + DockedBarFallbackHeight }
    val videoReady = !playerOnScreen || flight.landed
    val showPlayer = (flight.active || (!isOnPlayer && videoReady)) && (nowPlaying != null || pendingItem != null)
    val dockTabs = showTabs && !dockedNavBar
    val dockBottom by animateDpAsState(
        targetValue = if (showTabs && dockedNavBar) dockedHeight + 8.dp else safeBottom + 12.dp,
        animationSpec = if (flight.active) snap() else ExpressiveMotion.spatialSpec(),
        label = "Dock clearance"
    )
    val playingItem = nowPlaying ?: pendingItem
    var playingArtwork by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(playingItem) { playingItem?.let { playingArtwork = it.posterPath ?: it.backdropPath } }
    AnimatedVisibility(
        visible = (!isOnPlayer || flight.active) && (dockTabs || showPlayer),
        enter = if (flight.active) EnterTransition.None else fadeIn(tween(AppMotion.TAB_EXIT_MS)),
        exit = if (flight.liftsDock) ExitTransition.None else fadeOut(tween(100)),
        modifier = Modifier.align(Alignment.BottomCenter).windowInsetsPadding(dockInsets.only(WindowInsetsSides.Horizontal))
            .offset { IntOffset(0, -dockBottom.coerceAtLeast(0.dp).roundToPx()) }.padding(horizontal = 16.dp)
    ) {
        RisingDock(flight) {
            AppDock(dockState, dockTabs, showSettings, dockTab ?: lastTab, onTab, playingArtwork, showPlayer) {
                MiniPlayer(
                    viewModel = miniPlayerViewModel,
                    videoReady = videoReady,
                    onLift = { dockState.lift = it },
                    onExpand = { item ->
                        onExpandFromMini()
                        navController.navigate(
                            Screen.Player.createRoute(
                                mediaType = item.mediaType,
                                animeId = item.tmdbId,
                                season = item.season,
                                episode = item.episode,
                                downloadId = item.downloadId,
                                localMediaId = item.tmdbId.toLong().takeIf { item.mediaType == LOCAL_MEDIA_TYPE }
                            )
                        ) { launchSingleTop = true }
                    }
                )
            }
        }
    }
    DockedNavBar(showTabs && dockedNavBar, showSettings, dockTab ?: lastTab, onTab, onDockedBarHeight, Modifier.align(Alignment.BottomCenter))
}
