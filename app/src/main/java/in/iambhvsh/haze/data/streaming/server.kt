package `in`.iambhvsh.haze.data.streaming

import `in`.iambhvsh.haze.domain.model.StreamAudio
import `in`.iambhvsh.haze.domain.model.StreamQuality
import `in`.iambhvsh.haze.domain.model.VideoServer

object ServerChoice {
    const val SAME_AUDIO = 0
    const val MAYBE_SAME_AUDIO = 1
    const val OTHER_AUDIO = 2

    fun audioFit(wanted: VideoServer, candidate: VideoServer): Int {
        val wantedLanguage = wanted.audioLanguage?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
        val language = candidate.audioLanguage?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
        val severalTracks = candidate.audio == StreamAudio.MULTI
        return when {
            wantedLanguage != null && language != null ->
                if (wantedLanguage == language) SAME_AUDIO else if (severalTracks) MAYBE_SAME_AUDIO else OTHER_AUDIO
            wanted.audio.spoken() == candidate.audio.spoken() ->
                // Two dubs are only the same when neither says it is in some other language.
                if (wanted.isDub && wantedLanguage != language) MAYBE_SAME_AUDIO else SAME_AUDIO
            severalTracks || candidate.audio == StreamAudio.UNKNOWN -> MAYBE_SAME_AUDIO
            wanted.audio == StreamAudio.MULTI || wanted.audio == StreamAudio.UNKNOWN -> MAYBE_SAME_AUDIO
            else -> OTHER_AUDIO
        }
    }

    fun standIn(wanted: VideoServer, servers: List<VideoServer>, isDead: (VideoServer) -> Boolean): VideoServer? =
        servers.minWithOrNull(compareBy({ isDead(it) }, { audioFit(wanted, it) }))

    fun lighter(current: VideoServer, servers: List<VideoServer>): VideoServer? {
        val below = if (current.quality == StreamQuality.UNKNOWN) StreamQuality.Q720.rank else current.quality.rank
        return servers
            .filter { it.id != current.id && it.quality != StreamQuality.UNKNOWN && it.quality.rank < below }
            .filter { audioFit(current, it) == SAME_AUDIO }
            .maxByOrNull { it.quality.rank }
    }

    /** Raw and subtitled streams both carry the original voices. */
    private fun StreamAudio.spoken(): StreamAudio = if (this == StreamAudio.RAW) StreamAudio.SUB else this
}
