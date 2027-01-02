package `in`.iambhvsh.haze.presentation.calendar

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.images.TmdbImages
import `in`.iambhvsh.haze.data.repository.UpcomingItem
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import `in`.iambhvsh.haze.ui.theme.ExpressiveShapes
import `in`.iambhvsh.haze.ui.theme.onScrim
import java.time.LocalDate

@Composable
internal fun NextUpBanner(item: UpcomingItem, today: LocalDate, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val line = episodeLine(item)
    Box(
        modifier
            .fillMaxWidth()
            .heightIn(max = 240.dp)
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(40.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .clickable(onClick = onClick)
    ) {
        AsyncImage(
            model = TmdbImages.url("w780", item.backdropPath ?: item.stillPath ?: item.posterPath),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.3f to Color.Transparent,
                        1f to MaterialTheme.colorScheme.scrim.copy(alpha = 0.9f)
                    )
                )
        )
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                shape = ExpressiveShapes.small,
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Text(
                    text = stringResource(R.string.calendar_next_up) + "  ·  " + CalendarFormat.relative(item.airDate, today),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Text(
                text = item.title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onScrim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (line != null) {
                Text(
                    text = line,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onScrim.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun DayStrip(
    days: List<LocalDate>,
    today: LocalDate,
    selected: LocalDate?,
    counts: Map<LocalDate, Int>,
    onSelect: (LocalDate) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        items(days, key = { it.toString() }) { day ->
            val isSelected = day == selected
            val count = counts[day] ?: 0
            val colors = MaterialTheme.colorScheme
            val background by animateColorAsState(
                when {
                    isSelected -> colors.primary
                    day == today -> colors.secondaryContainer
                    else -> Color.Transparent
                },
                label = "dayBackground"
            )
            val pop by animateFloatAsState(
                if (isSelected) 1f else 0.9f,
                ExpressiveMotion.finiteEffectsSpec(),
                label = "dayPop"
            )
            val foreground = when {
                isSelected -> colors.onPrimary
                day == today -> colors.onSecondaryContainer
                else -> colors.onSurface
            }
            val description = stringResource(R.string.calendar_day_cd, CalendarFormat.fullDate(day), count)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(52.dp)
                    .clip(ExpressiveShapes.medium)
                    .clickable(enabled = count > 0) { onSelect(day) }
                    .semantics {
                        contentDescription = description
                        this.selected = isSelected
                    }
                    .padding(vertical = 6.dp)
            ) {
                Text(
                    text = CalendarFormat.weekday(day),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1
                )
                Spacer(Modifier.height(4.dp))
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(40.dp)) {
                    Box(
                        Modifier
                            .matchParentSize()
                            .scale(pop)
                            .background(
                                background,
                                if (isSelected) MaterialShapes.Cookie9Sided.toShape() else CircleShape
                            )
                    )
                    Text(
                        text = day.dayOfMonth.toString(),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = foreground
                    )
                }
                Spacer(Modifier.height(4.dp))
                // Up to three dots: enough to tell a busy day from a quiet one.
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.height(5.dp)) {
                    repeat(count.coerceAtMost(3)) {
                        Box(
                            Modifier
                                .size(5.dp)
                                .background(colors.primary, CircleShape)
                        )
                    }
                }
            }
        }
    }
}
