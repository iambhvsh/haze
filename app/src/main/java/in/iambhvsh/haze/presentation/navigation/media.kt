package `in`.iambhvsh.haze.presentation.navigation

import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import `in`.iambhvsh.haze.presentation.details.DetailsScreen
import `in`.iambhvsh.haze.presentation.person.PersonScreen
import `in`.iambhvsh.haze.presentation.player.PlayerScreen
import `in`.iambhvsh.haze.presentation.player.session.CarryVideoAway
import `in`.iambhvsh.haze.presentation.player.session.VideoFlight

internal fun NavGraphBuilder.mediaRoutes(
    navController: NavHostController,
    flight: VideoFlight
) {
    screen(
        route = Screen.Details.route,
        arguments = listOf(
            navArgument("mediaType") { type = NavType.StringType },
            navArgument("animeId") { type = NavType.IntType }
        )
    ) { backStackEntry ->
        val mediaType = backStackEntry.arguments?.getString("mediaType") ?: "tv"
        val animeId = backStackEntry.arguments?.getInt("animeId") ?: return@screen
        DetailsScreen(
            mediaType = mediaType,
            onBackClick = { navController.popBackStack() },
            onPlayClick = { season, episode -> navController.navigate(Screen.Player.createRoute(mediaType, animeId, season, episode)) },
            onOpenTitle = { id, type -> navController.navigate(Screen.Details.createRoute(type, id)) },
            onOpenPerson = { personId -> navController.navigate(Screen.Person.createRoute(personId)) },
            onOpenGenre = { genre -> navController.navigate(Screen.Genre.createRoute(genre)) },
            onOpenDownloads = {
                navController.navigate(Screen.Downloads.route) {
                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            }
        )
    }

    screen(
        route = Screen.Person.route,
        arguments = listOf(navArgument("personId") { type = NavType.IntType })
    ) {
        PersonScreen(
            onBackClick = { navController.popBackStack() },
            onOpenTitle = { id, type -> navController.navigate(Screen.Details.createRoute(type, id)) }
        )
    }

    screen(
        route = Screen.Player.route,
        arguments = listOf(
            navArgument("mediaType") { type = NavType.StringType },
            navArgument("animeId") { type = NavType.IntType },
            navArgument("season") { type = NavType.IntType },
            navArgument("episode") { type = NavType.IntType },
            navArgument("downloadId") { type = NavType.StringType; nullable = true; defaultValue = null },
            navArgument("localMediaId") { type = NavType.LongType; defaultValue = -1L }
        )
    ) { backStackEntry ->
        val mediaType = backStackEntry.arguments?.getString("mediaType") ?: "tv"
        val animeId = backStackEntry.arguments?.getInt("animeId") ?: return@screen
        val season = backStackEntry.arguments?.getInt("season") ?: return@screen
        val episode = backStackEntry.arguments?.getInt("episode") ?: return@screen
        val downloadId = backStackEntry.arguments?.getString("downloadId")
        val localMediaIdArg = backStackEntry.arguments?.getLong("localMediaId")?.takeIf { it != -1L }

        CarryVideoAway(flight) {
            val current = navController.currentBackStackEntry
            val below = navController.previousBackStackEntry
            when {
                current?.id == backStackEntry.id -> below?.destination?.route != Screen.Player.route
                current?.destination?.route == Screen.Player.route -> false
                below?.id == backStackEntry.id -> flight.carries
                else -> true
            }
        }
        PlayerScreen(
            mediaType = mediaType,
            tmdbId = animeId,
            season = season,
            episode = episode,
            downloadId = downloadId,
            localMediaId = localMediaIdArg,
            onBackClick = { navController.popBackStack() },
            onOpenDetails = { type, id ->
                navController.navigate(Screen.Details.createRoute(type, id)) { launchSingleTop = true }
            },
            onOpenTitle = { id, type -> navController.navigate(Screen.Details.createRoute(type, id)) },
            onEpisodeClick = { newSeason, newEpisode ->
                navController.navigate(Screen.Player.createRoute(mediaType, animeId, newSeason, newEpisode)) {
                    popUpTo(Screen.Player.route) { inclusive = true }
                }
            }
        )
    }
}
