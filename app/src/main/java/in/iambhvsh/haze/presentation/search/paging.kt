package `in`.iambhvsh.haze.presentation.search

import androidx.lifecycle.viewModelScope
import `in`.iambhvsh.haze.data.remote.model.AnimeDto
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal suspend fun SearchViewModel.loadPage(target: Int) {
    val state = mutableUiState.value
    mutableUiState.update {
        if (target == 1) it.copy(isLoading = true, error = null, endReached = false) else it.copy(isLoadingMore = true)
    }
    val genre = state.genre
    val result = if (genre != null) {
        repository.discoverByGenre(genre, target).map { list ->
            when (state.sort) {
                SortOption.TOP_RATED -> list.sortedByDescending { it.voteAverage ?: 0.0 }
                SortOption.NEWEST -> list.sortedByDescending(AnimeDto::date)
                else -> list
            }
        }
    } else {
        val type = when (state.filter) {
            SearchFilter.MOVIES -> "movie"
            SearchFilter.SERIES -> "tv"
            else -> "all"
        }
        repository.searchAnime(state.query.trim(), target, type, state.sort.apiValue)
    }
    if (target == 1) autoLoadedPages = 0
    result.fold(
        onSuccess = { list ->
            page = target
            mutableUiState.update { current ->
                val merged = if (target == 1) list else (current.results + list).distinctBy { "${it.mediaType}:${it.id}" }
                val cover = current.cover ?: list.takeIf { genre != null }?.let { titles ->
                    val withPicture = titles.filter { it.backdropPath != null }
                    withPicture.firstOrNull { it.id == SearchViewModel.genreCovers[genre] } ?: withPicture.firstOrNull()
                }
                current.copy(
                    results = merged, cover = cover, answered = if (genre == null) state.query.trim() else null,
                    isLoading = false, isLoadingMore = false,
                    endReached = list.isEmpty() || (target > 1 && merged.size == current.results.size)
                )
            }
            fillFilteredResults()
        },
        onFailure = { error ->
            mutableUiState.update {
                it.copy(isLoading = false, isLoadingMore = false, error = if (target == 1) error.message ?: searchFailedMessage() else it.error)
            }
        }
    )
}

/** With filters on, keeps fetching (a few pages at most) until there's a screenful to show. */
internal fun SearchViewModel.fillFilteredResults() {
    val state = mutableUiState.value
    if (state.filters.activeCount == 0 || state.isBrowsing) return
    if (state.isLoading || state.isLoadingMore || state.endReached) return
    if (state.visibleResults.size >= SearchViewModel.MIN_FILTERED_RESULTS || autoLoadedPages >= SearchViewModel.MAX_AUTO_PAGES) return
    autoLoadedPages++
    searchJob = viewModelScope.launch { loadPage(page + 1) }
}
