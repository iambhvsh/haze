package `in`.iambhvsh.haze.presentation.player

import androidx.lifecycle.viewModelScope
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.domain.model.DownloadTarget
import `in`.iambhvsh.haze.domain.model.VideoServer
import kotlinx.coroutines.launch

internal fun PlayerViewModel.startVideoDownload(server: VideoServer) {
    viewModelScope.launch {
        val details = _mediaDetails.value ?: return@launch
        val currentServer = if (System.currentTimeMillis() - server.resolvedAt > STREAM_REFRESH_AGE_MS) {
            streamingRepository.refreshServer(server).getOrElse {
                _playerEvents.tryEmit(context.getString(R.string.player_server_expired))
                return@launch
            }
        } else {
            server
        }
        val episode = _currentEpisode.value
        val isMovie = _mediaType.value == "movie"
        runCatching {
            downloadRepository.download(
                server = currentServer,
                target = DownloadTarget(
                    tmdbId = details.id,
                    mediaType = _mediaType.value,
                    season = currentSeason,
                    episode = currentEpisodeNumber,
                    showTitle = details.name,
                    episodeTitle = episode?.name.takeUnless { isMovie },
                    posterPath = details.posterPath,
                    stillPath = episode?.stillPath ?: details.backdropPath,
                    year = details.date.take(4).toIntOrNull()
                )
            )
        }.onSuccess {
            _playerEvents.tryEmit(context.getString(R.string.er_download_started))
        }.onFailure {
            _playerEvents.tryEmit(it.message ?: context.getString(R.string.dl_could_not_start))
        }
    }
}
