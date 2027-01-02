package `in`.iambhvsh.haze.presentation.player.components.moments

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.images.TmdbImages
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import `in`.iambhvsh.haze.presentation.player.NextEpisodeTarget
import kotlin.math.ceil
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay

private const val COUNTDOWN_MS = 8_000

/**
 * The end of an episode on a phone or tablet: the next one's picture takes over, and the play
 * button fills up while it counts down to starting by itself.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun UpNextTakeover(target: NextEpisodeTarget, sameSeason: Boolean, fallbackArt: String?, onPlayNow: () -> Unit, onCancel: () -> Unit, modifier: Modifier = Modifier) {
    val latestPlayNow by rememberUpdatedState(onPlayNow)
    val elapsed = remember(target) { Animatable(0f) }
    val still = ExpressiveMotion.reducedMotion()
    LaunchedEffect(target) {
        if (still) {
            // Same eight seconds, one step a second instead of a sweep.
            repeat(COUNTDOWN_MS / 1_000) {
                delay(1.seconds)
                elapsed.snapTo((it + 1) * 1_000f / COUNTDOWN_MS)
            }
        } else {
            elapsed.animateTo(1f, tween(COUNTDOWN_MS, easing = LinearEasing))
        }
        latestPlayNow()
    }
    val scrim = MaterialTheme.colorScheme.scrim
    BoxWithConstraints(modifier.fillMaxSize().background(scrim).pointerInput(Unit) { detectTapGestures { } }) {
        val roomy = maxHeight >= 280.dp
        AsyncImage(
            model = TmdbImages.url("w1280", target.stillPath ?: fallbackArt),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to scrim.copy(alpha = 0.25f), 1f to scrim.copy(alpha = 0.92f))))
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .windowInsetsPadding(WindowInsets.displayCutout)
                .padding(if (roomy) 32.dp else 16.dp)
                .widthIn(max = 560.dp)
        ) {
            val seconds = ceil((1f - elapsed.value) * COUNTDOWN_MS / 1_000f).toInt().coerceAtLeast(1)
            Text(
                stringResource(R.string.next_starts_in, seconds),
                style = if (roomy) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelLarge,
                color = Color.White.copy(alpha = 0.85f)
            )
            Text(
                text = nextLabel(target, sameSeason),
                style = if (roomy) MaterialTheme.typography.displaySmall else MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Black,
                color = Color.White,
                maxLines = if (roomy) 2 else 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() }
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = if (roomy) 20.dp else 10.dp)) {
                val filled = MaterialTheme.colorScheme.primary
                Surface(
                    onClick = onPlayNow,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .drawBehind {
                                val width = size.width * elapsed.value
                                val left = if (layoutDirection == LayoutDirection.Rtl) size.width - width else 0f
                                drawRect(filled.copy(alpha = 0.35f), Offset(left, 0f), Size(width, size.height))
                            }
                            .heightIn(min = if (roomy) 60.dp else 48.dp)
                            .padding(horizontal = 24.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Text(stringResource(R.string.next_play_now), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                }
                TextButton(
                    onClick = onCancel,
                    shapes = ButtonDefaults.shapes(),
                    colors = ButtonDefaults.textButtonColors(contentColor = Color.White),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(stringResource(R.string.next_not_now), style = MaterialTheme.typography.titleMedium) }
            }
        }
    }
}

/** "5. The one with the title", or "Season 2, episode 1" when a new season starts. */
@Composable
internal fun nextLabel(target: NextEpisodeTarget, sameSeason: Boolean): String {
    val title = target.title?.takeIf { it.isNotBlank() }
    return if (sameSeason && title != null) "${target.episode}. $title" else stringResource(R.string.episode_in_words, target.season, target.episode)
}
