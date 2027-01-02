package `in`.iambhvsh.haze.presentation.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.ui.graphics.vector.ImageVector
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.domain.model.BrowseGenre
import `in`.iambhvsh.haze.presentation.marketplace.SourcesPage

sealed class Screen(
    val route: String,
    val label: String = "",
    @StringRes val labelRes: Int? = null,
    val icon: ImageVector? = null
) {
    data object Home : Screen("home", "Home", R.string.nav_home, Icons.Default.Home)
    data object Search : Screen("search", "Search", R.string.nav_search, Icons.Default.Search)
    data object Library : Screen("library")
    data object Genre : Screen("genre/{genre}") {
        fun createRoute(genre: BrowseGenre) = "genre/${genre.name}"
    }
    data object WatchLater : Screen("watch_later", "Saved", R.string.nav_saved, Icons.Default.Bookmark)
    data object Downloads : Screen("downloads", "Downloads", R.string.nav_downloads, Icons.Default.Download)
    data object History : Screen("history", "History", R.string.nav_history, Icons.Default.History)
    data object Update : Screen("update")
    data object Settings : Screen("settings")
    data object Marketplace : Screen("marketplace?page={page}") {
        fun createRoute(page: SourcesPage?) = if (page == null) "marketplace" else "marketplace?page=$page"
    }
    data object Calendar : Screen("calendar")
    data object Stats : Screen("stats")
    data object Person : Screen("person/{personId}") {
        fun createRoute(personId: Int) = "person/$personId"
    }
    data object Profiles : Screen("profiles")
    data object CustomList : Screen("list/{listId}") {
        fun createRoute(listId: Long) = "list/$listId"
    }
    data object Details : Screen("details/{mediaType}/{animeId}") {
        fun createRoute(mediaType: String, animeId: Int) = "details/$mediaType/$animeId"
    }
    data object Player : Screen(
        "player/{mediaType}/{animeId}/{season}/{episode}?downloadId={downloadId}&localMediaId={localMediaId}"
    ) {
        fun createRoute(
            mediaType: String = "tv",
            animeId: Int = 0,
            season: Int = 0,
            episode: Int = 0,
            downloadId: String? = null,
            localMediaId: Long? = null
        ): String {
            val base = "player/$mediaType/$animeId/$season/$episode"
            val params = mutableListOf<String>()
            if (downloadId != null) params.add("downloadId=$downloadId")
            if (localMediaId != null) params.add("localMediaId=$localMediaId")
            return if (params.isNotEmpty()) "$base?${params.joinToString("&")}" else base
        }
    }
}
