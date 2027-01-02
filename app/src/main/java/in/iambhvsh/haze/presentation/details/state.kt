package `in`.iambhvsh.haze.presentation.details

import `in`.iambhvsh.haze.data.remote.model.AnimeDetailsDto
import `in`.iambhvsh.haze.data.remote.model.EpisodeDto
import `in`.iambhvsh.haze.data.remote.model.SeasonDetailsDto
import `in`.iambhvsh.haze.domain.model.VideoServer
import java.time.LocalDate

internal const val DEFAULT_RUNTIME_MIN = 24

internal fun isReleased(airDate: String?): Boolean {
    val date = airDate?.takeIf { it.isNotBlank() } ?: return true
    return runCatching { !LocalDate.parse(date.take(10)).isAfter(LocalDate.now()) }.getOrDefault(true)
}

internal fun isFuture(date: String?): Boolean {
    val parsed = date?.takeIf { it.isNotBlank() } ?: return false
    return runCatching { LocalDate.parse(parsed.take(10)).isAfter(LocalDate.now()) }.getOrDefault(false)
}

/** Episodes aired so far across the regular seasons, from season sizes and the next air date. */
internal fun AnimeDetailsDto.airedEpisodeCount(): Int {
    val next = nextEpisodeToAir?.takeIf { it.seasonNumber > 0 && !isReleased(it.airDate) }
    return seasons.orEmpty()
        .filter { it.seasonNumber > 0 && isReleased(it.airDate) }
        .sumOf { season ->
            when {
                next == null || season.seasonNumber < next.seasonNumber -> season.episodeCount
                season.seasonNumber == next.seasonNumber -> (next.episodeNumber - 1).coerceIn(0, season.episodeCount)
                else -> 0
            }
        }
}

/** The movie as the single "episode" progress is stored under (season 1, episode 1). */
internal fun AnimeDetailsDto.movieEpisode() = EpisodeDto(
    id = id,
    name = name,
    overview = overview,
    voteAverage = voteAverage,
    voteCount = voteCount ?: 0,
    airDate = date,
    episodeNumber = 1,
    seasonNumber = 1,
    stillPath = backdropPath,
    productionCode = "",
    runtime = runtime,
    showId = id
)

sealed interface DetailsUiState {
    data object Loading : DetailsUiState
    data class Success(
        val details: AnimeDetailsDto,
        val selectedSeasonDetails: SeasonDetailsDto? = null,
        val isLoadingEpisodes: Boolean = false,
        /** The season whose episodes could not be loaded, until it is asked for again. */
        val failedSeason: Int? = null
    ) : DetailsUiState
    data class Error(val message: String) : DetailsUiState
}

/** Live source results for the long-press download picker. */
data class DownloadOptionsUiState(
    val title: String,
    val episodeLabel: String?,
    val episodes: List<EpisodeDto>,
    val servers: List<VideoServer>,
    val isLoading: Boolean,
    val completedProviders: Int = 0,
    val totalProviders: Int = 0,
    val isComplete: Boolean = false,
    val isBatch: Boolean = false
)
