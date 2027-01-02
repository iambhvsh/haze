package `in`.iambhvsh.haze.presentation.player.session

import androidx.annotation.OptIn
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.util.UnstableApi
import dagger.hilt.android.lifecycle.HiltViewModel
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.abs

@HiltViewModel
class MiniPlayerViewModel @Inject constructor(
    val session: PlaybackSession,
    val handoff: PlaybackHandoff
) : ViewModel()

@OptIn(UnstableApi::class)
@Composable
fun MiniPlayer(
    onExpand: (NowPlaying) -> Unit,
    modifier: Modifier = Modifier,
    /** False while the player page's flight video still covers this slot. */
    videoReady: Boolean = true,
    onLift: (Float) -> Unit = {},
    viewModel: MiniPlayerViewModel = hiltViewModel()
) {
    val session = viewModel.session
    val flight = LocalVideoFlight.current
    val nowPlaying by session.nowPlaying.collectAsState()
    val isPlaying by session.isPlaying.collectAsState()
    val castStatus by session.castStatus.collectAsState()
    val nativeHdr by session.nativeHdr.collectAsState()
    val generation by session.playerGeneration.collectAsState()
    val pending by viewModel.handoff.pending.collectAsState()
    val item = nowPlaying ?: run {
        pending?.let { PendingSearchCard(it, onOpen = { onExpand(it.item) }, onClose = viewModel.handoff::cancel, modifier = modifier) }
        return
    }

    var progress by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(item.mediaUri) {
        while (true) {
            val active = session.activePlayer
            val duration = active.duration
            progress = if (duration > 0) (active.currentPosition.toFloat() / duration).coerceIn(0f, 1f) else 0f
            delay(500)
        }
    }

    val reduceMotion = ExpressiveMotion.reducedMotion()
    val smoothedProgress by animateFloatAsState(
        progress,
        animationSpec = tween(if (reduceMotion || !isPlaying) 0 else 500, easing = LinearEasing),
        label = "Mini-player progress"
    )

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP &&
                !session.castStatus.value.isCasting &&
                !session.keepPlayingInBackground
            ) {
                session.player.pause()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val scope = rememberCoroutineScope()
    val position = remember(item.key) { Animatable(Offset.Zero, Offset.VectorConverter) }
    var dragPosition by remember(item.key) { mutableStateOf<Offset?>(null) }
    var settleJob by remember(item.key) { mutableStateOf<Job?>(null) }
    var transitionStarted by remember(item.key) { mutableStateOf(false) }
    var cardWidth by remember(item.key) { mutableIntStateOf(0) }
    val latestExpand by rememberUpdatedState(onExpand)
    val haptics = LocalHapticFeedback.current
    val returnSpring by rememberUpdatedState(ExpressiveMotion.spatialSpec<Offset>())
    val density = LocalDensity.current
    val expandDistance = with(density) { 44.dp.toPx() }
    val flingSpeed = with(density) { 900.dp.toPx() }

    val latestLift by rememberUpdatedState(onLift)
    LaunchedEffect(item.key) {
        snapshotFlow { (dragPosition ?: position.value).y }.collect { latestLift(if (reduceMotion) 0f else it.coerceAtMost(0f)) }
    }
    DisposableEffect(item.key) { onDispose { latestLift(0f) } }

    var lastOpenTapMs by remember(item.key) { mutableStateOf(0L) }

    fun settle(target: Offset, velocity: Offset = Offset.Zero, dismiss: Boolean = false) {
        settleJob?.cancel()
        val initialPosition = dragPosition ?: position.value
        transitionStarted = dismiss
        settleJob = scope.launch {
            position.snapTo(initialPosition)
            dragPosition = null
            position.animateTo(target, returnSpring, initialVelocity = velocity)
            if (dismiss && session.nowPlaying.value?.key == item.key) session.stop()
        }
    }

    fun openPlayer() {
        val now = android.os.SystemClock.uptimeMillis()
        if (transitionStarted || now - lastOpenTapMs < 400L) return
        lastOpenTapMs = now
        latestExpand(item)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .onSizeChanged { cardWidth = it.width }
            .miniPlayerDrag(
                key = item.key,
                expandDistance = expandDistance,
                flingSpeed = flingSpeed,
                haptics = haptics,
                isTransitionStarted = { transitionStarted },
                currentOffset = { dragPosition ?: position.value },
                onCancelSettle = { settleJob?.cancel() },
                onDragPosition = { dragPosition = it },
                onExpand = ::openPlayer,
                onSettle = ::settle
            )
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().clickable(
                onClickLabel = stringResource(R.string.mini_open_player),
                onClick = ::openPlayer
            ).graphicsLayer {
                val shift = dragPosition ?: position.value
                if (!reduceMotion) {
                    translationX = shift.x
                    alpha = 1f - (abs(shift.x) / size.width.coerceAtLeast(1f)).coerceIn(0f, 1f)
                }
            }
        ) {
            MiniPlayerContent(
                item = item,
                session = session,
                isPlaying = isPlaying,
                isCasting = castStatus.isCasting,
                deviceName = castStatus.deviceName,
                nativeHdr = nativeHdr,
                generation = generation,
                videoReady = videoReady,
                flight = flight,
                smoothedProgress = smoothedProgress,
                onTogglePlayback = session::togglePlayback,
                onDismiss = { if (!transitionStarted) settle(Offset(cardWidth.toFloat(), 0f), dismiss = true) }
            )
        }
    }
}
