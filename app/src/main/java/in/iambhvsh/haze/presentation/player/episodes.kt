package `in`.iambhvsh.haze.presentation.player

import android.net.Uri
import android.util.Log
import `in`.iambhvsh.haze.data.images.TmdbImages
import `in`.iambhvsh.haze.data.remote.model.AnimeDetailsDto
import `in`.iambhvsh.haze.data.remote.model.EpisodeDto
import `in`.iambhvsh.haze.domain.model.MediaIdentity
import `in`.iambhvsh.haze.domain.model.VideoServer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import java.time.LocalDate
import kotlin.time.Duration.Companion.seconds

internal suspend fun PlayerViewModel.loadSeasonEpisodes(
    mediaType: String,
    tmdbId: Int,
    seasonNumber: Int,
    currentEpisodeNumber: Int
) {
    if (mediaType == "movie") {
        _nextEpisodes.value = emptyList()
        _currentEpisode.value = null
        return
    }
    _isLoadingEpisodes.value = true
    var nextTarget: NextEpisodeTarget? = null
    try {
        val seasonDetails = tmdbApi.getSeasonDetails(tmdbId, seasonNumber)
        _seasonEpisodes.value = seasonDetails.episodes
        _currentEpisode.value = seasonDetails.episodes
            .find { it.episodeNumber == currentEpisodeNumber }
        _nextEpisodes.value = seasonDetails.episodes
            .filter { it.episodeNumber > currentEpisodeNumber }
        nextTarget = findNextEpisode(
            tmdbId = tmdbId,
            seasonNumber = seasonNumber,
            remaining = _nextEpisodes.value
        )
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        Log.w("PlayerViewModel", "Could not load season $seasonNumber episodes for $tmdbId", error)
    }
    _isLoadingEpisodes.value = false
    val target = nextTarget
    if (target != null) {
        _nextEpisode.value = target
        // After the list is shown: offline, the next season's request only times out.
        warmUpNext(target, seasonNumber, tmdbId)
    }
}

internal suspend fun PlayerViewModel.loadSkipSegments(
    details: AnimeDetailsDto,
    mediaType: String,
    season: Int,
    episode: Int
) {
    val isMovie = mediaType == "movie"
    // Later seasons are separate AniSkip/MAL entries, told apart by the year they started.
    val seasonYear = if (isMovie || season <= 1) {
        null
    } else {
        details.seasons?.firstOrNull { it.seasonNumber == season }?.airDate?.take(4)?.toIntOrNull()
    }
    val identity = MediaIdentity(
        tmdbId = details.id,
        tmdbType = mediaType,
        title = details.name,
        season = season,
        episode = episode
    )
    _skipSegments.value = skipTimesRepository.segmentsFor(identity, seasonYear)
}

internal suspend fun PlayerViewModel.findNextEpisode(
    tmdbId: Int,
    seasonNumber: Int,
    remaining: List<EpisodeDto>
): NextEpisodeTarget? {
    remaining.firstOrNull { isReleased(it.airDate) }?.let { episode ->
        return NextEpisodeTarget(seasonNumber, episode.episodeNumber, episode.name, episode.stillPath)
    }
    // The season is over (or the rest is unreleased): continue with the next real season.
    val seasons = _mediaDetails.value?.seasons
        ?: animeRepository.getAnimeDetails(tmdbId).getOrNull()?.seasons
        ?: return null
    val nextSeason = seasons
        .filter { it.seasonNumber > seasonNumber && it.episodeCount > 0 }
        .minByOrNull { it.seasonNumber }
        ?: return null
    if (!isReleased(nextSeason.airDate)) return null
    return NextEpisodeTarget(nextSeason.seasonNumber, 1, null, null)
}

private fun isReleased(airDate: String?): Boolean {
    if (airDate.isNullOrBlank()) return true
    return runCatching { !LocalDate.parse(airDate).isAfter(LocalDate.now()) }.getOrDefault(true)
}

/** Pre-resolves and probes the next episode's servers near the end of playback. */
internal suspend fun PlayerViewModel.warmNextEpisodeImpl(
    mediaType: String,
    id: Int,
    season: Int,
    episode: Int,
    next: NextEpisodeTarget
) {
    while (true) {
        val identity = currentIdentity
        val playing = playbackSession.nowPlaying.value
        if (identity != null && playing?.matches(mediaType, id, season, episode) == true &&
            identity.tmdbId == id && identity.season == season && identity.episode == episode
        ) {
            val active = playbackSession.activePlayer
            val matchesItem = if (playbackSession.castStatus.value.isCasting) {
                active.currentMediaItem?.mediaId == playing.key
            } else {
                active.currentMediaItem?.localConfiguration?.uri == Uri.parse(playing.mediaUri)
            }
            val duration = active.duration
            if (matchesItem && active.isPlaying && duration > 0L &&
                duration - active.currentPosition in 0L..300_000L
            ) {
                // Use the same bounded, provider-aware cache as foreground resolution.
                var found = emptyList<VideoServer>()
                streamingRepository.resolveServers(
                    identity.copy(season = next.season, episode = next.episode),
                    includeFallbacks = false,
                    preferLastWorking = true
                ).catch { error -> Log.w("PlayerViewModel", "Next episode lookup failed", error) }
                    .collect { progress -> found = progress.servers }
                // Probe top candidates early so the next episode skips dead links.
                checkLinks(found.take(WARM_PROBED_SERVERS))
                return
            }
        }
        delay(2.seconds)
    }
}

internal suspend fun PlayerViewModel.warmUpNext(
    target: NextEpisodeTarget,
    seasonNumber: Int,
    tmdbId: Int
) {
    artworkPrefetcher.prefetch(
        _nextEpisodes.value.take(UP_NEXT_PRELOAD_EPISODES).map { TmdbImages.url("w300", it.stillPath) }
    )
    if (target.season == seasonNumber) return
    val first = try {
        tmdbApi.getSeasonDetails(tmdbId, target.season)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        null
    }?.episodes?.firstOrNull { it.episodeNumber == target.episode } ?: return
    // Guard against a newer episode load replacing _nextEpisode mid-request.
    if (_nextEpisode.value !== target) return
    _nextEpisode.value = target.copy(title = first.name, stillPath = first.stillPath)
    artworkPrefetcher.prefetch(listOf(TmdbImages.url("w300", first.stillPath)))
}
