package `in`.iambhvsh.haze.presentation.player.session

import android.net.Uri
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.cast.RemoteCastPlayer
import androidx.media3.cast.SessionAvailabilityListener
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import com.google.android.gms.cast.framework.CastContext
import com.google.android.gms.cast.framework.CastSession
import com.google.android.gms.cast.framework.CastState
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.cast.CastMediaItemConverter
import `in`.iambhvsh.haze.data.cast.HlsSelection
import `in`.iambhvsh.haze.data.remote.model.SubtitleDto
import `in`.iambhvsh.haze.presentation.player.components.settings.SUBTITLES_OFF
import `in`.iambhvsh.haze.presentation.player.components.settings.sameLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(UnstableApi::class)
internal fun PlaybackSession.initCastImpl() {
    if (castInitAttempted) return
    castInitAttempted = true
    val cast = runCatching { CastContext.getSharedInstance(context) }
        .onFailure { Log.w(SessionConstants.TAG, "Cast unavailable: ${it.message}") }
        .getOrNull() ?: return
    castContext = cast
    val remote = RemoteCastPlayer.Builder(context)
        .setMediaItemConverter(CastMediaItemConverter(context))
        .build()
    remote.addListener(castListener)
    remote.setSessionAvailabilityListener(object : SessionAvailabilityListener {
        override fun onCastSessionAvailable() = onCastConnected()
        override fun onCastSessionUnavailable() = onCastDisconnected()
    })
    setCastPlayer(remote)
    cast.addCastStateListener { refreshCastStatus() }
    refreshCastStatus()
    if (remote.isCastSessionAvailable) onCastConnected()
}

internal fun PlaybackSession.stopCastingImpl() {
    runCatching { castContext?.sessionManager?.endCurrentSession(true) }
}

internal fun PlaybackSession.adjustCastVolumeImpl(up: Boolean): Boolean {
    if (!castConnected) return false
    val session = currentCastSession() ?: return false
    return runCatching {
        session.volume = (session.volume + if (up) SessionConstants.VOLUME_STEP else -SessionConstants.VOLUME_STEP).coerceIn(0.0, 1.0)
    }.isSuccess
}

internal fun PlaybackSession.setSubtitleCandidatesImpl(candidates: List<SubtitleDto>, preferredLanguage: String?) {
    val changed = candidates != subtitleCandidates || preferredLanguage != preferredSubtitleLanguage
    subtitleCandidates = candidates
    preferredSubtitleLanguage = preferredLanguage
    if (!changed) return
    updateCastSubtitleOptions()
    if (!castConnected || castRequestedKey == null) return
    val wanted = preferredLanguage?.takeUnless { it == SUBTITLES_OFF } ?: return
    if (_castSubtitles.value.activeId != null) return
    val match = candidates.firstOrNull { sameLanguage(it.language, wanted) } ?: return
    if (match.id !in castLoadedTracks) reloadOnCast(forcedSubtitleId = match.id)
}

internal fun PlaybackSession.selectCastSubtitleImpl(id: String?) {
    val client = currentCastSession()?.remoteMediaClient ?: return
    if (id == null) {
        client.setActiveMediaTracks(LongArray(0))
        _castSubtitles.value = _castSubtitles.value.copy(activeId = null)
        return
    }
    val trackId = castLoadedTracks[id]
    if (trackId != null) {
        client.setActiveMediaTracks(longArrayOf(trackId))
        _castSubtitles.value = _castSubtitles.value.copy(activeId = id)
    } else reloadOnCast(forcedSubtitleId = id)
}

internal fun PlaybackSession.retryCastImpl() = reloadOnCast(forcedSubtitleId = _castSubtitles.value.activeId)

internal fun PlaybackSession.selectCastQualityImpl(height: Int) {
    castSelection = castSelection.copy(height = height.coerceAtLeast(0), maxHeight = heightCap().takeIf { it != Int.MAX_VALUE } ?: 0)
    reloadOnCast(forcedSubtitleId = _castSubtitles.value.activeId)
}

internal fun PlaybackSession.selectCastAudioImpl(id: String) {
    val option = _castStreamOptions.value.audios.firstOrNull { it.id == id } ?: return
    castSelection = castSelection.copy(audioLanguage = option.language, audioName = option.name)
    reloadOnCast(forcedSubtitleId = _castSubtitles.value.activeId)
}

internal fun PlaybackSession.currentCastSession(): CastSession? =
    runCatching { castContext?.sessionManager?.currentCastSession }.getOrNull()

internal fun PlaybackSession.refreshCastStatus() {
    val cast = castContext ?: return
    val state = runCatching { cast.castState }.getOrDefault(CastState.NO_DEVICES_AVAILABLE)
    _castStatus.value = CastStatus(
        supported = true,
        devicesAvailable = state != CastState.NO_DEVICES_AVAILABLE,
        connecting = state == CastState.CONNECTING,
        deviceName = if (castConnected) currentCastSession()?.castDevice?.friendlyName ?: "TV" else null
    )
}

@OptIn(UnstableApi::class)
internal fun PlaybackSession.onCastConnected() {
    castConnected = true
    cancelReconnect()
    castTextStyleApplied = false
    _castError.value = null
    refreshCastStatus()
    val item = _nowPlaying.value
    if (item == null) {
        adoptRemoteItem()
        return
    }
    val position = if (localPlayerCreated) player.currentPosition else item.startPositionMs
    castSelection = localSelection()
    if (localPlayerCreated) {
        player.pause()
        player.stop()
    }
    val remoteItem = castPlayer?.currentMediaItem
    val sameStreamOnTv = remoteItem?.mediaId == item.key &&
        remoteItem.mediaMetadata.extras?.getString(SessionConstants.EXTRA_SOURCE_URI) == item.mediaUri
    if (sameStreamOnTv) {
        castRequestedKey = item.key
        castRequestedUri = item.mediaUri
        return
    }
    loadOnCast(item, position, forcedSubtitleId = null)
}

internal fun PlaybackSession.onCastDisconnected() {
    recordProgressAt(lastCastPositionMs, lastCastDurationMs)
    castConnected = false
    castLoadJob?.cancel()
    castRequestedKey = null
    castRequestedUri = null
    castLoadedTracks = emptyMap()
    _castSubtitles.value = CastSubtitles(activeId = null)
    _castStreamOptions.value = CastStreamOptions()
    castSelection = HlsSelection()
    _castLoading.value = false
    _castError.value = null
    refreshCastStatus()
    _isPlaying.value = false
    updateCastSubtitleOptions()

    val item = _nowPlaying.value ?: return
    val uri = Uri.parse(item.mediaUri)
    val local = player
    if (local.currentMediaItem?.localConfiguration?.uri != uri) {
        setRequestHeaders(headersFor(item), item.mediaUri)
        local.setMediaItem(MediaItem.fromUri(uri), lastCastPositionMs)
    } else local.seekTo(lastCastPositionMs)
    local.playWhenReady = false
    local.prepare()
}

internal fun PlaybackSession.syncCast() {
    val item = _nowPlaying.value ?: return
    if (item.key == castRequestedKey && item.mediaUri == castRequestedUri) return
    val start = if (item.key == castRequestedKey) currentPositionMs() else item.startPositionMs
    loadOnCast(item, start, forcedSubtitleId = null)
}

internal fun PlaybackSession.reloadOnCast(forcedSubtitleId: String?) {
    val item = _nowPlaying.value ?: return
    if (!castConnected) return
    loadOnCast(item, currentPositionMs(), forcedSubtitleId)
}

@OptIn(UnstableApi::class)
internal fun PlaybackSession.loadOnCast(item: NowPlaying, startPositionMs: Long, forcedSubtitleId: String?) {
    val remote = castPlayer ?: return
    castRequestedKey = item.key
    castRequestedUri = item.mediaUri
    castTextStyleApplied = false
    _castError.value = null
    _castLoading.value = true
    val headers = headersFor(item)
    val subtitles = pickCastSubtitles(forcedSubtitleId)
    val receiver = currentCastSession()?.castDevice?.inetAddress
    val selection = castSelection.takeIf { item.downloadId == null }
    castLoadJob?.cancel()
    castLoadJob = scope.launch {
        val built = withContext(Dispatchers.IO) {
            runCatching { buildCastItem(item, headers, subtitles.first, subtitles.second, receiver, selection) }
        }
        if (!castConnected || castRequestedKey != item.key) return@launch
        built.onSuccess { (mediaItem, tracks, probe) ->
            castLoadedTracks = tracks
            _castSubtitles.value = _castSubtitles.value.copy(activeId = subtitles.second?.takeIf { it in tracks })
            updateCastSubtitleOptions()
            _castStreamOptions.value = if (selection != null) streamOptions(probe, selection) else CastStreamOptions()
            remote.setMediaItem(mediaItem, startPositionMs.coerceAtLeast(0L))
            remote.playWhenReady = true
            remote.prepare()
        }.onFailure { error ->
            Log.w(SessionConstants.TAG, "Could not prepare the cast stream", error)
            _castLoading.value = false
            _castError.value = CastError(error.message ?: context.getString(R.string.player_could_not_send_tv), false)
        }
    }
}

internal fun PlaybackSession.updateCastSubtitleOptions() {
    val options = subtitleCandidates.distinctBy { it.url }.map { subtitle ->
        CastSubtitleOption(
            id = subtitle.id,
            label = subtitle.display ?: subtitle.language?.uppercase() ?: context.getString(R.string.player_subtitles),
            language = subtitle.language
        )
    }
    _castSubtitles.value = _castSubtitles.value.copy(options = options)
}
