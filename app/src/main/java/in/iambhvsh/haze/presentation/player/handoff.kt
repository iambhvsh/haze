package `in`.iambhvsh.haze.presentation.player

import `in`.iambhvsh.haze.data.local.entity.LOCAL_MEDIA_TYPE
import `in`.iambhvsh.haze.presentation.player.session.NowPlaying

/** Hands an unfinished source search to [PlaybackHandoff] when the player screen closes. */
internal fun PlayerViewModel.handoffOnCleared() {
    // Another player screen is open (e.g. next episode transition) and owns playback.
    if (!handoff.screenClosed()) return
    val identity = currentIdentity ?: return
    val details = _mediaDetails.value ?: return
    if (playbackStarted || _mediaType.value == LOCAL_MEDIA_TYPE) return
    val searching = _serversState.value is ServersState.Resolving || _serversState.value is ServersState.Ready
    if (!searching) return
    val playing = playbackSession.nowPlaying.value
        ?.takeIf { it.matches(_mediaType.value, identity.tmdbId, currentSeason, currentEpisodeNumber) }
    if (playing?.downloadId != null) return
    val item = playing ?: NowPlaying(
        mediaType = _mediaType.value,
        tmdbId = details.id,
        season = currentSeason,
        episode = currentEpisodeNumber,
        downloadId = null,
        mediaUri = "",
        title = details.name,
        episodeTitle = _currentEpisode.value?.name.takeUnless { _mediaType.value == "movie" },
        posterPath = details.posterPath,
        backdropPath = details.backdropPath,
        stillPath = _currentEpisode.value?.stillPath,
        next = _nextEpisode.value,
        server = null,
        startPositionMs = _startPositionMs.value ?: 0L
    )
    handoff.takeOver(
        item = item,
        identity = identity,
        known = availableServers().filterNot { it.id in failedServerIds },
        failed = failedServerIds.toSet(),
        loading = playing?.server
    )
}
