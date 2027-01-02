package `in`.iambhvsh.haze.presentation.details

import androidx.lifecycle.viewModelScope
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.remote.model.AnimeDetailsDto
import `in`.iambhvsh.haze.data.remote.model.EpisodeDto
import `in`.iambhvsh.haze.domain.model.DownloadStatus
import `in`.iambhvsh.haze.domain.model.DownloadTarget
import `in`.iambhvsh.haze.domain.model.MediaIdentity
import `in`.iambhvsh.haze.domain.model.VideoServer
import `in`.iambhvsh.haze.domain.repository.SourcePreference
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

internal fun DetailsViewModel.targetFor(details: AnimeDetailsDto, episode: EpisodeDto) = DownloadTarget(
    tmdbId = animeId,
    mediaType = mediaType,
    season = episode.seasonNumber,
    episode = episode.episodeNumber,
    showTitle = details.name,
    episodeTitle = episode.name.takeIf { mediaType != "movie" },
    posterPath = details.posterPath,
    stillPath = episode.stillPath ?: details.backdropPath,
    year = details.date.take(4).toIntOrNull()
)

internal fun DetailsViewModel.enqueueEpisodes(episodes: List<EpisodeDto>) {
    val details = (mutableUiState.value as? DetailsUiState.Success)?.details ?: return
    downloadRepository.enqueue(episodes.map { targetFor(details, it) })
}

internal fun DetailsViewModel.openOptions(episodes: List<EpisodeDto>) {
    val details = (mutableUiState.value as? DetailsUiState.Success)?.details ?: return
    if (episodes.isEmpty()) return
    downloadOptionsJob?.cancel()
    val representative = episodes.first()
    val label = when {
        episodes.size > 1 -> null
        mediaType == "movie" -> null
        else -> context.getString(
            R.string.season_episode_format,
            representative.seasonNumber,
            representative.episodeNumber
        )
    }
    mutableDownloadOptions.value = DownloadOptionsUiState(
        title = details.name,
        episodeLabel = label,
        episodes = episodes,
        servers = emptyList(),
        isLoading = true,
        isBatch = episodes.size > 1
    )
    val identity = MediaIdentity(
        tmdbId = animeId,
        tmdbType = mediaType,
        title = details.name,
        season = representative.seasonNumber,
        episode = representative.episodeNumber,
        year = details.date.take(4).toIntOrNull()
    )
    downloadOptionsJob = viewModelScope.launch {
        streamingRepository.resolveServers(identity).collect { progress ->
            val current = mutableDownloadOptions.value ?: return@collect
            mutableDownloadOptions.value = current.copy(
                servers = progress.servers.filter { it.isDownloadable },
                isLoading = !progress.isComplete,
                completedProviders = progress.completedProviders,
                totalProviders = progress.totalProviders,
                isComplete = progress.isComplete
            )
        }
    }
}

internal fun DetailsViewModel.startDownloadFromServer(server: VideoServer) {
    val options = mutableDownloadOptions.value ?: return
    val details = (mutableUiState.value as? DetailsUiState.Success)?.details ?: return
    closeDownloadOptions()
    // A season pick skips what is already downloaded or on its way; a single pick re-downloads.
    val episodes = if (!options.isBatch) options.episodes else options.episodes.filterNot { episode ->
        episodeDownloads.value[episode.seasonNumber to episode.episodeNumber]
            ?.let { it.status == DownloadStatus.COMPLETED || DownloadStatus.isActive(it.status) } == true
    }
    val first = episodes.firstOrNull() ?: run {
        mutableMessages.tryEmit(context.getString(R.string.dl_season_already))
        return
    }
    val rest = episodes.drop(1)
    if (rest.isNotEmpty()) {
        downloadRepository.enqueue(
            rest.map { targetFor(details, it) },
            SourcePreference(providerId = server.providerId, qualityRank = server.quality.rank)
        )
    }
    viewModelScope.launch {
        try {
            downloadRepository.download(server, targetFor(details, first))
            mutableMessages.tryEmit(
                if (rest.isEmpty()) context.getString(R.string.er_download_started)
                else context.getString(R.string.dl_batch_queued, episodes.size)
            )
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            // That link was refused: let the queue find this one a source too.
            if (rest.isNotEmpty()) {
                downloadRepository.enqueue(listOf(targetFor(details, first)))
                mutableMessages.tryEmit(context.getString(R.string.dl_batch_queued, episodes.size))
            } else {
                mutableMessages.tryEmit(error.message ?: context.getString(R.string.dl_could_not_start))
            }
        }
    }
}
