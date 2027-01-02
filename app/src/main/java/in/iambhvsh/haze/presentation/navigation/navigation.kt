package `in`.iambhvsh.haze.presentation.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import `in`.iambhvsh.haze.data.settings.StartScreen
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import `in`.iambhvsh.haze.presentation.components.LocalPageTint
import `in`.iambhvsh.haze.presentation.components.LocalSharedTransition
import `in`.iambhvsh.haze.presentation.components.LocalWindowWidthClass
import `in`.iambhvsh.haze.presentation.components.PageTint
import `in`.iambhvsh.haze.presentation.player.session.LocalVideoFlight
import `in`.iambhvsh.haze.presentation.player.session.MiniPlayerViewModel
import `in`.iambhvsh.haze.presentation.player.session.VideoFlightOverlay
import `in`.iambhvsh.haze.presentation.player.session.rememberVideoFlight
import `in`.iambhvsh.haze.presentation.profiles.ProfilesViewModel
import `in`.iambhvsh.haze.presentation.profiles.WhoIsWatchingScreen
import `in`.iambhvsh.haze.presentation.shortcuts.ShortcutRequest
import `in`.iambhvsh.haze.presentation.welcome.WelcomeScreen
import kotlinx.coroutines.flow.first

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalSharedTransitionApi::class)
@Composable
fun AppNavigation(
    navController: NavHostController = rememberNavController(),
    windowSizeClass: WindowWidthSizeClass = WindowWidthSizeClass.Compact,
    shortcutRequest: ShortcutRequest? = null,
    onShortcutHandled: () -> Unit = {},
    deepLinkRequest: DeepLinkRequest? = null,
    onDeepLinkHandled: () -> Unit = {}
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val currentTab = DockTab.of(currentDestination?.route)
    val isCompact = windowSizeClass == WindowWidthSizeClass.Compact
    val isOnPlayer = currentDestination?.route?.startsWith("player/") == true
    val miniPlayerViewModel: MiniPlayerViewModel = hiltViewModel()
    val nowPlaying by miniPlayerViewModel.session.nowPlaying.collectAsState()
    val pendingPlayback by miniPlayerViewModel.handoff.pending.collectAsState()
    val appViewModel: AppViewModel = hiltViewModel()
    val startRoute = remember {
        when (appViewModel.startScreen) {
            StartScreen.HOME -> Screen.Home.route
            StartScreen.SEARCH -> Screen.Search.route
            StartScreen.SAVED -> Screen.WatchLater.route
            StartScreen.DOWNLOADS -> Screen.Downloads.route
            StartScreen.HISTORY -> Screen.History.route
        }
    }
    val profilesViewModel: ProfilesViewModel = hiltViewModel()
    val profiles by profilesViewModel.profiles.collectAsState()
    val activeProfile by profilesViewModel.activeProfile.collectAsState()
    val showLaunchPicker by profilesViewModel.showLaunchPicker.collectAsState()
    val access by profilesViewModel.access.collectAsState()
    val profileLocked = access == ProfilesViewModel.Access.LOCKED
    var showProfilePicker by rememberSaveable { mutableStateOf(false) }
    val isOnline by appViewModel.isOnline.collectAsState()
    val navBarStyle by appViewModel.navBarStyle.collectAsState()
    val dockState = rememberDockState()
    LaunchedEffect(currentDestination?.route) { dockState.unfold() }
    var pageCovered by remember { mutableStateOf(false) }
    val pageTint = remember { PageTint() }
    var dockedBarHeightPx by remember { mutableIntStateOf(0) }

    fun openTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    fun openTab(screen: Screen) = openTab(screen.route)
    fun onTab(tab: DockTab) {
        dockState.unfold()
        val route = currentDestination?.route
        when {
            route == tab.route -> navController.currentBackStackEntry?.savedStateHandle?.set(
                if (tab == DockTab.SEARCH) "focusSearch" else "scrollToTop",
                System.currentTimeMillis()
            )
            currentTab == tab && navController.popBackStack(tab.route, inclusive = false) -> Unit
            else -> openTab(tab.route)
        }
    }
    fun goBack() {
        if (navController.previousBackStackEntry == null) openTab(DockTab.LIBRARY.route) else navController.popBackStack()
    }

    NavigationIntents(
        navController = navController,
        appViewModel = appViewModel,
        profilesViewModel = profilesViewModel,
        shortcutRequest = shortcutRequest,
        onShortcutHandled = onShortcutHandled,
        deepLinkRequest = deepLinkRequest,
        onDeepLinkHandled = onDeepLinkHandled,
        onHideProfilePicker = { showProfilePicker = false },
        openTab = ::openTab
    )

    var lastTab by rememberSaveable { mutableStateOf(DockTab.HOME) }
    LaunchedEffect(currentTab) { currentTab?.let { lastTab = it } }
    val showRail = !isCompact && !isOnPlayer
    val animatedNav = !ExpressiveMotion.reducedMotion()
    var playerFromMini by remember { mutableStateOf(false) }
    LaunchedEffect(isOnPlayer) { if (!isOnPlayer) playerFromMini = false }
    val visibleEntries by navController.visibleEntries.collectAsState()
    val playerOnScreen = visibleEntries.any { it.destination.route == Screen.Player.route }
    val flight = rememberVideoFlight()
    val castStatus by miniPlayerViewModel.session.castStatus.collectAsState()
    val nativeHdr by miniPlayerViewModel.session.nativeHdr.collectAsState()
    SideEffect {
        flight.onPlayer = isOnPlayer
        flight.carries = animatedNav && nowPlaying != null && (!nativeHdr || castStatus.isCasting)
    }
    LaunchedEffect(flight.active) { if (flight.active) flight.liftsDock = true }
    LaunchedEffect(isOnPlayer, playerOnScreen) {
        if (isOnPlayer || !playerOnScreen) flight.landed = false
        else { snapshotFlow { flight.active && flight.progress >= 1f }.first { it }; flight.landed = true }
    }

    CompositionLocalProvider(LocalWindowWidthClass provides windowSizeClass, LocalPageTint provides pageTint, LocalVideoFlight provides flight) {
        Row(modifier = Modifier.fillMaxSize()) {
            AppRail(showRail, activeProfile?.isKids != true, lastTab, pageTint, ::onTab)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .nestedScroll(dockState.connection)
                    .then(if (showRail) Modifier.consumeWindowInsets(WindowInsets.safeDrawing.only(WindowInsetsSides.Start)) else Modifier)
            ) {
                CompositionLocalProvider(LocalSharedTransition provides null, LocalNavController provides navController) {
                    NavHost(
                        navController = navController,
                        startDestination = startRoute,
                        modifier = Modifier.fillMaxSize(),
                        enterTransition = { with(NavTransitions) { enter(animatedNav, playerFromMini) } },
                        exitTransition = { with(NavTransitions) { exit(animatedNav, playerFromMini) } },
                        popEnterTransition = { with(NavTransitions) { popEnter(animatedNav) } },
                        popExitTransition = { with(NavTransitions) { popExit(animatedNav) } },
                        predictivePopEnterTransition = { with(NavTransitions) { predictivePopEnter() } },
                        predictivePopExitTransition = { with(NavTransitions) { predictivePopExit(animatedNav) } }
                    ) {
                        appRoutes(navController, profilesViewModel, activeProfile, nowPlaying != null || pendingPlayback != null, flight, { pageCovered = it }, { showProfilePicker = true }, ::openTab, ::goBack)
                    }
                }
                androidx.compose.animation.AnimatedVisibility(
                    visible = !isOnline && !isOnPlayer,
                    enter = slideInVertically { -it } + fadeIn(),
                    exit = slideOutVertically { -it } + fadeOut(),
                    modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    OfflineBanner(showDownloadsAction = currentDestination?.route != Screen.Downloads.route, onOpenDownloads = { openTab(Screen.Downloads) })
                }
                DockOverlay(
                    navController = navController,
                    dockState = dockState,
                    flight = flight,
                    miniPlayerViewModel = miniPlayerViewModel,
                    nowPlaying = nowPlaying,
                    pendingItem = pendingPlayback?.item,
                    isOnPlayer = isOnPlayer,
                    playerOnScreen = playerOnScreen,
                    isCompact = isCompact,
                    pageCovered = pageCovered,
                    currentTab = currentTab,
                    lastTab = lastTab,
                    showSettings = activeProfile?.isKids != true,
                    navBarStyle = navBarStyle,
                    dockedBarHeightPx = dockedBarHeightPx,
                    onDockedBarHeight = { dockedBarHeightPx = it },
                    onTab = ::onTab,
                    onExpandFromMini = { playerFromMini = true }
                )
                VideoFlightOverlay(flight)
            }
        }
    }
    if (access == ProfilesViewModel.Access.LOADING) Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
    AnimatedVisibility(visible = profileLocked || showLaunchPicker || showProfilePicker, enter = if (profileLocked) EnterTransition.None else fadeIn(), exit = fadeOut()) {
        WhoIsWatchingScreen(
            profiles = profiles,
            activeId = activeProfile?.id,
            locked = profileLocked,
            viewModel = profilesViewModel,
            onBack = if (showProfilePicker && !showLaunchPicker && !profileLocked) ({ showProfilePicker = false }) else null,
            onSelect = { profilesViewModel.select(it.id); showProfilePicker = false; openTab(Screen.Home) },
            onManage = { profilesViewModel.dismissLaunchPicker(); showProfilePicker = false; navController.navigate(Screen.Profiles.route) { launchSingleTop = true } }
        )
    }
    WelcomeScreen(waiting = access != ProfilesViewModel.Access.OPEN || showLaunchPicker || isOnPlayer)
}
