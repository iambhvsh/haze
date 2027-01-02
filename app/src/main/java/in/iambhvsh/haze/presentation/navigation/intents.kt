package `in`.iambhvsh.haze.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.NavHostController
import `in`.iambhvsh.haze.presentation.profiles.ProfilesViewModel
import `in`.iambhvsh.haze.presentation.shortcuts.AppShortcut
import `in`.iambhvsh.haze.presentation.shortcuts.ShortcutRequest
import kotlinx.coroutines.flow.first

@Composable
internal fun NavigationIntents(
    navController: NavHostController,
    appViewModel: AppViewModel,
    profilesViewModel: ProfilesViewModel,
    shortcutRequest: ShortcutRequest?,
    onShortcutHandled: () -> Unit,
    deepLinkRequest: DeepLinkRequest?,
    onDeepLinkHandled: () -> Unit,
    onHideProfilePicker: () -> Unit,
    openTab: (Screen) -> Unit
) {
    LaunchedEffect(shortcutRequest) {
        val request = shortcutRequest ?: return@LaunchedEffect
        profilesViewModel.access.first { it == ProfilesViewModel.Access.OPEN }
        when (request.shortcut) {
            AppShortcut.SEARCH -> openTab(Screen.Search)
            AppShortcut.DOWNLOADS -> openTab(Screen.Downloads)
            AppShortcut.CONTINUE_WATCHING -> {
                val latest = appViewModel.latestContinueWatching()
                if (latest == null) openTab(Screen.Home)
                else navController.navigate(Screen.Player.createRoute(latest.mediaType, latest.tmdbId, latest.season, latest.episode)) { launchSingleTop = true }
            }
        }
        onShortcutHandled()
    }
    LaunchedEffect(deepLinkRequest) {
        val request = deepLinkRequest ?: return@LaunchedEffect
        profilesViewModel.access.first { it == ProfilesViewModel.Access.OPEN }
        navController.navigate(Screen.Details.createRoute(request.mediaType, request.tmdbId))
        onDeepLinkHandled()
    }
}
