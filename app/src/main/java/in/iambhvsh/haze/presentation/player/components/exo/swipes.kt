package `in`.iambhvsh.haze.presentation.player.components.exo

import android.app.Activity
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.media3.exoplayer.ExoPlayer
import kotlin.math.roundToInt
import `in`.iambhvsh.haze.presentation.player.components.DragAxis
import `in`.iambhvsh.haze.presentation.player.components.detectAxisDragGestures
import `in`.iambhvsh.haze.presentation.player.components.snapSeekPosition

internal fun Modifier.playerVerticalGestures(
    exoPlayer: ExoPlayer,
    panelOpen: Boolean,
    activity: Activity?,
    handlers: PlayerGestureHandlers
): Modifier = this.pointerInput(exoPlayer, panelOpen) {
    if (panelOpen) return@pointerInput
    detectAxisDragGestures(
        axis = DragAxis.VERTICAL,
        onDragStart = { offset ->
            handlers.onCancelReturnJob()
            handlers.setVerticalTravel(0f)
            val mode = when {
                handlers.isLocked() -> VerticalSwipe.NONE
                // Held finger controls speed boost; ignore vertical wobble.
                handlers.isSpeedBoosted() -> VerticalSwipe.NONE
                !handlers.isFullscreen() -> VerticalSwipe.FULLSCREEN
                offset.x < size.width / 3f && handlers.gestures().brightnessSwipe ->
                    VerticalSwipe.BRIGHTNESS
                offset.x > size.width * 2f / 3f && handlers.gestures().volumeSwipe ->
                    VerticalSwipe.VOLUME
                else -> VerticalSwipe.FULLSCREEN
            }
            handlers.setVerticalMode(mode)
            if (mode == VerticalSwipe.BRIGHTNESS) handlers.setBrightness(currentBrightness(activity))
            handlers.setLevelAtEnd(
                when (mode) {
                    VerticalSwipe.BRIGHTNESS -> handlers.brightness() <= 0f || handlers.brightness() >= 1f
                    VerticalSwipe.VOLUME -> handlers.volume() <= 0f || handlers.volume() >= 1f
                    else -> false
                }
            )
            if (handlers.isLocked()) handlers.revealUnlockButton()
        },
        onDragEnd = {
            if (handlers.verticalMode() == VerticalSwipe.FULLSCREEN) {
                val threshold = size.height * SWIPE_ACTION_FRACTION
                val travel = handlers.verticalTravel()
                when {
                    !handlers.isFullscreen() && travel < -threshold -> handlers.onFullscreenToggle()
                    !handlers.isFullscreen() && travel > threshold -> handlers.onMinimize()
                    handlers.isFullscreen() && travel > threshold -> handlers.onFullscreenToggle()
                    handlers.isFullscreen() && travel < -threshold && handlers.hasEpisodes() -> {
                        handlers.onOpenEpisodeStrip()
                        handlers.setControlsVisible(false)
                    }
                }
            }
            handlers.releaseVerticalSwipe()
            handlers.setShowBrightnessOverlay(false)
            handlers.setShowVolumeOverlay(false)
        },
        onDragCancel = {
            handlers.releaseVerticalSwipe()
            handlers.setShowBrightnessOverlay(false)
            handlers.setShowVolumeOverlay(false)
        },
        onDrag = { change, dragAmount ->
            change.consume()
            val delta = -dragAmount / size.height
            when (handlers.verticalMode()) {
                VerticalSwipe.NONE -> Unit
                VerticalSwipe.FULLSCREEN -> handlers.setVerticalTravel(handlers.verticalTravel() + dragAmount)
                VerticalSwipe.BRIGHTNESS -> {
                    val before = handlers.brightness()
                    val after = (before + delta).coerceIn(0f, 1f)
                    handlers.setBrightness(after)
                    handlers.levelSwipeHaptics(before, after)
                    handlers.setShowBrightnessOverlay(true)
                    handlers.setShowVolumeOverlay(false)
                    activity?.let { act ->
                        val params = act.window.attributes
                        params.screenBrightness = after
                        act.window.setAttributes(params)
                    }
                    handlers.setGestureOverlayTimeout(System.currentTimeMillis() + 2000)
                }
                VerticalSwipe.VOLUME -> {
                    val before = handlers.volume()
                    val after = (before + delta).coerceIn(0f, 1f)
                    handlers.setVolume(after)
                    exoPlayer.volume = after
                    handlers.levelSwipeHaptics(before, after)
                    handlers.setShowVolumeOverlay(true)
                    handlers.setShowBrightnessOverlay(false)
                    handlers.setGestureOverlayTimeout(System.currentTimeMillis() + 2000)
                }
            }
        }
    )
}

internal fun Modifier.playerHorizontalGestures(
    exoPlayer: ExoPlayer,
    panelOpen: Boolean,
    haptics: HapticFeedback,
    handlers: PlayerGestureHandlers
): Modifier = this.pointerInput(exoPlayer, panelOpen) {
    if (panelOpen) return@pointerInput
    detectAxisDragGestures(
        axis = DragAxis.HORIZONTAL,
        onDragStart = {
            if (handlers.isLocked()) {
                handlers.revealUnlockButton()
            } else if (handlers.isSpeedBoosted() || handlers.boostPending()) {
                // Sliding during the hold window starts speed boost immediately instead of scrubbing.
                if (handlers.boostPending()) handlers.startSpeedBoost()
                handlers.setBoostResidue(0f)
            } else if (exoPlayer.duration > 0) {
                val start = exoPlayer.currentPosition
                handlers.setScrubStartMs(start)
                handlers.setScrubTargetMs(start)
                handlers.setRawScrubPosition(start)
                handlers.setScrubbing(true)
                handlers.setControlsVisible(false)
                handlers.hideResumeChip()
            }
        },
        onDragEnd = {
            if (handlers.isScrubbing()) {
                val target = handlers.scrubTargetMs()
                exoPlayer.seekTo(target)
                handlers.setCurrentTime(target)
                handlers.setScrubbing(false)
            }
        },
        onDragCancel = { handlers.setScrubbing(false) },
        onDrag = { change, dragAmount ->
            change.consume()
            if (handlers.isSpeedBoosted()) {
                // Accumulate travel per step so small wobbles don't flip the rate.
                var residue = handlers.boostResidue() + dragAmount
                val stepTravel = BOOST_SPEED_STEP_TRAVEL.toPx()
                var steps = 0
                while (residue >= stepTravel) {
                    steps++
                    residue -= stepTravel
                }
                while (residue <= -stepTravel) {
                    steps--
                    residue += stepTravel
                }
                if (steps != 0) {
                    val currentSpeed = handlers.boostSpeed()
                    val stepped = (currentSpeed / BOOST_SPEED_STEP).roundToInt() + steps
                    val next = (stepped * BOOST_SPEED_STEP)
                        .coerceIn(BOOST_SPEED_MIN, BOOST_SPEED_MAX)
                    // Drop overflow at bounds so reversing responds immediately.
                    if (next <= BOOST_SPEED_MIN || next >= BOOST_SPEED_MAX) {
                        residue = 0f
                    }
                    if (next != currentSpeed) {
                        handlers.setBoostSpeed(next)
                        exoPlayer.setPlaybackParameters(
                            exoPlayer.playbackParameters.withSpeed(next)
                        )
                        haptics.performHapticFeedback(
                            if (next <= BOOST_SPEED_MIN || next >= BOOST_SPEED_MAX) {
                                HapticFeedbackType.LongPress
                            } else {
                                HapticFeedbackType.SegmentTick
                            }
                        )
                    }
                }
                handlers.setBoostResidue(residue)
            } else if (handlers.isScrubbing()) {
                val duration = exoPlayer.duration.coerceAtLeast(0L)
                val msPerPx = duration.coerceAtMost(SCRUB_FULL_WIDTH_MS).toFloat() / size.width
                val raw = (handlers.rawScrubPosition() + (dragAmount * msPerPx).toLong()).coerceIn(0L, duration)
                handlers.setRawScrubPosition(raw)
                val scrubStart = handlers.scrubStartMs()
                val target = snapSeekPosition(raw, scrubStart, duration)
                if (target == scrubStart && handlers.scrubTargetMs() != scrubStart) {
                    haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                }
                handlers.setScrubTargetMs(target)
            }
        }
    )
}
