package `in`.iambhvsh.haze.presentation.player

import androidx.media3.common.PlaybackException
import `in`.iambhvsh.haze.data.remote.model.AnimeDetailsDto
import `in`.iambhvsh.haze.domain.model.VideoServer

internal const val MAX_AUTOMATIC_FAILOVERS = 3
internal const val WARM_PROBED_SERVERS = 3
internal const val STREAM_REFRESH_AGE_MS = 6 * 60 * 60 * 1_000L
internal const val UP_NEXT_PRELOAD_EPISODES = 3

/** The episode playback continues with, possibly the first episode of the next season. */
data class NextEpisodeTarget(
    val season: Int,
    val episode: Int,
    val title: String?,
    val stillPath: String?
)

sealed interface ServersState {
    data object Idle : ServersState

    data class Resolving(
        val servers: List<VideoServer>,
        val activeId: String?,
        val completedProviders: Int,
        val totalProviders: Int,
        val failedProviders: List<String>
    ) : ServersState

    data class Ready(
        val servers: List<VideoServer>,
        val activeId: String?,
        val failedProviders: List<String>
    ) : ServersState

    data class Empty(val failedProviders: List<String>) : ServersState
}

internal fun AnimeDetailsDto.isAnime(): Boolean =
    genres.orEmpty().any { it.id == 16 } && originalLanguage.equals("ja", ignoreCase = true)

internal fun PlaybackException.isUnsupportedVideoFormat(): Boolean = when (errorCode) {
    PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED,
    PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
    PlaybackException.ERROR_CODE_DECODING_FAILED -> true
    else -> false
}
