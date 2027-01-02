package `in`.iambhvsh.haze.presentation.player

import androidx.lifecycle.viewModelScope
import `in`.iambhvsh.haze.data.local.entity.LOCAL_MEDIA_TYPE
import `in`.iambhvsh.haze.data.remote.model.AnimeDetailsDto
import `in`.iambhvsh.haze.data.remote.model.SubtitleDto
import `in`.iambhvsh.haze.data.remote.model.toAnimeDto
import `in`.iambhvsh.haze.domain.model.MediaIdentity
import `in`.iambhvsh.haze.presentation.player.session.NowPlaying
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

internal fun PlayerViewModel.observeNowPlaying() {
    viewModelScope.launch {
        combine(_mediaDetails, _currentEpisode, _nextEpisode, _activeServer, _mediaUri) { details, episode, next, server, media ->
            if (details == null || media == null) return@combine null
            NowPlaying(
                mediaType = _mediaType.value,
                tmdbId = details.id,
                season = currentSeason,
                episode = currentEpisodeNumber,
                downloadId = media.second,
                mediaUri = media.first,
                title = details.name,
                episodeTitle = episode?.name.takeUnless { _mediaType.value == "movie" },
                posterPath = details.posterPath,
                backdropPath = details.backdropPath,
                stillPath = episode?.stillPath,
                next = next,
                server = server,
                startPositionMs = _startPositionMs.value ?: 0L
            )
        }.collect { nowPlaying -> nowPlaying?.let(playbackSession::update) }
    }
}

/**
 * Opening something other than what is playing: stop the old title now (its progress is
 * saved) instead of letting its audio run on until the new one finds a source. The same
 * episode reopened from the mini player is left alone so it carries on where it is.
 */
internal fun PlayerViewModel.stopOtherTitle(mediaType: String, tmdbId: Int, season: Int, episode: Int) {
    val playing = playbackSession.nowPlaying.value ?: return
    if (playing.matches(mediaType, tmdbId, season, episode)) return
    playbackSession.stop(keepSleepTimer = true)
}

internal fun PlayerViewModel.loadLocalMediaImpl(id: Long) {
    loadJob?.cancel()
    resolutionJob?.cancel()
    handoff.cancel()
    stopOtherTitle(LOCAL_MEDIA_TYPE, id.toInt(), season = 1, episode = 1)
    _mediaType.value = LOCAL_MEDIA_TYPE
    currentSeason = 1
    currentEpisodeNumber = 1
    viewModelScope.launch {
        val item = localMediaRepository.getLocalMediaById(id) ?: return@launch
        _mediaDetails.value = AnimeDetailsDto(
            id = item.id.toInt(),
            movieTitle = item.displayName,
            overview = "",
            posterPath = null,
            backdropPath = null,
            voteAverage = 0.0
        )
        onMediaLoaded(item.uri, null)
    }
}

internal fun PlayerViewModel.loadSeasonDetailsImpl(
    mediaType: String,
    tmdbId: Int,
    seasonNumber: Int,
    currentEpisodeNumber: Int,
    resolveStreams: Boolean
) {
    loadJob?.cancel()
    resolutionJob?.cancel()
    _mediaType.value = mediaType
    currentSeason = seasonNumber
    this.currentEpisodeNumber = currentEpisodeNumber
    currentIdentity = null
    _mediaUri.value = null
    _startPositionMs.value = null
    _nextEpisode.value = null
    _mediaDetails.value = null
    _currentEpisode.value = null
    _onlineSubtitles.value = emptyList()
    _savedSubtitles.value = emptyList<SubtitleDto>() to emptySet()
    _skipSegments.value = emptyList()
    _nextEpisodes.value = emptyList()
    _seasonEpisodes.value = emptyList()
    _title.value = mediaType to tmdbId
    _serversState.value = ServersState.Idle
    _activeServer.value = null
    failedServerIds.clear()
    probedFirstPickId = null
    automaticFailovers = 0
    backupSourcesSearched = false
    switchedFrom = null
    audioToKeep = null

    // This screen owns the search again; a stream the handoff already started is continued
    // below like any other in the mini player.
    handoff.cancel()
    val continuing = playbackSession.nowPlaying.value
        ?.takeIf { it.matches(mediaType, tmdbId, seasonNumber, currentEpisodeNumber) }
    if (continuing == null) stopOtherTitle(mediaType, tmdbId, seasonNumber, currentEpisodeNumber)
    adoptedServer = continuing?.server?.takeIf { continuing.downloadId == null }
    userChosenServerId = adoptedServer?.id
    playbackStarted = adoptedServer != null
    adoptedServer?.let { _activeServer.value = it }

    loadJob = viewModelScope.launch {
        launch {
            _startPositionMs.value = if (continuing != null) {
                playbackSession.currentPositionMs()
            } else {
                watchProgressRepository.get(mediaType, tmdbId, seasonNumber, currentEpisodeNumber)
                    ?.resumePositionMs ?: 0L
            }
        }

        launch {
            // The richer lookup brings recommendations for the "More like this" row.
            val detailsResult = animeRepository.getMediaDetails(tmdbId, mediaType)
            detailsResult.onSuccess { details ->
                _mediaDetails.value = details
                animeRepository.addToWatchHistory(details.toAnimeDto(mediaType))
                val identity = MediaIdentity(
                    tmdbId = tmdbId,
                    tmdbType = mediaType,
                    title = details.name,
                    season = seasonNumber,
                    episode = currentEpisodeNumber,
                    year = details.date.take(4).toIntOrNull()
                )
                currentIdentity = identity
                if (resolveStreams) startResolution(identity)
                if (details.isAnime()) {
                    launch { loadSkipSegments(details, mediaType, seasonNumber, currentEpisodeNumber) }
                }
            }.onFailure {
                if (resolveStreams) _serversState.value = ServersState.Empty(emptyList())
            }
        }

        launch {
            loadSeasonEpisodes(mediaType, tmdbId, seasonNumber, currentEpisodeNumber)
        }

        launch {
            savedSubtitleRepository.observe(mediaType, tmdbId, seasonNumber, currentEpisodeNumber).collect { saved ->
                _savedSubtitles.value = saved.map {
                    savedSubtitleRepository.toSubtitleDto(mediaType, tmdbId, seasonNumber, currentEpisodeNumber, it)
                } to saved.mapNotNullTo(HashSet()) { it.originId }
            }
        }

        launch {
            _onlineSubtitles.value = subtitleRepository.search(
                MediaIdentity(
                    tmdbId = tmdbId,
                    tmdbType = mediaType,
                    title = "",
                    season = seasonNumber,
                    episode = currentEpisodeNumber
                )
            )
        }
    }
}
