@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.player.components.exo

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import androidx.media3.exoplayer.ExoPlayer
import `in`.iambhvsh.haze.data.subtitles.SubtitleCue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import `in`.iambhvsh.haze.presentation.player.components.CaptionReplay
import `in`.iambhvsh.haze.presentation.player.components.settings.AudioOption
import `in`.iambhvsh.haze.presentation.player.components.settings.PlayerSettingsPage
import `in`.iambhvsh.haze.presentation.player.components.settings.QualityOption
import `in`.iambhvsh.haze.presentation.player.components.settings.SubtitleLoadingState
import `in`.iambhvsh.haze.presentation.player.components.settings.SubtitleOption

internal class PlayerState(
    initialPlaybackSpeed: Float,
    initialVolume: Float,
    resumedFromMs: Long?,
    val gestureScope: CoroutineScope,
    val swipeReturn: Animatable<Float, AnimationVector1D>
) {
    // Player state
    var isPlaying by mutableStateOf(true)
    var isBuffering by mutableStateOf(true)
    var currentTime by mutableLongStateOf(0L)
    var totalTime by mutableLongStateOf(0L)
    var bufferPercentage by mutableIntStateOf(0)

    // UI state
    var areControlsVisible by mutableStateOf(true)
    var controlsInteraction by mutableIntStateOf(0)
    var showSettingsDialog by mutableStateOf(false)
    var showEpisodeStrip by mutableStateOf(false)
    val panelOpen: Boolean get() = showSettingsDialog || showEpisodeStrip
    var settingsInitialPage by mutableStateOf(PlayerSettingsPage.MAIN)

    // Settings state
    var playbackSpeed by mutableFloatStateOf(initialPlaybackSpeed)
    var qualityOptions by mutableStateOf<List<QualityOption>>(emptyList())
    var selectedQuality by mutableStateOf<QualityOption?>(null)
    var activeVideoHeight by mutableIntStateOf(0)
    var subtitleOptions by mutableStateOf<List<SubtitleOption>>(emptyList())
    var audioOptions by mutableStateOf<List<AudioOption>>(emptyList())
    var selectedSubtitle by mutableStateOf<SubtitleOption?>(null)
    var captionReplay by mutableStateOf<CaptionReplay?>(null)

    // Subtitle rendering state
    var currentSubtitleText by mutableStateOf("")
    var manualCues by mutableStateOf<List<SubtitleCue>>(emptyList())
    var subtitleLoadingState by mutableStateOf(SubtitleLoadingState.IDLE)
    var subtitleOffsetMs by mutableLongStateOf(0L)
    var subtitleChoiceMade by mutableStateOf(false)

    // Gesture & overlay state
    var brightness by mutableFloatStateOf(0.5f)
    var volume by mutableFloatStateOf(initialVolume)
    var showBrightnessOverlay by mutableStateOf(false)
    var showVolumeOverlay by mutableStateOf(false)
    var gestureOverlayTimeout by mutableLongStateOf(0L)
    var seekFeedbackDirection by mutableIntStateOf(0)
    var seekFeedbackSequence by mutableIntStateOf(0)
    var seekStackSeconds by mutableIntStateOf(0)
    var seekTouch by mutableStateOf<Offset?>(null)
    var videoScale by mutableStateOf(VideoScale.FIT)
    var isLocked by mutableStateOf(false)
    var showUnlockButton by mutableStateOf(false)
    var unlockButtonSequence by mutableIntStateOf(0)
    var isSpeedBoosted by mutableStateOf(false)
    var verticalMode by mutableStateOf(VerticalSwipe.NONE)
    var verticalTravel by mutableFloatStateOf(0f)
    var pinchPreview by mutableFloatStateOf(1f)
    var chromeInteraction by mutableStateOf(false)
    var touchHeaderHeight by mutableStateOf(0.dp)
    var touchFooterHeight by mutableStateOf(0.dp)
    var offerLighter by mutableStateOf(false)
    var returningSwipe by mutableStateOf(false)
    var returnJob: Job? = null
    var playPauseFeedback by mutableIntStateOf(0)
    var showPlayPauseFeedback by mutableStateOf(false)
    var isScrubbing by mutableStateOf(false)
    var scrubStartMs by mutableLongStateOf(0L)
    var scrubTargetMs by mutableLongStateOf(0L)
    var rawScrubPosition by mutableLongStateOf(0L)
    var scaleFeedbackSequence by mutableIntStateOf(0)
    var showScaleFeedback by mutableStateOf(false)
    var boostSpeed by mutableFloatStateOf(BOOST_SPEED_MIN)
    var boostResidue by mutableFloatStateOf(0f)
    var boostPending by mutableStateOf(false)
    var showLockedPill by mutableStateOf(false)
    var lockedPillSequence by mutableIntStateOf(0)
    var showResumeChip by mutableStateOf(resumedFromMs != null)
    var zoomToFill by mutableStateOf(false)
    var videoAspect by mutableStateOf<Float?>(null)
    var surfaceWidth by mutableIntStateOf(0)
    var surfaceHeight by mutableIntStateOf(0)
    var levelAtEnd by mutableStateOf(false)
    var manualSkipUsed by mutableStateOf(false)
}

@Composable
internal fun rememberPlayerState(
    exoPlayer: ExoPlayer,
    videoUrl: String,
    initialPlaybackSpeed: Float,
    resumedFromMs: Long?
): PlayerState {
    val gestureScope = rememberCoroutineScope()
    val swipeReturn = remember { Animatable(0f) }
    var savedScale by rememberSaveable { mutableStateOf(VideoScale.FIT) }
    var savedZoom by rememberSaveable(videoUrl) { mutableStateOf(false) }
    val state = remember {
        PlayerState(
            initialPlaybackSpeed = initialPlaybackSpeed,
            initialVolume = exoPlayer.volume,
            resumedFromMs = resumedFromMs,
            gestureScope = gestureScope,
            swipeReturn = swipeReturn
        ).apply {
            videoScale = savedScale
            zoomToFill = savedZoom
        }
    }
    LaunchedEffect(videoUrl) { state.zoomToFill = savedZoom }
    LaunchedEffect(state.videoScale) { savedScale = state.videoScale }
    LaunchedEffect(state.zoomToFill) { savedZoom = state.zoomToFill }
    return state
}

internal fun Context.findActivity(): Activity? {
    var ctx: Context = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return ctx as? Activity
}
