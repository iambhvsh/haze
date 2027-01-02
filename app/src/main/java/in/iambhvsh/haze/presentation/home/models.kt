package `in`.iambhvsh.haze.presentation.home

import `in`.iambhvsh.haze.data.local.entity.TitleRatingEntity
import `in`.iambhvsh.haze.data.local.entity.WatchLaterEntity
import `in`.iambhvsh.haze.data.remote.model.AnimeDto
import `in`.iambhvsh.haze.data.repository.HiddenTitlesRepository
import `in`.iambhvsh.haze.data.settings.HomeRows
import `in`.iambhvsh.haze.domain.model.WatchProgress

enum class RailStyle {
    /** Big rank numerals beside posters, for a top-ten list. */
    RANKED,

    /** Wide backdrop cards, for what is airing now. */
    LANDSCAPE,

    POSTER
}

data class HomeRail(
    val key: String,
    val title: String,
    val style: RailStyle,
    val items: List<AnimeDto>
)

sealed interface HomeUiState {
    data object Loading : HomeUiState

    data class Success(
        val hero: List<AnimeDto>,
        val rails: List<HomeRail>,
        val isRefreshing: Boolean = false
    ) : HomeUiState

    data class Error(val message: String) : HomeUiState
}

/** A taste match for the "Top matches for you" rail. */
data class MatchUi(
    val item: AnimeDto,
    val percent: Int,
    val becauseName: String?,
    /** Stable LazyRow key: a movie and a show can share a TMDB id, so the type is part of it. */
    val key: String
)

internal data class MatchInputs(
    val ratings: List<TitleRatingEntity>,
    val lists: List<Set<Pair<String, Int>>>,
    val saved: List<WatchLaterEntity>,
    val progress: List<WatchProgress>,
    val hidden: Set<String>
)

/** The same shape as [titleKey], for something being watched. */
internal val WatchProgress.key: String get() = "$mediaType:$tmdbId"

internal val AnimeDto.homeMediaType: String get() = if (isMovie) "movie" else "tv"

/** Keys of the per-service rows, which load after the rest of Home. */
internal const val SERVICE_RAIL_PREFIX = HomeRows.SERVICE_PREFIX

/** Rails show 20 titles; the first screenfuls of each are worth having ready. */
internal const val PREFETCH_PER_RAIL = 12

internal fun HomeUiState.Success.without(hidden: Set<String>): HomeUiState.Success {
    fun List<AnimeDto>.visible() = filterNot { HiddenTitlesRepository.key(it.homeMediaType, it.id) in hidden }
    return copy(
        hero = hero.visible(),
        rails = rails.map { it.copy(items = it.items.visible()) }.filter { it.items.isNotEmpty() }
    )
}
