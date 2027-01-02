package `in`.iambhvsh.haze.presentation.player.session

import android.net.Uri
import android.os.Bundle
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import com.google.android.gms.cast.TextTrackStyle
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.cast.CastMediaItemConverter
import `in`.iambhvsh.haze.data.cast.CastMediaProxy
import `in`.iambhvsh.haze.data.cast.HlsAudioRendition
import `in`.iambhvsh.haze.data.cast.HlsRenditionSelector
import `in`.iambhvsh.haze.data.cast.HlsSelection
import `in`.iambhvsh.haze.data.remote.model.SubtitleDto
import `in`.iambhvsh.haze.domain.model.StreamQuality
import `in`.iambhvsh.haze.domain.model.VideoServer
import `in`.iambhvsh.haze.presentation.player.components.settings.SUBTITLES_OFF
import `in`.iambhvsh.haze.presentation.player.components.settings.sameLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.IOException
import java.net.InetAddress
import java.util.Locale

internal data class CastBuild(
    val mediaItem: MediaItem,
    val tracks: Map<String, Long>,
    val probe: CastMediaProxy.StreamProbe
)

internal fun PlaybackSession.pickCastSubtitles(forcedId: String?): Pair<List<SubtitleDto>, String?> {
    val preferred = preferredSubtitleLanguage
    val activeId = forcedId ?: preferred
        ?.takeUnless { it == SUBTITLES_OFF }
        ?.let { language -> subtitleCandidates.firstOrNull { sameLanguage(it.language, language) }?.id }
    val active = subtitleCandidates.firstOrNull { it.id == activeId }
    val ordered = (listOfNotNull(active) + subtitleCandidates.filter { it.id != activeId })
        .distinctBy { it.url }
        .take(SessionConstants.MAX_CAST_SUBTITLES)
    return ordered to active?.id
}

@OptIn(UnstableApi::class)
internal fun PlaybackSession.localSelection(): HlsSelection {
    if (!localPlayerCreated) return HlsSelection(maxHeight = heightCap().takeIf { it != Int.MAX_VALUE } ?: 0)
    val parameters = player.trackSelectionParameters
    val pinnedHeight = parameters.minVideoHeight.takeIf { it in 1 until Int.MAX_VALUE } ?: 0
    val ceiling = parameters.maxVideoHeight.takeIf { it in 1 until Int.MAX_VALUE }
        ?: heightCap().takeIf { it != Int.MAX_VALUE }
        ?: 0
    val audio = player.audioFormat
    return HlsSelection(
        height = pinnedHeight,
        maxHeight = ceiling,
        audioLanguage = audio?.language ?: parameters.preferredAudioLanguages.firstOrNull(),
        audioName = audio?.label
    )
}

internal fun PlaybackSession.streamOptions(probe: CastMediaProxy.StreamProbe, selection: HlsSelection): CastStreamOptions {
    val audios = probe.audioRenditions.mapIndexed { index, rendition ->
        CastAudioOption(
            id = "${rendition.language.orEmpty()}|${rendition.name.orEmpty()}",
            label = audioLabel(rendition, index),
            name = rendition.name,
            language = rendition.language
        )
    }
    val chosen = HlsRenditionSelector.pickAudio(probe.audioRenditions, selection)
    return CastStreamOptions(
        qualities = probe.heights,
        selectedHeight = HlsRenditionSelector.resolveHeight(probe.heights, selection),
        audios = audios,
        selectedAudioId = chosen?.let { "${it.language.orEmpty()}|${it.name.orEmpty()}" }
            ?: audios.firstOrNull()?.id?.takeIf { audios.size == 1 }
    )
}

private fun PlaybackSession.audioLabel(rendition: HlsAudioRendition, index: Int): String {
    val name = rendition.name?.takeIf { it.any(Char::isLetter) }
    val language = rendition.language
        ?.let { Locale.forLanguageTag(it.replace('_', '-')).getDisplayLanguage(Locale.getDefault()) }
        ?.takeIf { it.isNotBlank() && !it.equals(rendition.language, ignoreCase = true) }
    return name ?: language ?: context.getString(R.string.track_number, index + 1)
}

@OptIn(UnstableApi::class)
internal fun PlaybackSession.buildCastItem(
    item: NowPlaying,
    headers: Map<String, String>,
    subtitles: List<SubtitleDto>,
    activeSubtitleId: String?,
    receiver: InetAddress?,
    selection: HlsSelection?
): CastBuild {
    val url = castProxy.mediaUrl(item.mediaUri, headers, receiver, selection)
        ?: throw IOException(context.getString(R.string.player_cast_same_wifi))
    val probe = castProxy.probe(item.mediaUri, headers, selection)
    val tracks = linkedMapOf<String, Long>()
    val configurations = subtitles.mapNotNull { subtitle ->
        val subtitleUrl = castProxy.subtitleUrl(subtitle.url, subtitle.headers.ifEmpty { headers }, receiver, subtitle.language)
            ?: return@mapNotNull null
        tracks[subtitle.id] = tracks.size + 1L
        MediaItem.SubtitleConfiguration.Builder(Uri.parse(subtitleUrl))
            .setMimeType("text/vtt")
            .setId(subtitle.id)
            .setLabel(subtitle.display ?: subtitle.language?.uppercase() ?: context.getString(R.string.player_subtitles))
            .setLanguage(subtitle.language)
            .setSelectionFlags(if (subtitle.id == activeSubtitleId) C.SELECTION_FLAG_DEFAULT else 0)
            .build()
    }
    val extras = Bundle().apply {
        putBoolean(CastMediaItemConverter.EXTRA_IS_EPISODE, !item.isMovie)
        probe.hlsVideoSegmentFormat?.let { putString(CastMediaItemConverter.EXTRA_HLS_VIDEO_FORMAT, it) }
        putString(SessionConstants.EXTRA_MEDIA_TYPE, item.mediaType)
        putInt(SessionConstants.EXTRA_TMDB_ID, item.tmdbId)
        putInt(SessionConstants.EXTRA_SEASON, item.season)
        putInt(SessionConstants.EXTRA_EPISODE, item.episode)
        putString(SessionConstants.EXTRA_SOURCE_URI, item.mediaUri)
        item.downloadId?.let { putString(SessionConstants.EXTRA_DOWNLOAD_ID, it) }
        putString(SessionConstants.EXTRA_TITLE, item.title)
        item.episodeTitle?.let { putString(SessionConstants.EXTRA_EPISODE_TITLE, it) }
        item.posterPath?.let { putString(SessionConstants.EXTRA_POSTER, it) }
        item.backdropPath?.let { putString(SessionConstants.EXTRA_BACKDROP, it) }
        item.stillPath?.let { putString(SessionConstants.EXTRA_STILL, it) }
        item.server?.let { s ->
            putString(SessionConstants.EXTRA_SERVER_ID, s.id)
            putString(SessionConstants.EXTRA_PROVIDER_ID, s.providerId)
            putString(SessionConstants.EXTRA_PROVIDER_NAME, s.providerName)
            putString(SessionConstants.EXTRA_SERVER_NAME, s.name)
            putString(SessionConstants.EXTRA_SERVER_QUALITY, s.quality.name)
        }
    }
    val artwork = (item.backdropPath ?: item.stillPath ?: item.posterPath)
        ?.let { Uri.parse("https://image.tmdb.org/t/p/w1280$it") }
    val metadata = MediaMetadata.Builder()
        .setTitle(item.title)
        .setDisplayTitle(item.title)
        .setArtist(item.subtitle.takeIf { it.isNotBlank() } ?: "Haze")
        .setSubtitle(item.subtitle.takeIf { it.isNotBlank() })
        .setAlbumTitle(item.title.takeUnless { item.isMovie } ?: "Haze")
        .setMediaType(if (item.isMovie) MediaMetadata.MEDIA_TYPE_MOVIE else MediaMetadata.MEDIA_TYPE_TV_SHOW)
        .setArtworkUri(artwork)
        .setExtras(extras)
        .build()
    val mediaItem = MediaItem.Builder()
        .setMediaId(item.key)
        .setUri(url)
        .setMimeType(probe.mimeType)
        .setMediaMetadata(metadata)
        .setSubtitleConfigurations(configurations)
        .build()
    return CastBuild(mediaItem, tracks, probe)
}

@OptIn(UnstableApi::class)
internal fun PlaybackSession.adoptRemoteItem() {
    val remote = castPlayer ?: return
    val mediaItem = remote.currentMediaItem ?: return
    val extras = mediaItem.mediaMetadata.extras ?: return
    val source = extras.getString(SessionConstants.EXTRA_SOURCE_URI) ?: return
    val serverId = extras.getString(SessionConstants.EXTRA_SERVER_ID)
    val server = if (serverId != null) {
        val qualityName = extras.getString(SessionConstants.EXTRA_SERVER_QUALITY)
        val quality = qualityName?.let { runCatching { StreamQuality.valueOf(it) }.getOrNull() } ?: StreamQuality.UNKNOWN
        VideoServer(
            id = serverId,
            name = extras.getString(SessionConstants.EXTRA_SERVER_NAME) ?: "Stream",
            url = source,
            providerId = extras.getString(SessionConstants.EXTRA_PROVIDER_ID) ?: "",
            providerName = extras.getString(SessionConstants.EXTRA_PROVIDER_NAME) ?: "",
            quality = quality
        )
    } else null
    val item = NowPlaying(
        mediaType = extras.getString(SessionConstants.EXTRA_MEDIA_TYPE) ?: return,
        tmdbId = extras.getInt(SessionConstants.EXTRA_TMDB_ID),
        season = extras.getInt(SessionConstants.EXTRA_SEASON, 1),
        episode = extras.getInt(SessionConstants.EXTRA_EPISODE, 1),
        downloadId = extras.getString(SessionConstants.EXTRA_DOWNLOAD_ID),
        mediaUri = source,
        title = extras.getString(SessionConstants.EXTRA_TITLE) ?: mediaItem.mediaMetadata.title?.toString().orEmpty(),
        episodeTitle = extras.getString(SessionConstants.EXTRA_EPISODE_TITLE),
        posterPath = extras.getString(SessionConstants.EXTRA_POSTER),
        backdropPath = extras.getString(SessionConstants.EXTRA_BACKDROP),
        stillPath = extras.getString(SessionConstants.EXTRA_STILL),
        next = null,
        server = server
    )
    castRequestedKey = item.key
    castRequestedUri = item.mediaUri
    _nowPlaying.value = item
    scope.launch(Dispatchers.IO) { castProxy.start() }
}

internal fun PlaybackSession.headersFor(item: NowPlaying): Map<String, String> =
    item.server?.headers?.takeIf { it.isNotEmpty() }
        ?: if (item.downloadId != null) downloadHeaders.headersFor(Uri.parse(item.mediaUri)) else emptyMap()

internal fun PlaybackSession.createCastListener(): Player.Listener = object : Player.Listener {
    override fun onIsPlayingChanged(isPlaying: Boolean) {
        if (!castConnected) return
        _isPlaying.value = isPlaying
        if (!isPlaying) recordProgress(force = true)
    }

    override fun onPlaybackStateChanged(playbackState: Int) {
        if (!castConnected) return
        when (playbackState) {
            Player.STATE_READY -> {
                _castLoading.value = false
                _castError.value = null
                if (!castTextStyleApplied) {
                    castTextStyleApplied = true
                    runCatching {
                        currentCastSession()?.remoteMediaClient?.setTextTrackStyle(TextTrackStyle.fromSystemSettings(context))
                    }
                }
            }
            Player.STATE_ENDED -> {
                _castLoading.value = false
                recordProgress(force = true, ended = true)
                if (_sleepTimer.value == SleepTimer.EndOfEpisode) {
                    endedBySleepTimer = true
                    setSleepTimer(null)
                }
            }
            else -> Unit
        }
    }

    override fun onPlayerError(error: PlaybackException) {
        if (!castConnected) return
        Log.w(SessionConstants.TAG, "Receiver error: ${error.errorCodeName} ${error.message}")
        _castLoading.value = false
        _castError.value = CastError(message = context.getString(R.string.player_tv_could_not_play), fromStream = true)
    }
}
