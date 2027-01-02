package `in`.iambhvsh.haze.presentation.player.session

import android.net.Uri
import `in`.iambhvsh.haze.data.remote.model.SubtitleDto
import `in`.iambhvsh.haze.domain.model.VideoServer
import `in`.iambhvsh.haze.presentation.player.NextEpisodeTarget
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

data class NowPlaying(
    val mediaType: String,
    val tmdbId: Int,
    val season: Int,
    val episode: Int,
    val downloadId: String?,
    val mediaUri: String,
    val title: String,
    val episodeTitle: String?,
    val posterPath: String?,
    val backdropPath: String?,
    val stillPath: String?,
    val next: NextEpisodeTarget?,
    val server: VideoServer?,
    val startPositionMs: Long = 0L
) {
    val isMovie: Boolean get() = mediaType == "movie"

    val key: String get() = "$mediaType:$tmdbId:$season:$episode"

    val subtitle: String
        get() = if (isMovie) "" else "S$season · E$episode" + (episodeTitle?.let { " · $it" } ?: "")

    fun matches(mediaType: String, tmdbId: Int, season: Int, episode: Int): Boolean =
        this.mediaType == mediaType && this.tmdbId == tmdbId && this.season == season && this.episode == episode
}

data class CastStatus(
    val supported: Boolean = false,
    val devicesAvailable: Boolean = false,
    val connecting: Boolean = false,
    val deviceName: String? = null
) {
    val isCasting: Boolean get() = deviceName != null
}

data class CastError(val message: String, val fromStream: Boolean)

data class CastSubtitleOption(val id: String, val label: String, val language: String?)

data class CastSubtitles(val options: List<CastSubtitleOption> = emptyList(), val activeId: String? = null)

data class CastAudioOption(val id: String, val label: String, val name: String?, val language: String?)

data class CastStreamOptions(
    val qualities: List<Int> = emptyList(),
    val selectedHeight: Int = 0,
    val audios: List<CastAudioOption> = emptyList(),
    val selectedAudioId: String? = null
)

sealed interface SleepTimer {
    data class After(val minutes: Int, val endsAtMs: Long) : SleepTimer
    data object EndOfEpisode : SleepTimer
}

/** Strips credential headers for hosts outside the source's registrable domain. */
internal class StreamRequestHeaders(
    private val all: Map<String, String>,
    private val site: String?
) {
    private val presentation: Map<String, String> =
        all.filterKeys { name -> name.lowercase() !in CREDENTIAL_HEADERS }

    fun forUri(uri: Uri): Map<String, String> {
        if (site == null || presentation.size == all.size) return all
        return if (siteOf(uri.toString()) == site) all else presentation
    }

    companion object {
        val NONE = StreamRequestHeaders(emptyMap(), null)
        private val CREDENTIAL_HEADERS = setOf("cookie", "authorization")

        fun of(headers: Map<String, String>, streamUrl: String?) =
            if (headers.isEmpty()) NONE else StreamRequestHeaders(headers, streamUrl?.let(::siteOf))

        private fun siteOf(url: String): String? {
            val parsed = url.toHttpUrlOrNull() ?: return null
            return parsed.topPrivateDomain() ?: parsed.host
        }
    }
}

internal object SessionConstants {
    val sessionLock = Any()
    const val TAG = "PlaybackSession"
    const val PROGRESS_TICK_MS = 1_000L
    const val MAX_RECONNECT_ATTEMPTS = 3
    const val RECONNECT_STEP_MS = 3_000L
    const val MAX_WEAK_RECONNECT_ATTEMPTS = 12
    const val MAX_RECONNECT_WAIT_MS = 10_000L
    // Newly restored networks often drop the first request.
    const val NETWORK_SETTLE_MS = 1_000L
    const val PROGRESS_SAVE_INTERVAL_MS = 10_000L
    const val GRAPH_REDRAW_SETTLE_MS = 250L

    // Grace period for views detaching from a player replaced mid-playback.
    const val OLD_PLAYER_RELEASE_DELAY_MS = 2_000L
    const val VOLUME_STEP = 0.05
    // Receivers load every subtitle track with the media; cap to avoid slow loads.
    const val MAX_CAST_SUBTITLES = 12

    // Stable ID so the system and Android Auto retain the session.
    const val SESSION_ID = "Haze"
    const val SESSION_REQUEST_CODE = 41

    const val EXTRA_MEDIA_TYPE = "openstream.media_type"
    const val EXTRA_TMDB_ID = "openstream.tmdb_id"
    const val EXTRA_SEASON = "openstream.season"
    const val EXTRA_EPISODE = "openstream.episode"
    const val EXTRA_SOURCE_URI = "openstream.source_uri"
    const val EXTRA_DOWNLOAD_ID = "openstream.download_id"
    const val EXTRA_TITLE = "openstream.title"
    const val EXTRA_EPISODE_TITLE = "openstream.episode_title"
    const val EXTRA_POSTER = "openstream.poster"
    const val EXTRA_BACKDROP = "openstream.backdrop"
    const val EXTRA_STILL = "openstream.still"
    const val EXTRA_SERVER_ID = "openstream.server_id"
    const val EXTRA_PROVIDER_ID = "openstream.provider_id"
    const val EXTRA_PROVIDER_NAME = "openstream.provider_name"
    const val EXTRA_SERVER_NAME = "openstream.server_name"
    const val EXTRA_SERVER_QUALITY = "openstream.server_quality"
}
