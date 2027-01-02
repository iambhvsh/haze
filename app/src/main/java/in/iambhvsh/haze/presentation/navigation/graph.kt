package `in`.iambhvsh.haze.presentation.navigation

import androidx.compose.runtime.collectAsState
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import `in`.iambhvsh.haze.data.local.entity.LOCAL_MEDIA_TYPE
import `in`.iambhvsh.haze.domain.model.Profile
import `in`.iambhvsh.haze.domain.model.BrowseGenre
import `in`.iambhvsh.haze.presentation.calendar.CalendarScreen
import `in`.iambhvsh.haze.presentation.downloads.DownloadsScreen
import `in`.iambhvsh.haze.presentation.home.HomeScreen
import `in`.iambhvsh.haze.presentation.library.LibraryScreen
import `in`.iambhvsh.haze.presentation.lists.CustomListScreen
import `in`.iambhvsh.haze.presentation.marketplace.MarketplaceScreen
import `in`.iambhvsh.haze.presentation.marketplace.SourcesPage
import `in`.iambhvsh.haze.presentation.player.session.VideoFlight
import `in`.iambhvsh.haze.presentation.profiles.ManageProfilesScreen
import `in`.iambhvsh.haze.presentation.profiles.ProfilesViewModel
import `in`.iambhvsh.haze.presentation.search.SearchScreen
import `in`.iambhvsh.haze.presentation.settings.SettingsScreen
import `in`.iambhvsh.haze.presentation.stats.StatsScreen
import `in`.iambhvsh.haze.presentation.update.UpdateScreen
import `in`.iambhvsh.haze.presentation.history.WatchHistoryScreen
import `in`.iambhvsh.haze.presentation.saved.WatchLaterScreen

internal fun NavGraphBuilder.appRoutes(
    navController: NavHostController,
    profilesViewModel: ProfilesViewModel,
    activeProfile: Profile?,
    somethingPlaying: Boolean,
    flight: VideoFlight,
    onCover: (Boolean) -> Unit,
    onSwitchProfile: () -> Unit,
    openTab: (Screen) -> Unit,
    goBack: () -> Unit
) {
    screen(Screen.Home.route) { backStackEntry ->
        val scrollToTop = backStackEntry.savedStateHandle.getStateFlow("scrollToTop", 0L).collectAsState().value
        HomeScreen(
            scrollToTop = scrollToTop,
            onCover = onCover,
            somethingPlaying = somethingPlaying,
            onAnimeClick = { animeId, mediaType -> navController.navigate(Screen.Details.createRoute(mediaType, animeId)) },
            onResume = { progress ->
                navController.navigate(Screen.Player.createRoute(progress.mediaType, progress.tmdbId, progress.season, progress.episode))
            },
            onPlay = { mediaType, id -> navController.navigate(Screen.Player.createRoute(mediaType, id, season = 1, episode = 1)) },
            onOpenDownloads = { openTab(Screen.Downloads) },
            onOpenDetails = { mediaType, id -> navController.navigate(Screen.Details.createRoute(mediaType, id)) },
            profile = activeProfile,
            onSwitchProfile = onSwitchProfile
        )
    }

    screen(Screen.Search.route) { backStackEntry ->
        val focusTrigger = backStackEntry.savedStateHandle.getStateFlow("focusSearch", 0L).collectAsState().value
        SearchScreen(
            onBackClick = { navController.popBackStack() },
            onAnimeClick = { animeId, mediaType -> navController.navigate(Screen.Details.createRoute(mediaType, animeId)) },
            focusTrigger = focusTrigger,
            onOpenGenre = { genre -> navController.navigate(Screen.Genre.createRoute(genre)) }
        )
    }

    screen(
        route = Screen.Genre.route,
        arguments = listOf(navArgument("genre") { type = NavType.StringType })
    ) { backStackEntry ->
        SearchScreen(
            onBackClick = { navController.popBackStack() },
            onAnimeClick = { animeId, mediaType -> navController.navigate(Screen.Details.createRoute(mediaType, animeId)) },
            startGenre = BrowseGenre.entries.firstOrNull { it.name == backStackEntry.arguments?.getString("genre") }
        )
    }

    screen(Screen.Library.route) { backStackEntry ->
        val scrollToTop = backStackEntry.savedStateHandle.getStateFlow("scrollToTop", 0L).collectAsState().value
        LibraryScreen(
            onOpenTitle = { type, id -> navController.navigate(Screen.Details.createRoute(type, id)) },
            onPlayDownload = { download ->
                navController.navigate(
                    Screen.Player.createRoute(download.mediaType, download.tmdbId, download.season, download.episode, downloadId = download.downloadId)
                )
            },
            onResume = { entry ->
                navController.navigate(Screen.Player.createRoute(entry.mediaType, entry.tmdbId, entry.season, entry.episode))
            },
            onOpenSaved = { navController.navigate(Screen.WatchLater.route) },
            onOpenDownloads = { navController.navigate(Screen.Downloads.route) },
            onOpenHistory = { navController.navigate(Screen.History.route) },
            onOpenCalendar = { navController.navigate(Screen.Calendar.route) },
            onOpenStats = { navController.navigate(Screen.Stats.route) },
            onOpenList = { listId -> navController.navigate(Screen.CustomList.createRoute(listId)) },
            onBrowse = { openTab(Screen.Home) },
            scrollToTop = scrollToTop
        )
    }

    screen(Screen.WatchLater.route) {
        WatchLaterScreen(
            onBackClick = goBack,
            onAnimeClick = { animeId, mediaType -> navController.navigate(Screen.Details.createRoute(mediaType, animeId)) }
        )
    }

    screen(Screen.Calendar.route) {
        CalendarScreen(
            onBackClick = { navController.popBackStack() },
            onOpenDetails = { id, type -> navController.navigate(Screen.Details.createRoute(type, id)) },
            onPlay = { item ->
                navController.navigate(Screen.Player.createRoute(item.mediaType, item.tmdbId, item.season ?: 0, item.episode ?: 0))
            }
        )
    }

    screen(
        route = Screen.CustomList.route,
        arguments = listOf(navArgument("listId") { type = NavType.LongType })
    ) {
        CustomListScreen(
            onBackClick = { navController.popBackStack() },
            onOpenTitle = { id, type -> navController.navigate(Screen.Details.createRoute(type, id)) }
        )
    }

    screen(Screen.Downloads.route) {
        DownloadsScreen(
            onBackClick = goBack,
            onDownloadClick = { download ->
                navController.navigate(
                    Screen.Player.createRoute(download.mediaType, download.tmdbId, download.season, download.episode, downloadId = download.downloadId)
                )
            },
            onLocalMediaClick = { localMedia ->
                navController.navigate(
                    Screen.Player.createRoute(LOCAL_MEDIA_TYPE, localMedia.id.toInt(), 0, 0, localMediaId = localMedia.id)
                )
            }
        )
    }

    screen(Screen.History.route) {
        WatchHistoryScreen(
            onBackClick = goBack,
            onOpenStats = { navController.navigate(Screen.Stats.route) },
            onResume = { entry ->
                navController.navigate(Screen.Player.createRoute(entry.mediaType, entry.tmdbId, entry.season, entry.episode))
            },
            onOpenDetails = { mediaType, id -> navController.navigate(Screen.Details.createRoute(mediaType, id)) }
        )
    }

    screen(Screen.Stats.route) {
        StatsScreen(
            onBackClick = { navController.popBackStack() },
            onOpenDetails = { mediaType, id -> navController.navigate(Screen.Details.createRoute(mediaType, id)) }
        )
    }

    screen(Screen.Update.route) {
        UpdateScreen(onBackClick = { navController.popBackStack() })
    }

    screen(Screen.Settings.route) {
        SettingsScreen(
            onBackClick = { navController.popBackStack() },
            onOpenSources = { navController.navigate(Screen.Marketplace.createRoute(it)) },
            onOpenProfiles = { navController.navigate(Screen.Profiles.route) },
            onOpenUpdates = { navController.navigate(Screen.Update.route) }
        )
    }

    screen(Screen.Profiles.route) {
        ManageProfilesScreen(viewModel = profilesViewModel, onBackClick = { navController.popBackStack() })
    }

    screen(
        route = Screen.Marketplace.route,
        arguments = listOf(navArgument("page") { type = NavType.StringType; nullable = true })
    ) { entry ->
        MarketplaceScreen(
            onBackClick = { navController.popBackStack() },
            startPage = SourcesPage.entries.firstOrNull { it.name == entry.arguments?.getString("page") }
        )
    }

    mediaRoutes(navController, flight)
}
