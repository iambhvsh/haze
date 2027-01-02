package `in`.iambhvsh.haze.presentation.library

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.images.TmdbImages
import `in`.iambhvsh.haze.data.local.entity.DownloadEntity
import `in`.iambhvsh.haze.data.repository.UpcomingItem
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import `in`.iambhvsh.haze.presentation.components.squish
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/** One of the three places at the top. The number is the picture; the name says what it counts. */
@Composable
internal fun PlaceTile(
    icon: ImageVector,
    name: String,
    count: Int,
    shape: Shape,
    color: Color,
    content: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    busy: Boolean = false
) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = shape,
        color = color,
        contentColor = content,
        modifier = modifier.squish(interaction, 0.94f)
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 16.dp)) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp))
            Box(Modifier.padding(top = 18.dp).heightIn(min = 40.dp), contentAlignment = Alignment.BottomStart) {
                if (count > 0) {
                    Text(
                        text = if (count > 999) "999+" else "$count",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Black,
                        maxLines = 1
                    )
                } else {
                    // A big zero says less than the name does.
                    Text(name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Text(
                text = if (count > 0) name else stringResource(R.string.library_place_empty),
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.graphicsLayer { alpha = if (count > 0) 1f else 0.8f }
            )
            // Always takes its room, so the three tiles stay the same height when a download starts.
            Box(Modifier.height(10.dp).padding(top = 6.dp)) {
                if (busy) LinearWavyProgressIndicator(color = content, trackColor = content.copy(alpha = 0.2f), modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
internal fun DownloadingNow(current: DownloadEntity, others: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val progress by animateFloatAsState(current.progress / 100f, ExpressiveMotion.effectsSpec(), label = "Download progress")
    Surface(onClick = onClick, shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            AsyncImage(
                model = TmdbImages.url("w154", current.posterPath),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(width = 48.dp, height = 68.dp).clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerHighest)
            )
            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                Text(
                    stringResource(R.string.library_downloading, current.displayTitle),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = when {
                        others == 1 -> stringResource(R.string.library_downloading_one_more, current.progress)
                        others > 1 -> stringResource(R.string.library_downloading_more, current.progress, others)
                        else -> stringResource(R.string.library_downloading_percent, current.progress)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LinearWavyProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
            }
        }
    }
}

@Composable
internal fun UpcomingCard(item: UpcomingItem, today: LocalDate, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val days = ChronoUnit.DAYS.between(today, item.airDate).toInt()
    val soon = days <= 1
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = RoundedCornerShape(28.dp),
        color = if (soon) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = if (soon) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.width(248.dp).squish(interaction)
    ) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            AsyncImage(
                model = TmdbImages.url("w185", item.posterPath),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(width = 60.dp, height = 88.dp).clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surfaceContainerHighest)
            )
            Column(Modifier.padding(start = 12.dp, end = 6.dp)) {
                val locale = LocalLocale.current.platformLocale
                Text(
                    text = when (days) {
                        0 -> stringResource(R.string.hi_today)
                        1 -> stringResource(R.string.day_tomorrow)
                        in 2..6 -> item.airDate.format(DateTimeFormatter.ofPattern("EEEE", locale))
                        else -> item.airDate.format(DateTimeFormatter.ofPattern("d MMMM", locale))
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(item.title, style = MaterialTheme.typography.labelLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                val season = item.season
                val episode = item.episode
                if (season != null && episode != null) {
                    Text(
                        stringResource(R.string.episode_in_words, season, episode),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
internal fun CountBadge(count: Int, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = modifier.padding(8.dp)
    ) {
        Text("$count", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp))
    }
}

/** Shared by the first and last row of a group: round outside, nearly square where rows meet. */
internal fun groupedShape(index: Int, count: Int): Shape {
    val top = if (index == 0) 28.dp else 8.dp
    val bottom = if (index == count - 1) 28.dp else 8.dp
    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}
