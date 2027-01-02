package `in`.iambhvsh.haze.presentation.details

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.local.entity.TitleRatingEntity
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import kotlin.math.cos
import kotlin.math.sin

/** Throws a ring of dots outwards when [on] becomes true, and only then: not when the page opens. */
@Composable
internal fun Modifier.burst(on: Boolean, color: Color): Modifier {
    if (ExpressiveMotion.reducedMotion()) return this
    val flight = remember { Animatable(1f) }
    val haptics = LocalHapticFeedback.current
    val opened = remember { SystemClock.uptimeMillis() }
    var was by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(on) {
        val before = was
        was = on
        // What was saved earlier is read from disk just after the page appears; that is not a tap.
        val justOpened = SystemClock.uptimeMillis() - opened < 1_000L
        if (before == null || !on || justOpened) return@LaunchedEffect
        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
        flight.snapTo(0f)
        flight.animateTo(1f, spring(dampingRatio = 1f, stiffness = 90f))
    }
    return drawBehind {
        val t = flight.value
        if (t >= 0.995f) return@drawBehind
        repeat(BURST_DOTS) { index ->
            val angle = (index * 2 * Math.PI / BURST_DOTS).toFloat()
            val reach = size.minDimension * (0.45f + 0.5f * t) * if (index % 2 == 0) 1f else 0.86f
            drawCircle(
                color = color.copy(alpha = (1f - t) * 0.9f),
                radius = (if (index % 2 == 0) 4.dp else 2.5.dp).toPx() * (1f - 0.6f * t),
                center = center + Offset(cos(angle), sin(angle)) * reach
            )
        }
    }
}

private const val BURST_DOTS = 12

/** What comes next and when, with the bell right beside it. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ComingUpCard(title: String, detail: String, showBell: Boolean, bellOn: Boolean, onBell: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(32.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = MaterialShapes.Cookie7Sided.toShape(), color = MaterialTheme.colorScheme.tertiary, contentColor = MaterialTheme.colorScheme.onTertiary, modifier = Modifier.size(52.dp)) {
                Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.Event, contentDescription = null) }
            }
            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                Text(detail, style = MaterialTheme.typography.bodyMedium)
            }
            if (showBell) {
                FilledTonalIconToggleButton(
                    checked = bellOn,
                    onCheckedChange = { onBell() },
                    shapes = IconButtonDefaults.toggleableShapes(),
                    colors = IconButtonDefaults.filledTonalIconToggleButtonColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        checkedContainerColor = MaterialTheme.colorScheme.tertiary,
                        checkedContentColor = MaterialTheme.colorScheme.onTertiary
                    ),
                    modifier = Modifier.size(52.dp).burst(bellOn, MaterialTheme.colorScheme.tertiary)
                ) {
                    Icon(
                        if (bellOn) Icons.Default.NotificationsActive else Icons.Default.NotificationsNone,
                        contentDescription = stringResource(if (bellOn) R.string.remind_on else R.string.remind_me)
                    )
                }
            }
        }
    }
}

/** Thumbs up or down. Likes are what "You might love these" on Home is made from, so it says so. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun RatingCard(rating: Int?, onRate: (Int) -> Unit, modifier: Modifier = Modifier) {
    val liked = rating == TitleRatingEntity.LIKE
    val disliked = rating == TitleRatingEntity.DISLIKE
    Surface(shape = RoundedCornerShape(32.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = modifier.fillMaxWidth()) {
        Row(Modifier.padding(start = 22.dp, end = 14.dp, top = 14.dp, bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end = 12.dp)) {
                Text(stringResource(R.string.rate_question), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                Text(
                    stringResource(if (liked) R.string.rate_liked else if (disliked) R.string.rate_disliked else R.string.rate_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilledTonalIconToggleButton(
                    checked = disliked,
                    onCheckedChange = { onRate(TitleRatingEntity.DISLIKE) },
                    shapes = IconButtonDefaults.toggleableShapes(),
                    modifier = Modifier.size(52.dp)
                ) { Icon(Icons.Default.ThumbDown, contentDescription = stringResource(R.string.cd_dislike)) }
                FilledTonalIconToggleButton(
                    checked = liked,
                    onCheckedChange = { onRate(TitleRatingEntity.LIKE) },
                    shapes = IconButtonDefaults.toggleableShapes(),
                    modifier = Modifier.size(52.dp).burst(liked, MaterialTheme.colorScheme.primary)
                ) { Icon(Icons.Default.ThumbUp, contentDescription = stringResource(R.string.cd_like)) }
            }
        }
    }
}
