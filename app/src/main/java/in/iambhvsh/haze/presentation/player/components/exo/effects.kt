@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.player.components.exo

import android.app.Activity
import android.content.Context
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import `in`.iambhvsh.haze.data.remote.model.SubtitleDto
import `in`.iambhvsh.haze.data.settings.VideoGestureCustomization
import `in`.iambhvsh.haze.presentation.player.session.StreamConnection
import io.github.ivorisnoob.smoothmotion.media3.SmoothMotion
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.abs
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@Composable
internal fun PlayerEffects(
    state: PlayerState,
    exoPlayer: ExoPlayer,
    activity: Activity?,
    context: Context,
    haptics: HapticFeedback,
    videoUrl: String,
    title: String,
    subtitle: String,
    artworkUri: String?,
    mimeType: String?,
    requestHeaders: Map<String, String>,
    remoteSubtitles: List<SubtitleDto>,
    preferredAudioLanguage: String?,
    preferredSubtitleLanguage: String?,
    initialPositionMs: Long,
    initialPlaybackSpeed: Float,
    resumedFromMs: Long?,
    isFullscreen: Boolean,
    dpadControls: Boolean,
    connection: StreamConnection,
    keepPlayingInBackground: Boolean,
    smoothMotion: SmoothMotion?,
    videoGestures: VideoGestureCustomization,
    longPressTimeoutMs: Long,
    autoQualityLabel: String,
    externalSourceLabel: String,
    applyRequestHeaders: (headers: Map<String, String>, streamUrl: String) -> Unit,
    loadSubtitleText: suspend (url: String, headers: Map<String, String>, language: String?) -> String,
    onPositionChanged: (Long) -> Unit,
    onProgressChanged: (positionMs: Long, durationMs: Long) -> Unit,
    onPlaybackEnded: () -> Unit,
    onIsPlayingChanged: (Boolean) -> Unit,
    onPlaybackError: (PlaybackException?) -> Unit,
    onPlaybackReady: () -> Unit
) {
    LaunchedEffect(preferredAudioLanguage) {
        val appLanguage = Locale.getDefault().language.takeIf { it.isNotBlank() }
        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
            .buildUpon()
            .setPreferredAudioLanguage(preferredAudioLanguage ?: appLanguage)
            .build()
    }
    LaunchedEffect(isFullscreen) { if (!isFullscreen) state.showEpisodeStrip = false }

    val stalled = state.isBuffering && connection == StreamConnection.FINE
    LaunchedEffect(videoUrl, stalled, state.selectedQuality) {
        if (stalled) {
            delay(SLOW_CONNECTION_MS.milliseconds)
            if (exoPlayer.playWhenReady) state.offerLighter = true
        } else if (state.offerLighter) {
            delay(LIGHTER_OFFER_LINGER_MS.milliseconds)
            state.offerLighter = false
        }
    }

    LaunchedEffect(state.playPauseFeedback) {
        if (state.playPauseFeedback > 0) {
            state.showPlayPauseFeedback = true
            delay(600.milliseconds)
            state.showPlayPauseFeedback = false
        }
    }

    LaunchedEffect(state.zoomToFill, state.videoAspect, state.surfaceWidth, state.surfaceHeight) {
        if (state.zoomToFill) {
            when {
                state.videoAspect == null || state.surfaceWidth <= 0 -> Unit
                state.canZoomToFill() -> {
                    if (state.videoScale != VideoScale.ZOOM) state.changeVideoScale(VideoScale.ZOOM)
                }
                state.videoScale == VideoScale.ZOOM -> state.changeVideoScale(VideoScale.FIT, announce = false)
                else -> state.zoomToFill = false
            }
        } else if (state.videoScale == VideoScale.ZOOM) {
            state.changeVideoScale(VideoScale.FIT)
        }
    }

    LaunchedEffect(state.lockedPillSequence) {
        if (state.lockedPillSequence > 0) {
            delay(SCREEN_LOCK_PILL_MS.milliseconds)
            state.showLockedPill = false
        }
    }

    LaunchedEffect(resumedFromMs) {
        state.showResumeChip = resumedFromMs != null
    }
    LaunchedEffect(state.showResumeChip, state.isPlaying, state.isBuffering) {
        if (state.showResumeChip && state.isPlaying && !state.isBuffering) {
            delay(RESUME_CHIP_VISIBLE_MS.milliseconds)
            state.showResumeChip = false
        }
    }

    LaunchedEffect(state.scaleFeedbackSequence) {
        if (state.scaleFeedbackSequence > 0) {
            delay(900.milliseconds)
            state.showScaleFeedback = false
        }
    }

    val currentGestures by rememberUpdatedState(videoGestures)
    LaunchedEffect(state.boostPending, longPressTimeoutMs) {
        if (state.boostPending) {
            delay((SPEED_BOOST_HOLD_MS - longPressTimeoutMs).coerceAtLeast(0L).milliseconds)
            if (state.boostPending) state.startSpeedBoost(exoPlayer, currentGestures, haptics)
        }
    }

    LaunchedEffect(state.seekFeedbackSequence) {
        if (state.seekFeedbackSequence > 0) {
            delay(1.seconds)
            state.seekFeedbackDirection = 0
        }
    }

    LaunchedEffect(smoothMotion) {
        smoothMotion?.videoAspectRatio?.collect { state.videoAspect = it }
    }

    PlayerSubtitleEffects(
        state = state,
        exoPlayer = exoPlayer,
        context = context,
        videoUrl = videoUrl,
        requestHeaders = requestHeaders,
        remoteSubtitles = remoteSubtitles,
        preferredSubtitleLanguage = preferredSubtitleLanguage,
        autoQualityLabel = autoQualityLabel,
        externalSourceLabel = externalSourceLabel,
        loadSubtitleText = loadSubtitleText
    )

    val mediaMetadata = rememberPlayerMediaMetadata(title, subtitle, artworkUri)
    PlayerSourceEffect(
        exoPlayer = exoPlayer,
        videoUrl = videoUrl,
        mimeType = mimeType,
        mediaMetadata = mediaMetadata,
        remoteSubtitles = remoteSubtitles,
        requestHeaders = requestHeaders,
        initialPositionMs = initialPositionMs,
        applyRequestHeaders = applyRequestHeaders,
        onBufferingStart = { state.isBuffering = true }
    )

    LaunchedEffect(exoPlayer, initialPlaybackSpeed) {
        state.playbackSpeed = initialPlaybackSpeed
        exoPlayer.setPlaybackParameters(exoPlayer.playbackParameters.withSpeed(initialPlaybackSpeed))
    }

    val latestPositionChanged by rememberUpdatedState(onPositionChanged)
    val latestProgressChanged by rememberUpdatedState(onProgressChanged)
    val latestIsPlayingChanged by rememberUpdatedState(onIsPlayingChanged)

    LaunchedEffect(exoPlayer) {
        var lastReportedPosition = initialPositionMs
        while (true) {
            state.currentTime = exoPlayer.currentPosition
            state.totalTime = exoPlayer.duration.coerceAtLeast(0L)
            state.bufferPercentage = exoPlayer.bufferedPercentage
            if (abs(state.currentTime - lastReportedPosition) >= 1_000L) {
                latestPositionChanged(state.currentTime)
                latestProgressChanged(state.currentTime, state.totalTime)
                lastReportedPosition = state.currentTime
            }
            if (exoPlayer.isPlaying || !exoPlayer.playWhenReady || exoPlayer.playbackState == Player.STATE_IDLE || exoPlayer.playbackState == Player.STATE_ENDED) {
                if (state.isBuffering) state.isBuffering = false
            }
            delay(200.milliseconds)
        }
    }

    LaunchedEffect(state.areControlsVisible, state.isPlaying, videoGestures.controlsHideSeconds, state.controlsInteraction, state.chromeInteraction) {
        if (state.areControlsVisible && state.isPlaying && !state.chromeInteraction) {
            delay(if (dpadControls) 6.seconds else videoGestures.controlsHideSeconds.seconds)
            state.areControlsVisible = false
        }
    }

    LaunchedEffect(state.gestureOverlayTimeout) {
        if (state.gestureOverlayTimeout > 0) {
            delay(2.seconds)
            state.showBrightnessOverlay = false
            state.showVolumeOverlay = false
            state.gestureOverlayTimeout = 0
        }
    }

    PlayerLifecycleEffects(
        activity = activity,
        exoPlayer = exoPlayer,
        isPlaying = state.isPlaying,
        keepPlayingInBackground = keepPlayingInBackground,
        onProgressChanged = onProgressChanged
    )

    PlayerListenerEffect(
        exoPlayer = exoPlayer,
        smoothMotion = smoothMotion,
        onIsBufferingChanged = { state.isBuffering = it },
        onTotalTimeChanged = { state.totalTime = it },
        onIsPlayingChanged = { playing ->
            state.isPlaying = playing
            latestIsPlayingChanged(playing)
        },
        onShowControls = { state.areControlsVisible = true },
        onTracksChanged = { tracks ->
            state.parseTracksFromPlayer(exoPlayer, tracks, remoteSubtitles, preferredSubtitleLanguage, context, autoQualityLabel, externalSourceLabel)
        },
        onActiveVideoHeightChanged = { state.activeVideoHeight = it },
        onVideoAspectChanged = { state.videoAspect = it },
        onCueTextChanged = { text ->
            val activeSubtitle = state.selectedSubtitle
            state.currentSubtitleText = if (activeSubtitle == null || activeSubtitle.isDisabled) "" else text
        },
        onPositionChanged = onPositionChanged,
        onProgressChanged = onProgressChanged,
        onPlaybackEnded = onPlaybackEnded,
        onPlaybackError = onPlaybackError,
        onPlaybackReady = onPlaybackReady
    )
}
