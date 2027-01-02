package `in`.iambhvsh.haze.presentation.player.session

import androidx.annotation.OptIn
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DecoderReuseEvaluation
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.analytics.AnalyticsListener
import `in`.iambhvsh.haze.data.playback.requiresHdrOutput
import `in`.iambhvsh.haze.data.playback.selectedVideoRanges
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

private fun PlaybackException.isIoError(): Boolean =
    errorCode in PlaybackException.ERROR_CODE_IO_UNSPECIFIED until PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED

private fun PlaybackException.isConnectionDrop(): Boolean = when (errorCode) {
    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
    PlaybackException.ERROR_CODE_TIMEOUT -> true
    else -> false
}

@OptIn(UnstableApi::class)
internal fun PlaybackSession.attachPlayerListeners(basePlayer: ExoPlayer) {
    basePlayer.addAnalyticsListener(object : AnalyticsListener {
        override fun onAudioSessionIdChanged(
            eventTime: AnalyticsListener.EventTime,
            audioSessionId: Int
        ) {
            if (basePlayer === localPlayer) volumeBooster.attachSession(audioSessionId)
        }

        override fun onVideoInputFormatChanged(
            eventTime: AnalyticsListener.EventTime,
            format: Format,
            decoderReuseEvaluation: DecoderReuseEvaluation?
        ) {
            if (eventTime.mediaPeriodId != eventTime.currentMediaPeriodId) return
            if (basePlayer.currentTracks.selectedVideoRanges().size > 1) {
                updateOutput(basePlayer, format.requiresHdrOutput())
            }
        }
    })
    basePlayer.addListener(object : Player.Listener {
        override fun onTracksChanged(tracks: Tracks) {
            tracks.selectedVideoRanges().singleOrNull()?.let { updateOutput(basePlayer, it) }
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (basePlayer !== localPlayer || castConnected) return
            _isPlaying.value = isPlaying
            if (!isPlaying) recordProgress(force = true)
            if (isPlaying) {
                streamHasPlayed = true
                reconnectAttempts = 0
                startPlaybackService()
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            if (basePlayer !== localPlayer) return
            streamCache.onNewItem()
            streamHasPlayed = false
            reconnectAttempts = 0
            cancelReconnect()
        }

        // Registered before the screen's listener so recovery state is set before failover runs.
        override fun onPlayerError(error: PlaybackException) {
            if (basePlayer !== localPlayer || castConnected) return
            val offline = !streamDataGuard.online.value
            val dropped = error.isConnectionDrop() || (offline && error.isIoError())
            // Discard cached bytes on non-network failures so retries don't replay corrupt data.
            if (!dropped) streamCache.discardCurrentItem()
            val failedKey = _nowPlaying.value?.key
            // Weak/captive networks get more retries before blaming the source.
            val attemptLimit = if (streamDataGuard.reachesInternet) {
                SessionConstants.MAX_RECONNECT_ATTEMPTS
            } else {
                SessionConstants.MAX_WEAK_RECONNECT_ATTEMPTS
            }
            if (!streamHasPlayed || !dropped || (!offline && reconnectAttempts >= attemptLimit)) {
                _connection.value = StreamConnection.FINE
                failedKey?.let(_playbackFailures::tryEmit)
                return
            }
            reconnectJob = scope.launch {
                if (!offline) {
                    reconnectAttempts++
                    _connection.value = StreamConnection.RECONNECTING
                    delay((SessionConstants.RECONNECT_STEP_MS * reconnectAttempts).coerceAtMost(SessionConstants.MAX_RECONNECT_WAIT_MS).milliseconds)
                }
                if (!streamDataGuard.online.value) {
                    _connection.value = StreamConnection.OFFLINE
                    streamDataGuard.online.first { it }
                    reconnectAttempts = 0
                    _connection.value = StreamConnection.RECONNECTING
                    delay(SessionConstants.NETWORK_SETTLE_MS.milliseconds)
                }
                if (basePlayer.playerError != null) basePlayer.prepare()
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (basePlayer !== localPlayer || castConnected) return
            if (playbackState == Player.STATE_READY) {
                _connection.value = StreamConnection.FINE
                volumeBooster.attachSession(basePlayer.audioSessionId)
            }
            if (playbackState == Player.STATE_ENDED) {
                recordProgress(force = true, ended = true)
                // Registered before the screen's listener so endedBySleepTimer is visible to it.
                if (_sleepTimer.value == SleepTimer.EndOfEpisode) {
                    endedBySleepTimer = true
                    setSleepTimer(null)
                }
            }
        }
    })
}
