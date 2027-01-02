@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package `in`.iambhvsh.haze.presentation.player.components.exo

import android.app.Activity
import android.util.Log
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.text.CueGroup
import androidx.media3.exoplayer.ExoPlayer
import io.github.ivorisnoob.smoothmotion.media3.SmoothMotion

@Composable
internal fun PlayerLifecycleEffects(
    activity: Activity?,
    exoPlayer: ExoPlayer,
    isPlaying: Boolean,
    keepPlayingInBackground: Boolean,
    onProgressChanged: (positionMs: Long, durationMs: Long) -> Unit
) {
    val latestProgressChanged by rememberUpdatedState(onProgressChanged)

    DisposableEffect(isPlaying) {
        val window = activity?.window
        if (isPlaying) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, exoPlayer, keepPlayingInBackground) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && !keepPlayingInBackground) {
                exoPlayer.pause()
                latestProgressChanged(
                    exoPlayer.currentPosition.coerceAtLeast(0L),
                    exoPlayer.duration.coerceAtLeast(0L)
                )
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
}

@Composable
internal fun PlayerListenerEffect(
    exoPlayer: ExoPlayer,
    smoothMotion: SmoothMotion?,
    onIsBufferingChanged: (Boolean) -> Unit,
    onTotalTimeChanged: (Long) -> Unit,
    onIsPlayingChanged: (Boolean) -> Unit,
    onShowControls: () -> Unit,
    onTracksChanged: (Tracks) -> Unit,
    onActiveVideoHeightChanged: (Int) -> Unit,
    onVideoAspectChanged: (Float) -> Unit,
    onCueTextChanged: (String) -> Unit,
    onPositionChanged: (Long) -> Unit,
    onProgressChanged: (positionMs: Long, durationMs: Long) -> Unit,
    onPlaybackEnded: () -> Unit,
    onPlaybackError: (PlaybackException?) -> Unit,
    onPlaybackReady: () -> Unit
) {
    val latestSmoothMotion by rememberUpdatedState(smoothMotion)
    val latestPositionChanged by rememberUpdatedState(onPositionChanged)
    val latestProgressChanged by rememberUpdatedState(onProgressChanged)
    val latestPlaybackEnded by rememberUpdatedState(onPlaybackEnded)
    val latestIsPlayingChanged by rememberUpdatedState(onIsPlayingChanged)
    val latestPlaybackError by rememberUpdatedState(onPlaybackError)
    val latestPlaybackReady by rememberUpdatedState(onPlaybackReady)

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    Player.STATE_BUFFERING -> {
                        // HLS can report buffering while audio still plays.
                        onIsBufferingChanged(!exoPlayer.isPlaying)
                    }
                    Player.STATE_READY -> {
                        onIsBufferingChanged(false)
                        onTotalTimeChanged(exoPlayer.duration)
                        latestPlaybackReady()
                    }
                    Player.STATE_ENDED -> {
                        latestIsPlayingChanged(false)
                        onIsBufferingChanged(false)
                        onShowControls()
                        latestProgressChanged(exoPlayer.duration, exoPlayer.duration)
                        latestPlaybackEnded()
                    }
                    Player.STATE_IDLE -> {
                        onIsBufferingChanged(false)
                    }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                Log.e("PlayerError", "ExoPlayer Error: ${error.message}", error)
                onIsBufferingChanged(false)
                latestPlaybackError(error)
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                latestIsPlayingChanged(playing)
                if (playing) {
                    onIsBufferingChanged(false)
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                onTracksChanged(tracks)
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                onActiveVideoHeightChanged(videoSize.height)
                // When SmoothMotion is active, its own reading owns the video aspect ratio.
                if (videoSize.height > 0 && latestSmoothMotion == null) {
                    onVideoAspectChanged(videoSize.width * videoSize.pixelWidthHeightRatio / videoSize.height)
                }
            }

            override fun onCues(cueGroup: CueGroup) {
                val text = cueGroup.cues.joinToString("\n") { cue ->
                    cue.text?.toString() ?: ""
                }.trim()
                if (cueGroup.cues.isNotEmpty()) {
                    Log.d("PlayerSubtitles", "onCues: ${cueGroup.cues.size} cues, first='${cueGroup.cues.first().text}'")
                }
                onCueTextChanged(text)
            }
        }
        exoPlayer.addListener(listener)
        // Emit current state immediately because no event fires for an already-playing session (also arms PiP).
        latestIsPlayingChanged(exoPlayer.isPlaying)
        if (exoPlayer.playbackState == Player.STATE_READY) onIsBufferingChanged(false)
        onTracksChanged(exoPlayer.currentTracks)
        onDispose {
            latestPositionChanged(exoPlayer.currentPosition.coerceAtLeast(0L))
            latestProgressChanged(
                exoPlayer.currentPosition.coerceAtLeast(0L),
                exoPlayer.duration.coerceAtLeast(0L)
            )
            exoPlayer.removeListener(listener)
        }
    }
}
