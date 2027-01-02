package `in`.iambhvsh.haze.presentation.tv

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade

@Composable
private fun tvCardBorder() = CardDefaults.border(
    focusedBorder = Border(
        border = BorderStroke(3.dp, MaterialTheme.colorScheme.onSurface),
        shape = TvLayout.CardShape
    )
)

/** A 2:3 poster. The title is spoken, and shown by the screen's info panel rather than on the card. */
@Composable
fun TvPosterCard(
    title: String,
    posterPath: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onFocused: () -> Unit = {},
    /** Holding OK: the card's secondary action, such as delete. */
    onLongClick: (() -> Unit)? = null
) {
    val reducedMotion = LocalTvReducedMotion.current
    val lowPerf = LocalTvLowPerf.current
    val context = LocalContext.current
    Card(
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = modifier
            .size(TvLayout.PosterWidth, TvLayout.PosterHeight)
            .onFocusChanged { if (it.isFocused) onFocused() }
            .semantics { contentDescription = title },
        shape = CardDefaults.shape(TvLayout.CardShape),
        scale = CardDefaults.scale(focusedScale = if (reducedMotion) 1f else 1.1f),
        border = tvCardBorder(),
        colors = CardDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Box(Modifier.fillMaxSize()) {
            if (posterPath != null) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data("$TV_POSTER_BASE$posterPath")
                        .crossfade(!lowPerf)
                        .build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(8.dp)
                )
            }
        }
    }
}

/** A 16:9 card with its label on the picture: Continue watching, episodes. */
@Composable
fun TvLandscapeCard(
    title: String,
    imageUrl: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    progress: Float? = null,
    width: Dp = TvLayout.LandscapeWidth,
    onFocused: () -> Unit = {},
    /** Holding OK: the card's secondary action, such as delete. */
    onLongClick: (() -> Unit)? = null
) {
    val label = listOfNotNull(title, subtitle).joinToString(", ")
    val reducedMotion = LocalTvReducedMotion.current
    val lowPerf = LocalTvLowPerf.current
    val context = LocalContext.current
    Card(
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = modifier
            .size(width, width * 9f / 16f)
            .onFocusChanged { if (it.isFocused) onFocused() }
            .semantics { contentDescription = label },
        shape = CardDefaults.shape(TvLayout.CardShape),
        scale = CardDefaults.scale(focusedScale = if (reducedMotion) 1f else 1.08f),
        border = tvCardBorder(),
        colors = CardDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Box(Modifier.fillMaxSize()) {
            if (imageUrl != null) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(imageUrl)
                        .crossfade(!lowPerf)
                        .build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.45f to Color.Transparent,
                            1f to MaterialTheme.colorScheme.scrim.copy(alpha = 0.85f)
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 10.dp, bottom = if (progress != null) 6.dp else 8.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (progress != null) {
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = Color.White.copy(alpha = 0.3f),
                        drawStopIndicator = {}
                    )
                }
            }
        }
    }
}

/** A poster with its title and a short line under it, for grids that are read rather than browsed. */
@Composable
fun TvCaptionedPoster(
    title: String,
    posterPath: String?,
    caption: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null
) {
    Column(modifier) {
        TvPosterCard(title = title, posterPath = posterPath, onClick = onClick, onLongClick = onLongClick)
        Spacer(Modifier.height(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(TvLayout.PosterWidth)
        )
        if (!caption.isNullOrBlank()) {
            Text(
                text = caption,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.width(TvLayout.PosterWidth)
            )
        }
    }
}
