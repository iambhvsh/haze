package `in`.iambhvsh.haze.presentation.player.session

import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.datasource.TransferListener
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.exoplayer.util.EventLogger
import `in`.iambhvsh.haze.BuildConfig
import `in`.iambhvsh.haze.data.streaming.BROWSER_USER_AGENT
import `in`.iambhvsh.haze.data.streaming.ImagePrefixStrippingDataSource
import `in`.iambhvsh.haze.data.streaming.MatroskaSeekExtractorsFactory
import io.github.ivorisnoob.smoothmotion.media3.SmoothMotion
import io.github.ivorisnoob.smoothmotion.media3.SmoothMotionConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

@OptIn(UnstableApi::class)
internal fun PlaybackSession.replacePlayer() {
    val old = localPlayer ?: return
    cancelReconnect()

    val items = (0 until old.mediaItemCount).map(old::getMediaItemAt)
    val index = old.currentMediaItemIndex
    val position = old.currentPosition.coerceAtLeast(0L)
    val playWhenReady = old.playWhenReady
    val trackParameters = old.trackSelectionParameters
    val playbackParameters = old.playbackParameters
    val volume = old.volume
    val repeatMode = old.repeatMode
    val seekParameters = old.seekParameters
    // Freeze the outgoing decoder while its view detaches.
    old.pause()
    old.stop()

    val oldSmoothMotion = smoothMotion
    setSmoothMotion(null)
    localPlayer = null
    localPlayerCreated = false
    val fresh = player // builds the new one and hands it to the media session
    fresh.trackSelectionParameters = trackParameters
    fresh.playbackParameters = playbackParameters
    fresh.volume = volume
    fresh.repeatMode = repeatMode
    fresh.setSeekParameters(seekParameters)
    if (items.isNotEmpty()) {
        fresh.setMediaItems(items, index, position)
        fresh.playWhenReady = playWhenReady
        fresh.prepare()
    } else {
        fresh.playWhenReady = playWhenReady
    }
    _playerGeneration.value++

    scope.launch {
        delay(SessionConstants.OLD_PLAYER_RELEASE_DELAY_MS.milliseconds)
        // One SmoothMotion per player, released before its player.
        oldSmoothMotion?.release()
        old.release()
    }
}

@OptIn(UnstableApi::class)
private fun PlaybackSession.codecPreferences() = DefaultTrackSelector.Parameters.Builder()
    .setPreferredTextLanguage("en")
    .setSelectUndeterminedTextLanguage(true)
    // No HEVC decoder: prefer H.264 variants so a source never picks an unplayable track.
    .apply { if (!deviceDecoders.supportsHevc) setPreferredVideoMimeType(MimeTypes.VIDEO_H264) }
    // Start inside the cap straight away, not only after a network or settings change.
    .apply { heightCap().takeIf { it != Int.MAX_VALUE }?.let { setMaxVideoSize(Int.MAX_VALUE, it) } }
    .build()

@OptIn(UnstableApi::class)
internal fun PlaybackSession.updateOutput(player: ExoPlayer, hdr: Boolean) {
    val media = player.currentMediaItem ?: return
    // Let the track event finish before detaching its renderer or changing session ownership.
    scope.launch(Dispatchers.Main) {
        if (player !== localPlayer || player.currentMediaItem !== media || castConnected || _nativeHdr.value == hdr) {
            return@launch
        }
        _nativeHdr.value = hdr
        val needsEffects = !hdr && supportsInterpolation && appSettingsStore.current.smoothMotionEnabled
        if (shaderStageInstalled != needsEffects) replacePlayer()
    }
}

@OptIn(UnstableApi::class)
internal fun PlaybackSession.buildPlayer(): ExoPlayer {
    val http = DefaultHttpDataSource.Factory()
        .setUserAgent(BROWSER_USER_AGENT)
        .setAllowCrossProtocolRedirects(true)
    val network = DataSource.Factory {
        http.createDataSource().apply {
            addTransferListener(object : TransferListener {
                override fun onTransferInitializing(source: DataSource, dataSpec: DataSpec, isNetwork: Boolean) = Unit
                override fun onTransferStart(source: DataSource, dataSpec: DataSpec, isNetwork: Boolean) = Unit
                override fun onTransferEnd(source: DataSource, dataSpec: DataSpec, isNetwork: Boolean) = Unit

                override fun onBytesTransferred(
                    source: DataSource, dataSpec: DataSpec, isNetwork: Boolean, bytesTransferred: Int
                ) {
                    if (isNetwork) streamDataGuard.addBytesLoaded(bytesTransferred.toLong())
                }
            })
        }
    }
    // Disk cache for fetched media bytes so seeks and reopens avoid refetching.
    val playbackHttp = streamCache.wrap(network)
    val upstream = ResolvingDataSource.Factory(DefaultDataSource.Factory(context, playbackHttp)) { spec ->
        // Snapshot once so headers and site stay paired.
        val headers = requestHeaders
        spec.withAdditionalHeaders(headers.forUri(spec.uri))
    }
    // Offline downloads live in this cache.
    val dataSource = CacheDataSource.Factory()
        .setCache(cache)
        .setUpstreamDataSourceFactory(upstream)
        .setCacheWriteDataSinkFactory(null)
        .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
    val strippingFactory = ImagePrefixStrippingDataSource.Factory(dataSource)
    val trackSelector = DefaultTrackSelector(context).apply {
        parameters = codecPreferences()
    }
    val basePlayer = ExoPlayer.Builder(context)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                .build(),
            true
        )
        .setHandleAudioBecomingNoisy(true)
        .setWakeMode(C.WAKE_MODE_NETWORK)
        .setMediaSourceFactory(
            DefaultMediaSourceFactory(
                strippingFactory,
                MatroskaSeekExtractorsFactory(strippingFactory)
            )
        )
        .setTrackSelector(trackSelector)
        .build()
    // Only install Smooth Motion when enabled; otherwise keep direct hardware surface rendering.
    shaderStageInstalled = !_nativeHdr.value && supportsInterpolation && appSettingsStore.current.smoothMotionEnabled
    setSmoothMotion(
        if (!shaderStageInstalled) null else SmoothMotion.install(
            basePlayer,
            context,
            SmoothMotionConfig(
                enabled = appSettingsStore.current.smoothMotionEnabled,
                maxFps = appSettingsStore.current.smoothMotionMaxFps
            )
        )
    )
    volumeBooster.setBoostPercentage(appSettingsStore.current.volumeBoostPercent)
    volumeBooster.attachSession(basePlayer.audioSessionId)
    return basePlayer.apply {
        playWhenReady = true
        applyNetworkConstraints()
        if (BuildConfig.DEBUG) addAnalyticsListener(EventLogger())
        attachPlayerListeners(basePlayer)
    }
}
