@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.player.components.exo

import android.content.Context
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.exoplayer.ExoPlayer
import `in`.iambhvsh.haze.data.remote.model.SubtitleDto
import `in`.iambhvsh.haze.data.settings.VideoGestureCustomization
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import `in`.iambhvsh.haze.presentation.player.components.CaptionReplay
import `in`.iambhvsh.haze.presentation.player.components.settings.SubtitleLoadingState
import `in`.iambhvsh.haze.presentation.player.components.settings.SubtitleOption
import `in`.iambhvsh.haze.presentation.player.components.settings.sameLanguage

internal fun PlayerState.releaseVerticalSwipe(reduceMotion: Boolean) {
    val travel = verticalTravel * 0.33f
    if (verticalMode != VerticalSwipe.FULLSCREEN || reduceMotion || travel == 0f) {
        verticalMode = VerticalSwipe.NONE
        verticalTravel = 0f
        return
    }
    returnJob = gestureScope.launch {
        swipeReturn.snapTo(travel)
        returningSwipe = true
        verticalMode = VerticalSwipe.NONE
        verticalTravel = 0f
        swipeReturn.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
        returningSwipe = false
    }
}

internal fun PlayerState.levelSwipeHaptics(
    before: Float,
    after: Float,
    dpadControls: Boolean,
    haptics: HapticFeedback
) {
    if (dpadControls || after == before) return
    if (after <= 0f || after >= 1f) {
        if (!levelAtEnd) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        levelAtEnd = true
        return
    }
    val crossed = if (after > before) {
        floor(after * LEVEL_SWIPE_STEPS) != floor(before * LEVEL_SWIPE_STEPS)
    } else {
        ceil(after * LEVEL_SWIPE_STEPS) != ceil(before * LEVEL_SWIPE_STEPS)
    }
    if (crossed) {
        levelAtEnd = false
        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
    }
}

internal fun PlayerState.changeVideoScale(scale: VideoScale, announce: Boolean = true) {
    videoScale = scale
    zoomToFill = scale == VideoScale.ZOOM
    if (announce) {
        showScaleFeedback = true
        scaleFeedbackSequence++
    }
}

internal fun PlayerState.canZoomToFill(): Boolean {
    val video = videoAspect ?: return false
    if (surfaceWidth <= 0 || surfaceHeight <= 0) return false
    return isZoomToFillAvailable(video, surfaceWidth.toFloat() / surfaceHeight)
}

internal fun PlayerState.showSeekFeedback(direction: Int, seconds: Int) {
    seekStackSeconds = if (direction == seekFeedbackDirection) seekStackSeconds + seconds else seconds
    seekFeedbackDirection = direction
    seekFeedbackSequence++
}

internal fun PlayerState.seekStep(
    exoPlayer: ExoPlayer,
    direction: Int,
    seekStepSeconds: Int,
    haptics: HapticFeedback
) {
    val before = exoPlayer.currentPosition
    val proposed = (before + direction * seekStepSeconds * 1_000L).coerceAtLeast(0L)
    val target = exoPlayer.duration.takeIf { it > 0L }?.let { proposed.coerceAtMost(it) } ?: proposed
    if (target == before) {
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        return
    }
    exoPlayer.seekTo(target)
    currentTime = target
    val wholeSeconds = (abs(target - before) / 1_000L).toInt()
    if (wholeSeconds > 0) showSeekFeedback(direction, wholeSeconds)
}

internal fun PlayerState.startSpeedBoost(
    exoPlayer: ExoPlayer,
    gestures: VideoGestureCustomization,
    haptics: HapticFeedback
) {
    boostPending = false
    if (isSpeedBoosted) return
    boostSpeed = gestures.holdSpeed.coerceIn(BOOST_SPEED_MIN, BOOST_SPEED_MAX)
    boostResidue = 0f
    isSpeedBoosted = true
    areControlsVisible = false
    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
    exoPlayer.setPlaybackParameters(exoPlayer.playbackParameters.withSpeed(boostSpeed))
}

internal fun PlayerState.revealUnlockButton() {
    if (!showUnlockButton) unlockButtonSequence++
    showUnlockButton = true
}

internal fun PlayerState.unlockScreen() {
    isLocked = false
    showUnlockButton = false
    areControlsVisible = true
}

internal fun PlayerState.togglePlaybackWithFeedback(exoPlayer: ExoPlayer) {
    when {
        exoPlayer.isPlaying -> exoPlayer.pause()
        exoPlayer.playbackState == Player.STATE_BUFFERING && exoPlayer.playWhenReady -> {
            exoPlayer.pause()
            isBuffering = false
        }
        exoPlayer.playbackState == Player.STATE_IDLE -> {
            isBuffering = true
            exoPlayer.prepare()
            exoPlayer.play()
        }
        exoPlayer.playbackState == Player.STATE_ENDED -> {
            exoPlayer.seekTo(0L)
            currentTime = 0L
            exoPlayer.play()
        }
        else -> exoPlayer.play()
    }
    playPauseFeedback++
    areControlsVisible = true
}

internal fun PlayerState.parseTracksFromPlayer(
    exoPlayer: ExoPlayer,
    tracks: Tracks,
    remoteSubtitles: List<SubtitleDto>,
    preferredSubtitleLanguage: String?,
    context: Context,
    autoQualityLabel: String,
    externalSourceLabel: String
) {
    val parsed = parseExoPlayerTracks(tracks, remoteSubtitles, context, autoQualityLabel, externalSourceLabel)
    qualityOptions = parsed.qualities
    subtitleOptions = parsed.subtitles
    audioOptions = parsed.audios
    val subtitles = parsed.subtitles
    val audios = parsed.rawAudios

    if (selectedQuality == null) {
        selectedQuality = qualityOptions.firstOrNull()
    }

    if (!subtitleChoiceMade && captionReplay == null && preferredSubtitleLanguage == null && tracks.groups.isNotEmpty()) {
        val appLanguage = Locale.getDefault().language.takeIf { it.isNotBlank() } ?: "en"
        val hide = sameLanguage(audios.firstOrNull { it.isSelected }?.language, appLanguage)
        val matched = subtitles.firstOrNull { it.trackIndex != -1 && sameLanguage(it.language, appLanguage) }
            ?: subtitles.find { it.trackIndex != -1 && it.label == "English (Extracted)" }
        val current = exoPlayer.trackSelectionParameters
        val wanted = current.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, hide)
            .clearOverridesOfType(C.TRACK_TYPE_TEXT)
            .apply {
                if (!hide && matched != null) {
                    addOverride(TrackSelectionOverride(tracks.groups[matched.groupIndex].mediaTrackGroup, listOf(matched.trackIndex)))
                }
            }
            .build()
        if (wanted != current) exoPlayer.trackSelectionParameters = wanted
        selectedSubtitle = if (hide) null else matched ?: subtitles.firstOrNull {
            it.trackIndex != -1 && tracks.groups[it.groupIndex].isTrackSelected(it.trackIndex)
        }
        if (hide) {
            manualCues = emptyList()
            currentSubtitleText = ""
        }
    }
}

internal fun PlayerState.applySubtitle(exoPlayer: ExoPlayer, option: SubtitleOption?) {
    selectedSubtitle = option
    if (option == null || option.isDisabled) {
        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
            .buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            .clearOverridesOfType(C.TRACK_TYPE_TEXT)
            .build()
        manualCues = emptyList()
        currentSubtitleText = ""
    } else if (option.trackIndex != -1) {
        val tracks = exoPlayer.currentTracks
        if (option.groupIndex < tracks.groups.size) {
            val override = TrackSelectionOverride(
                tracks.groups[option.groupIndex].mediaTrackGroup,
                listOf(option.trackIndex)
            )
            exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                .buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                .addOverride(override)
                .build()
        }
    } else {
        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
            .buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            .clearOverridesOfType(C.TRACK_TYPE_TEXT)
            .build()
        currentSubtitleText = ""
    }
}

internal fun PlayerState.replayWithCaptions(
    exoPlayer: ExoPlayer,
    option: SubtitleOption,
    haptics: HapticFeedback
) {
    val now = exoPlayer.currentPosition
    val running = captionReplay
    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
    captionReplay = running ?: CaptionReplay(option, now + CaptionReplay.TAIL_MS)
    if (running == null) applySubtitle(exoPlayer, option)
    val from = (now - CaptionReplay.BACK_MS).coerceAtLeast(0L)
    exoPlayer.seekTo(from)
    currentTime = from
    exoPlayer.play()
    areControlsVisible = false
}

internal fun PlayerState.keepCaptions(exoPlayer: ExoPlayer) {
    captionReplay = null
    subtitleChoiceMade = true
    if (subtitleLoadingState == SubtitleLoadingState.LOADING) exoPlayer.play()
}
