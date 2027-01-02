package `in`.iambhvsh.haze.presentation.details

import androidx.lifecycle.viewModelScope
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.images.TmdbImages
import `in`.iambhvsh.haze.data.remote.model.toAnimeDto
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

internal fun DetailsViewModel.loadTitleDetails() {
    viewModelScope.launch {
        mutableUiState.value = DetailsUiState.Loading
        repository.getMediaDetails(animeId, mediaType)
            .onSuccess { details ->
                mutableUiState.value = DetailsUiState.Success(details)
                artworkPrefetcher.prefetch(
                    details.cast.take(20).map { TmdbImages.url("w185", it.profilePath) } +
                        details.recommendations?.results.orEmpty().map { TmdbImages.url("w342", it.posterPath) }
                )
                viewModelScope.launch { repository.addToWatchHistory(details.toAnimeDto(mediaType)) }
                details.seasons?.let { seasons ->
                    val lastWatchedSeason = titleProgress.first().firstOrNull()?.season
                    val defaultSeason = seasons.find { it.seasonNumber == lastWatchedSeason }
                        ?: seasons.filter { it.seasonNumber > 0 && it.episodeCount > 0 }.minByOrNull { it.seasonNumber }
                        ?: seasons.firstOrNull()
                    defaultSeason?.let { loadSeason(it.seasonNumber) }
                }
            }
            .onFailure { exception ->
                mutableUiState.value = DetailsUiState.Error(exception.message ?: context.getString(R.string.er_unknown))
            }
    }
}

internal fun DetailsViewModel.loadSeasonDetails(seasonNumber: Int) {
    if (mutableUiState.value !is DetailsUiState.Success) return
    viewModelScope.launch {
        (mutableUiState.value as? DetailsUiState.Success)?.let {
            mutableUiState.value = it.copy(isLoadingEpisodes = true, failedSeason = null)
        }
        repository.getSeasonDetails(animeId, seasonNumber)
            .onSuccess { seasonDetails ->
                artworkPrefetcher.prefetch(seasonDetails.episodes.map { TmdbImages.url("w300", it.stillPath) })
                (mutableUiState.value as? DetailsUiState.Success)?.let { success ->
                    mutableUiState.value = success.copy(selectedSeasonDetails = seasonDetails, isLoadingEpisodes = false)
                }
            }
            .onFailure {
                (mutableUiState.value as? DetailsUiState.Success)?.let { success ->
                    mutableUiState.value = success.copy(isLoadingEpisodes = false, failedSeason = seasonNumber)
                }
            }
    }
}
