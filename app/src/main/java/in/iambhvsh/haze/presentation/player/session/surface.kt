package `in`.iambhvsh.haze.presentation.player.session

import android.view.LayoutInflater
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CastConnected
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.PlayerView
import coil3.compose.AsyncImage
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.ui.theme.onScrim
import io.github.ivorisnoob.smoothmotion.ui.bindSmoothMotion
import io.github.ivorisnoob.smoothmotion.ui.unbindSmoothMotion

/** Follows the dock's own rounded corner at the same distance from it. */
internal val MiniVideoShape = RoundedCornerShape(MiniVideoCorner)

@OptIn(UnstableApi::class)
@Composable
internal fun MiniVideoPreview(
    item: NowPlaying,
    session: PlaybackSession,
    isCasting: Boolean,
    nativeHdr: Boolean,
    generation: Int,
    videoReady: Boolean,
    flight: VideoFlight?,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(width = 104.dp, height = 60.dp)
            .videoSlot(flight)
            .clip(MiniVideoShape)
            .background(Color.Black)
    ) {
        if (isCasting || nativeHdr) {
            AsyncImage(
                model = (item.stillPath ?: item.backdropPath ?: item.posterPath)
                    ?.let { "https://image.tmdb.org/t/p/w300$it" },
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (isCasting) Icon(
                Icons.Default.CastConnected,
                // Decorative: the row text already says where it's casting to.
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onScrim,
                modifier = Modifier
                    .align(Alignment.Center)
                    .background(
                        MaterialTheme.colorScheme.scrim.copy(alpha = 0.45f),
                        CircleShape
                    )
                    .padding(6.dp)
                    .size(28.dp)
            )
        } else key(generation) {
            AndroidView(
                factory = { context ->
                    // Inflated for its texture_view surface (only settable from XML).
                    (LayoutInflater.from(context).inflate(R.layout.mini_player_view, null) as? PlayerView ?: error("Expected PlayerView")).apply {
                        layoutParams = FrameLayout.LayoutParams(
                            FrameLayout.LayoutParams.MATCH_PARENT,
                            FrameLayout.LayoutParams.MATCH_PARENT
                        )
                    }
                },
                update = { view ->
                    // Never given back here: whoever shows the video next takes it.
                    if (videoReady && view.player == null) view.player = session.player
                    val sm = session.smoothMotion
                    if (sm != null) {
                        view.bindSmoothMotion(sm)
                    } else {
                        view.unbindSmoothMotion()
                    }
                },
                onRelease = { view ->
                    view.unbindSmoothMotion()
                    view.player = null
                },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
