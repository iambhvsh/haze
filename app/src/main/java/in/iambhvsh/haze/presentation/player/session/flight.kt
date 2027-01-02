package `in`.iambhvsh.haze.presentation.player.session

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.neverEqualPolicy
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp

/**
 * Shared-element transition carrying the video from the player page into the mini-player dock.
 * The mini player takes over only after [landed] so the old frame covers it until the new view draws.
 */
@Stable
class VideoFlight internal constructor(internal val layer: GraphicsLayer) {
    private var source by mutableStateOf<State<Float>?>(null)

    var carries by mutableStateOf(false)
        internal set

    // True while on the player page, including during a held back gesture.
    internal var onPlayer by mutableStateOf(false)

    val progress: Float
        get() = FlightEasing.transform(((source?.value ?: 0f) / LANDS_AT).coerceIn(0f, 1f))

    val active: Boolean by derivedStateOf { carries && progress > 0f }

    var landed by mutableStateOf(false)
        internal set

    internal var liftsDock by mutableStateOf(false)

    // Rendered picture size inside the player, excluding letterbox bars.
    var pictureSize: () -> Size? = { null }

    // Never equal: the same coordinates object comes back with a new place in it.
    internal var slot by mutableStateOf<LayoutCoordinates?>(null, neverEqualPolicy())
    internal var video: LayoutCoordinates? = null
    internal var overlay: LayoutCoordinates? = null
    internal var dockFrame: LayoutCoordinates? = null
    internal var dock: LayoutCoordinates? = null

    internal fun follow(progress: State<Float>) {
        source = progress
    }

    internal fun leave(progress: State<Float>) {
        // The next episode's page may have taken over by now.
        if (source !== progress) return
        if (carries && !onPlayer) landed = true
        source = null
        liftsDock = false
        pictureSize = { null }
    }

    internal val dockDrop: Float
        get() = when {
            active -> 1f - progress
            onPlayer && liftsDock -> 1f
            else -> 0f
        }

    private fun destination(root: LayoutCoordinates): Rect? {
        val slot = slot?.takeIf { it.isAttached } ?: return null
        val frame = dockFrame?.takeIf { it.isAttached } ?: return null
        val dock = dock?.takeIf { it.isAttached } ?: return null
        return dock.localBoundingBoxOf(slot, clipBounds = false).translate(root.localPositionOf(frame, Offset.Zero))
    }

    internal fun draw(scope: DrawScope) = with(scope) {
        if (!active) return@with
        val root = overlay?.takeIf { it.isAttached } ?: return@with
        val from = video?.takeIf { it.isAttached }?.let { root.localBoundingBoxOf(it, clipBounds = false) } ?: return@with
        if (from.width <= 0f || from.height <= 0f) return@with
        // The dock needs a frame to be laid out; until then the video waits where it is.
        val to = destination(root) ?: from
        val at = progress
        val picture = pictureSize()?.takeIf { it.width > 0f && it.height > 0f } ?: from.size
        // Mini player crops to fill, so drop letterbox bars during the flight.
        val end = maxOf(
            maxOf(to.width / picture.width, to.height / picture.height),
            maxOf(to.width / from.width, to.height / from.height)
        )
        val zoom = if (to == from) 1f else lerp(1f, end, at)
        val shown = lerp(from, to, at)
        val window = Size(shown.width / zoom, shown.height / zoom)
        val corner = lerp(0f, MiniVideoCorner.toPx(), at) / zoom
        layer.apply {
            pivotOffset = Offset.Zero
            scaleX = zoom
            scaleY = zoom
            translationX = shown.center.x - from.width * zoom / 2f
            translationY = shown.center.y - from.height * zoom / 2f
            setRoundRectOutline(Offset((from.width - window.width) / 2f, (from.height - window.height) / 2f), window, corner)
            clip = true
        }
        drawLayer(layer)
    }

    internal companion object {
        // Remaining exit time lets the mini player draw its first frame underneath.
        const val FLIGHT_MS = 600
        const val LANDS_AT = 0.65f

        val FlightEasing = CubicBezierEasing(0.4f, 0f, 0.35f, 1f)
    }
}

internal val MiniVideoCorner: Dp = 24.dp

/** Null where there is no dock (e.g. TV). */
val LocalVideoFlight = staticCompositionLocalOf<VideoFlight?> { null }

@Composable
fun rememberVideoFlight(): VideoFlight {
    val layer = rememberGraphicsLayer()
    return remember(layer) { VideoFlight(layer) }
}

/** Ties [flight] to the player page's exit transition; [closes] distinguishes exit from episode switch. */
@Composable
fun AnimatedVisibilityScope.CarryVideoAway(flight: VideoFlight, closes: () -> Boolean) {
    val progress = transition.animateFloat(
        transitionSpec = {
            // Linear so predictive back scrubbing tracks the finger; easing is applied in [progress].
            if (targetState == EnterExitState.PostExit && closes()) tween(VideoFlight.FLIGHT_MS, easing = LinearEasing) else snap()
        },
        label = "Video flight"
    ) { state -> if (state == EnterExitState.PostExit && closes()) 1f else 0f }
    DisposableEffect(flight, progress) {
        flight.follow(progress)
        onDispose { flight.leave(progress) }
    }
}

fun Modifier.leavingPlayer(flight: VideoFlight?): Modifier = if (flight == null) this else graphicsLayer {
    val at = flight.progress
    if (flight.carries) alpha = (1f - at * 2f).coerceIn(0f, 1f) else translationY = at * size.height
}

fun Modifier.carriedVideo(flight: VideoFlight?): Modifier = if (flight == null) this else this
    .onPlaced { flight.video = it }
    .drawWithContent {
        if (flight.active) flight.layer.record { this@drawWithContent.drawContent() } else drawContent()
    }

fun Modifier.leftBehind(flight: VideoFlight?): Modifier =
    if (flight == null) this else graphicsLayer { alpha = if (flight.active) (1f - flight.progress * 5f).coerceIn(0f, 1f) else 1f }

fun Modifier.videoSlot(flight: VideoFlight?): Modifier = if (flight == null) this else onPlaced { flight.slot = it }

@Composable
fun RisingDock(flight: VideoFlight, content: @Composable () -> Unit) {
    Box(Modifier.onPlaced { flight.dockFrame = it }) {
        Box(
            Modifier
                .graphicsLayer { translationY = flight.dockDrop * (size.height + 96.dp.toPx()) }
                .onPlaced { flight.dock = it }
        ) { content() }
    }
}

@Composable
fun VideoFlightOverlay(flight: VideoFlight, modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxSize()
            .onPlaced { flight.overlay = it }
            .drawBehind { flight.draw(this) }
    )
}
