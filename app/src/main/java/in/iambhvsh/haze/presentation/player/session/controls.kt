@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package `in`.iambhvsh.haze.presentation.player.session

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.UnstableApi
import `in`.iambhvsh.haze.data.streaming.isRemoteMediaUrl
import `in`.iambhvsh.haze.domain.model.VideoServer

@OptIn(UnstableApi::class)
internal fun PlaybackSession.applyNetworkConstraintsImpl() {
    if (!localPlayerCreated) return
    val cap = heightCap()
    player.trackSelectionParameters = player.trackSelectionParameters
        .buildUpon()
        .setMaxVideoSize(Int.MAX_VALUE, if (cap > 0) cap else Int.MAX_VALUE)
        .build()
}

internal fun PlaybackSession.heightCapImpl(): Int {
    val always = appSettingsStore.current.streamMaxHeight
    val metered = if (streamDataGuard.meteredNow) appSettingsStore.current.meteredMaxHeight else 0
    return listOf(always, metered).filter { it > 0 }.minOrNull() ?: Int.MAX_VALUE
}

@OptIn(UnstableApi::class)
internal fun PlaybackSession.playFromSearchImpl(item: NowPlaying, server: VideoServer): Boolean {
    if (!server.url.isRemoteMediaUrl()) return false
    val playing = item.copy(mediaUri = server.url, server = server)
    if (castConnected) {
        update(playing)
        return true
    }
    setRequestHeaders(server.headers, server.url)
    val artwork = (item.stillPath ?: item.backdropPath ?: item.posterPath)?.let { "https://image.tmdb.org/t/p/w780$it" }
    val mediaItem = MediaItem.Builder()
        .setUri(server.url)
        .setMimeType(server.mimeType)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(item.title)
                .setDisplayTitle(item.title)
                .setArtist(item.subtitle.takeIf { it.isNotBlank() } ?: "Haze")
                .setSubtitle(item.subtitle.takeIf { it.isNotBlank() })
                .setAlbumTitle("Haze")
                .setMediaType(if (item.isMovie) MediaMetadata.MEDIA_TYPE_MOVIE else MediaMetadata.MEDIA_TYPE_TV_SHOW)
                .setArtworkUri(artwork?.let(Uri::parse))
                .build()
        )
        .build()
    val local = player
    local.setMediaItem(mediaItem, item.startPositionMs.coerceAtLeast(0L))
    local.prepare()
    local.play()
    update(playing)
    return true
}

@OptIn(UnstableApi::class)
internal fun PlaybackSession.stopImpl(keepSleepTimer: Boolean) {
    cancelReconnect()
    if (!keepSleepTimer) setSleepTimer(null)
    recordProgress(force = true)
    if (castConnected) {
        castLoadJob?.cancel()
        castPlayer?.stop()
        castPlayer?.clearMediaItems()
        castRequestedKey = null
        castRequestedUri = null
        castLoadedTracks = emptyMap()
        _castSubtitles.value = CastSubtitles()
        _castStreamOptions.value = CastStreamOptions()
        _castLoading.value = false
        _castError.value = null
    }
    if (localPlayerCreated) {
        player.stop()
        player.clearMediaItems()
    }
    volumeBooster.release()
    _nowPlaying.value = null
    requestHeaders = StreamRequestHeaders.NONE
    if (_nativeHdr.value) {
        _nativeHdr.value = false
        if (supportsInterpolation && appSettingsStore.current.smoothMotionEnabled) replacePlayer()
    }
}

@OptIn(UnstableApi::class)
internal fun PlaybackSession.setSessionHeightCapImpl(height: Int) {
    if (!localPlayerCreated) return
    player.trackSelectionParameters = player.trackSelectionParameters
        .buildUpon()
        .setMaxVideoSize(Int.MAX_VALUE, if (height > 0) height else Int.MAX_VALUE)
        .build()
}

internal fun PlaybackSession.currentPositionMsImpl(): Long = when {
    castConnected -> castPlayer?.currentPosition ?: lastCastPositionMs
    localPlayerCreated -> player.currentPosition
    else -> 0L
}

internal fun PlaybackSession.togglePlaybackImpl() {
    val active = activePlayer
    if (active.isPlaying || (castConnected && active.playWhenReady)) active.pause() else active.play()
}
