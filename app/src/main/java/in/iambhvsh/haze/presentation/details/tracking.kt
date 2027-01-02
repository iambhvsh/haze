package `in`.iambhvsh.haze.presentation.details

import androidx.lifecycle.viewModelScope
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.local.entity.CustomListItemEntity
import `in`.iambhvsh.haze.data.local.entity.ReminderEntity
import `in`.iambhvsh.haze.data.remote.model.AnimeDetailsDto
import `in`.iambhvsh.haze.data.remote.model.EpisodeDto
import `in`.iambhvsh.haze.domain.model.WatchProgress
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

internal fun DetailsViewModel.toggleTitleReminder() {
    val details = (mutableUiState.value as? DetailsUiState.Success)?.details ?: return
    viewModelScope.launch {
        val profileId = settings.activeProfileId.value
        if (reminderSet.value) {
            reminderRepository.remove(profileId, mediaType, animeId)
            mutableMessages.tryEmit(context.getString(R.string.remind_removed))
        } else {
            reminderRepository.add(
                ReminderEntity(
                    profileId = profileId,
                    mediaType = mediaType,
                    tmdbId = animeId,
                    title = details.name,
                    posterPath = details.posterPath
                )
            )
            mutableMessages.tryEmit(context.getString(R.string.remind_set))
        }
    }
}

internal fun DetailsViewModel.markEpisodeWatched(episode: EpisodeDto, watched: Boolean) {
    val details = (mutableUiState.value as? DetailsUiState.Success)?.details ?: return
    viewModelScope.launch {
        if (!watched) {
            watchProgressRepository.clearEpisode(mediaType, animeId, episode.seasonNumber, episode.episodeNumber)
            return@launch
        }
        val durationMs = (episode.runtime ?: details.typicalRuntime ?: DEFAULT_RUNTIME_MIN) * 60_000L
        watchProgressRepository.record(
            WatchProgress(
                tmdbId = animeId,
                mediaType = mediaType,
                season = episode.seasonNumber,
                episode = episode.episodeNumber,
                title = details.name,
                episodeTitle = episode.name.takeIf { mediaType != "movie" },
                posterPath = details.posterPath,
                backdropPath = details.backdropPath,
                stillPath = episode.stillPath,
                positionMs = durationMs,
                durationMs = durationMs,
                completed = true
            )
        )
    }
}

internal fun DetailsViewModel.markTitleWatched(watched: Boolean) {
    val details = (mutableUiState.value as? DetailsUiState.Success)?.details ?: return
    if (mutableTitleWatchedBusy.value) return
    viewModelScope.launch {
        if (!watched) {
            watchProgressRepository.clearTitle(mediaType, animeId)
            mutableMessages.tryEmit(context.getString(R.string.details_marked_unwatched, details.name))
            return@launch
        }
        if (mediaType == "movie") {
            setWatched(details.movieEpisode(), true)
            return@launch
        }
        mutableTitleWatchedBusy.value = true
        try {
            val done = titleProgress.first().filter { it.completed }.map { it.season to it.episode }.toSet()
            var marked = 0
            var failedSeasons = 0
            details.seasons.orEmpty()
                .filter { it.seasonNumber > 0 && it.episodeCount > 0 && isReleased(it.airDate) }
                .sortedBy { it.seasonNumber }
                .forEach { season ->
                    val episodes = repository.getSeasonDetails(animeId, season.seasonNumber).getOrNull()?.episodes
                    if (episodes == null) {
                        failedSeasons++
                        return@forEach
                    }
                    episodes
                        .filter { isReleased(it.airDate) && (it.seasonNumber to it.episodeNumber) !in done }
                        .forEach { episode ->
                            setWatched(episode, true)
                            marked++
                        }
                }
            mutableMessages.tryEmit(
                when {
                    failedSeasons > 0 -> context.getString(R.string.details_seasons_failed, failedSeasons)
                    marked == 0 -> context.getString(R.string.er_everything_watched)
                    marked == 1 -> context.getString(R.string.details_marked_episodes_one)
                    else -> context.getString(R.string.details_marked_episodes_other, marked)
                }
            )
        } finally {
            mutableTitleWatchedBusy.value = false
        }
    }
}

internal fun DetailsViewModel.updateListMembership(listId: Long, add: Boolean) {
    val details = (mutableUiState.value as? DetailsUiState.Success)?.details ?: return
    viewModelScope.launch {
        if (add) listRepository.add(asListItem(details, listId)) else listRepository.remove(listId, mediaType, animeId)
    }
}

internal fun DetailsViewModel.toggleTitleRating(value: Int) {
    val details = (mutableUiState.value as? DetailsUiState.Success)?.details ?: return
    viewModelScope.launch {
        ratingRepository.toggle(
            mediaType = mediaType,
            tmdbId = animeId,
            rating = value,
            title = details.name,
            genreIds = details.genres.orEmpty().map { it.id }.toSet(),
            language = details.originalLanguage,
            voteAverage = details.voteAverage
        )
    }
}

internal fun DetailsViewModel.createListAndAdd(name: String) {
    val details = (mutableUiState.value as? DetailsUiState.Success)?.details ?: return
    if (name.isBlank()) return
    viewModelScope.launch {
        val listId = listRepository.create(name)
        listRepository.add(asListItem(details, listId))
        mutableMessages.tryEmit(context.getString(R.string.details_added_to, name.trim()))
    }
}

private fun DetailsViewModel.asListItem(details: AnimeDetailsDto, listId: Long) = CustomListItemEntity(
    listId = listId,
    tmdbId = animeId,
    mediaType = mediaType,
    title = details.name,
    posterPath = details.posterPath,
    voteAverage = details.voteAverage
)
