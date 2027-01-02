package `in`.iambhvsh.haze.presentation.player.components.exo

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.presentation.player.session.VideoFlight
import io.github.ivorisnoob.smoothmotion.media3.SmoothMotion
import io.github.ivorisnoob.smoothmotion.ui.bindSmoothMotion
import io.github.ivorisnoob.smoothmotion.ui.unbindSmoothMotion
import kotlin.math.abs

@OptIn(UnstableApi::class)
@Composable
internal fun PlayerSurface(
    exoPlayer: ExoPlayer,
    nativeHdr: Boolean,
    videoScale: VideoScale,
    smoothMotion: SmoothMotion?,
    flight: VideoFlight?,
    returningSwipe: Boolean,
    swipeReturnValue: Float,
    verticalMode: VerticalSwipe,
    verticalTravel: Float,
    reduceMotion: Boolean,
    pinchPreview: Float
) {
    key(nativeHdr, exoPlayer) {
        AndroidView(
            factory = { ctx ->
                val videoView = if (nativeHdr) PlayerView(ctx) else {
                    LayoutInflater.from(ctx).inflate(R.layout.mini_player_view, null) as? PlayerView ?: error("Expected PlayerView")
                }
                videoView.apply {
                    player = exoPlayer
                    smoothMotion?.let { bindSmoothMotion(it) }
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    useController = false
                    subtitleView?.visibility = View.GONE
                    flight?.pictureSize = {
                        videoSurfaceView?.let { Size(it.width.toFloat(), it.height.toFloat()) }
                    }
                }
            },
            update = { view ->
                view.resizeMode = videoScale.resizeMode
                if (smoothMotion != null) {
                    view.bindSmoothMotion(smoothMotion)
                } else {
                    view.unbindSmoothMotion()
                }
            },
            // Hand the video surface back so the mini player can take it over.
            onRelease = { view ->
                view.unbindSmoothMotion()
                view.player = null
            },
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds()
                .graphicsLayer {
                    if (!nativeHdr) {
                        val travel = when {
                            returningSwipe -> swipeReturnValue
                            verticalMode == VerticalSwipe.FULLSCREEN -> verticalTravel * 0.33f
                            else -> 0f
                        }
                        translationY = if (reduceMotion) 0f else travel.coerceIn(-size.height * 0.15f, size.height * 0.15f)
                        val shrink = if (size.height > 0f) 1f - abs(translationY) / size.height else 1f
                        scaleX = shrink * pinchPreview
                        scaleY = shrink * pinchPreview
                    }
                }
        )
    }
}
