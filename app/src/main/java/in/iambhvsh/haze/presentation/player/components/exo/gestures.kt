package `in`.iambhvsh.haze.presentation.player.components.exo

import android.app.Activity
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.input.pointer.pointerInput
import androidx.media3.exoplayer.ExoPlayer
import `in`.iambhvsh.haze.data.settings.VideoGestureCustomization

internal class PlayerGestureHandlers(
    val isLocked: () -> Boolean,
    val dpadControls: () -> Boolean,
    val isFullscreen: () -> Boolean,
    val hasEpisodes: () -> Boolean,
    val areControlsVisible: () -> Boolean,
    val setControlsVisible: (Boolean) -> Unit,
    val seekFeedbackDirection: () -> Int,
    val setSeekTouch: (Offset?) -> Unit,
    val onSeekStep: (Int) -> Unit,
    val onPlayPauseFeedback: () -> Unit,
    val gestures: () -> VideoGestureCustomization,
    val playbackSpeed: () -> Float,
    val isSpeedBoosted: () -> Boolean,
    val setSpeedBoosted: (Boolean) -> Unit,
    val boostPending: () -> Boolean,
    val setBoostPending: (Boolean) -> Unit,
    val boostSpeed: () -> Float,
    val setBoostSpeed: (Float) -> Unit,
    val boostResidue: () -> Float,
    val setBoostResidue: (Float) -> Unit,
    val startSpeedBoost: () -> Unit,
    val revealUnlockButton: () -> Unit,
    val onCancelReturnJob: () -> Unit,
    val verticalMode: () -> VerticalSwipe,
    val setVerticalMode: (VerticalSwipe) -> Unit,
    val verticalTravel: () -> Float,
    val setVerticalTravel: (Float) -> Unit,
    val releaseVerticalSwipe: () -> Unit,
    val onFullscreenToggle: () -> Unit,
    val onMinimize: () -> Unit,
    val onOpenEpisodeStrip: () -> Unit,
    val brightness: () -> Float,
    val setBrightness: (Float) -> Unit,
    val volume: () -> Float,
    val setVolume: (Float) -> Unit,
    val setLevelAtEnd: (Boolean) -> Unit,
    val levelSwipeHaptics: (before: Float, after: Float) -> Unit,
    val setShowBrightnessOverlay: (Boolean) -> Unit,
    val setShowVolumeOverlay: (Boolean) -> Unit,
    val setGestureOverlayTimeout: (Long) -> Unit,
    val isScrubbing: () -> Boolean,
    val setScrubbing: (Boolean) -> Unit,
    val scrubStartMs: () -> Long,
    val setScrubStartMs: (Long) -> Unit,
    val scrubTargetMs: () -> Long,
    val setScrubTargetMs: (Long) -> Unit,
    val rawScrubPosition: () -> Long,
    val setRawScrubPosition: (Long) -> Unit,
    val setCurrentTime: (Long) -> Unit,
    val hideResumeChip: () -> Unit,
    val setPinchPreview: (Float) -> Unit,
    val videoScale: () -> VideoScale,
    val videoAspect: () -> Float?,
    val changeVideoScale: (VideoScale) -> Unit
)

internal fun Modifier.playerGestures(
    exoPlayer: ExoPlayer,
    panelOpen: Boolean,
    activity: Activity?,
    haptics: HapticFeedback,
    handlers: PlayerGestureHandlers
): Modifier = this
    .playerTapGestures(exoPlayer, panelOpen, handlers)
    .playerVerticalGestures(exoPlayer, panelOpen, activity, handlers)
    .playerHorizontalGestures(exoPlayer, panelOpen, haptics, handlers)
    // Last so it sees events first; a second finger cancels the detectors above.
    .playerPinchGestures(exoPlayer, panelOpen, haptics, handlers)

private fun Modifier.playerTapGestures(
    exoPlayer: ExoPlayer,
    panelOpen: Boolean,
    handlers: PlayerGestureHandlers
): Modifier = this.pointerInput(exoPlayer, panelOpen) {
    if (panelOpen) return@pointerInput
    detectTapGestures(
        onPress = {
            tryAwaitRelease()
            handlers.setBoostPending(false)
            if (handlers.isSpeedBoosted()) {
                handlers.setSpeedBoosted(false)
                handlers.setBoostResidue(0f)
                exoPlayer.setPlaybackParameters(exoPlayer.playbackParameters.withSpeed(handlers.playbackSpeed()))
            }
        },
        onTap = { offset ->
            val direction = tapZone(offset.x, size.width)
            when {
                handlers.isLocked() -> handlers.revealUnlockButton()
                !handlers.areControlsVisible() && direction != 0 && handlers.seekFeedbackDirection() == direction -> {
                    handlers.setSeekTouch(offset)
                    handlers.onSeekStep(direction)
                }
                else -> handlers.setControlsVisible(!handlers.areControlsVisible())
            }
        },
        onDoubleTap = { offset ->
            val direction = tapZone(offset.x, size.width)
            when {
                handlers.isLocked() -> handlers.revealUnlockButton()
                direction == 0 -> {
                    if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                    handlers.onPlayPauseFeedback()
                }
                else -> {
                    handlers.setSeekTouch(offset)
                    handlers.onSeekStep(direction)
                }
            }
        },
        onLongPress = {
            // Boost waits for its own longer hold window; onPress release cancels it if let go early.
            if (!handlers.isLocked() && handlers.gestures().holdToSpeedUp && exoPlayer.isPlaying) {
                handlers.setBoostPending(true)
            }
        }
    )
}
