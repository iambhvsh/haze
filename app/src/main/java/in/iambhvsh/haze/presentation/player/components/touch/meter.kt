package `in`.iambhvsh.haze.presentation.player.components.touch

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import `in`.iambhvsh.haze.ui.theme.onScrim
import kotlin.math.abs
import kotlin.math.min
import `in`.iambhvsh.haze.presentation.player.components.controls.formatTime

/** Custom track drawing buffered range, skip segments, and gaps around the thumb. */
@Composable
internal fun TimelineTrack(
    fraction: () -> Float,
    timeline: TimelineLook,
    durationMs: Long,
    dragOrigin: Float?,
    bold: Boolean,
    modifier: Modifier = Modifier
) {
    val dragging = dragOrigin != null
    val thickness by animateDpAsState(if (dragging) (if (bold) 12.dp else 9.dp) else if (bold) 6.dp else 5.dp, ExpressiveMotion.spatialSpec(), label = "Line")
    val played = MaterialTheme.colorScheme.primary
    val rest = MaterialTheme.colorScheme.onScrim
    val marked = MaterialTheme.colorScheme.tertiary
    Spacer(
        modifier.fillMaxWidth().height(28.dp).drawBehind {
            val stroke = thickness.toPx().coerceAtLeast(1f)
            val cap = stroke / 2
            val gap = 7.dp.toPx()
            val middle = size.height / 2
            val handle = size.width * fraction().coerceIn(0f, 1f)
            fun line(color: Color, from: Float, to: Float) {
                if (to > from) drawLine(color, Offset(from, middle), Offset(to, middle), stroke, StrokeCap.Round)
            }
            scale(if (layoutDirection == LayoutDirection.Rtl) -1f else 1f, 1f) {
                val ahead = handle + gap + cap
                val finish = size.width - cap
                line(rest.copy(alpha = 0.26f), ahead, finish)
                line(rest.copy(alpha = 0.3f), ahead, min(finish, size.width * timeline.buffered))
                if (durationMs > 0) timeline.segments.forEach { part ->
                    val from = size.width * part.startMs / durationMs + cap
                    val to = size.width * part.endMs / durationMs - cap
                    line(marked.copy(alpha = 0.85f), from.coerceAtLeast(ahead), to.coerceAtMost(finish))
                }

                line(played, cap, handle - gap - cap)
                dragOrigin?.let { drawCircle(rest, 3.dp.toPx(), Offset(size.width * it, middle)) }
            }
        }
    )
}

@Composable
internal fun ScrubBubble(targetMs: Long, originMs: Long, fraction: Float, large: Boolean, modifier: Modifier = Modifier) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = modifier
            .layout { measurable, constraints ->
                val bubble = measurable.measure(Constraints())
                layout(constraints.maxWidth, 0) {
                    val limit = (constraints.maxWidth - bubble.width).coerceAtLeast(0)
                    val x = (constraints.maxWidth * fraction - bubble.width / 2f).toInt().coerceIn(0, limit)
                    bubble.placeRelative(x, -bubble.height - 6.dp.roundToPx())
                }
            }
            .clearAndSetSemantics { }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(horizontal = if (large) 22.dp else 16.dp, vertical = if (large) 8.dp else 5.dp)
        ) {
            Text(
                formatTime(targetMs),
                style = (if (large) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge).copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Black
            )
            Text(
                scrubDelta(targetMs - originMs),
                style = (if (large) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelLarge).copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold
            )
        }
    }
}

internal fun scrubDelta(deltaMs: Long): String = (if (deltaMs < 0) "−" else "+") + formatTime(abs(deltaMs))

@Composable
internal fun LevelBar(icon: ImageVector, value: Float, label: String, modifier: Modifier = Modifier) {
    val percent = (value * 100).toInt()
    val fill = MaterialTheme.colorScheme.primary
    val empty = MaterialTheme.colorScheme.scrim.copy(alpha = 0.55f)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.semantics(mergeDescendants = true) { contentDescription = label }
    ) {
        Box(
            contentAlignment = Alignment.BottomCenter,
            modifier = Modifier
                .width(60.dp)
                .height(176.dp)
                .clip(RoundedCornerShape(24.dp))
                .drawBehind {
                    drawRect(empty)
                    val filled = size.height * value.coerceIn(0f, 1f)
                    drawRect(fill, Offset(0f, size.height - filled), Size(size.width, filled))
                }
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (value > 0.2f) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onScrim,
                modifier = Modifier.padding(bottom = 16.dp).size(26.dp)
            )
        }
        Text(
            "$percent%",
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.Black,
            color = MaterialTheme.colorScheme.onScrim,
            modifier = Modifier
                .background(empty, CircleShape)
                .padding(horizontal = 12.dp, vertical = 4.dp)
        )
    }
}
