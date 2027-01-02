package `in`.iambhvsh.haze.presentation.home

import android.text.format.DateFormat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import `in`.iambhvsh.haze.ui.theme.AppSansWide
import java.util.Date
import kotlin.math.roundToInt

/**
 * The time there is, in big figures on a shape that turns and grows while the ruler under it is
 * spun. The ruler can be thrown, and always stops on a mark.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun TimeDial(time: Int, onChange: (Int) -> Unit, badge: Dp, modifier: Modifier = Modifier) {
    val haptics = LocalHapticFeedback.current
    val still = ExpressiveMotion.reducedMotion()
    // Where the ruler stands, in marks from its beginning.
    val position = remember { Animatable((time - LEAST_MINUTES) / STEP_MINUTES.toFloat()).apply { updateBounds(0f, LAST_MARK.toFloat()) } }
    val mark by remember { derivedStateOf { position.value.roundToInt() } }
    val latestTime by rememberUpdatedState(time)
    val latestChange by rememberUpdatedState(onChange)
    LaunchedEffect(mark) {
        val next = LEAST_MINUTES + mark * STEP_MINUTES
        if (next != latestTime) {
            haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
            latestChange(next)
        }
    }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(badge), contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        if (!still) rotationZ = position.value * DEGREES_PER_MARK
                        val scale = lerp(0.9f, 1f, position.value / LAST_MARK)
                        scaleX = scale
                        scaleY = scale
                    }
                    .background(MaterialTheme.colorScheme.primaryContainer, MaterialShapes.Cookie12Sided.toShape())
            )
            TimeInFigures(time, badge, still)
        }
        Ruler(position, time, still, Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun TimeInFigures(time: Int, badge: Dp, still: Boolean) {
    val context = LocalContext.current
    val ink = MaterialTheme.colorScheme.onPrimaryContainer
    val figures = when {
        time < 60 -> "$time"
        time % 60 == 0 -> "${time / 60}"
        else -> "${time / 60}:${(time % 60).toString().padStart(2, '0')}"
    }
    val unit = stringResource(if (time < 60) R.string.time_unit_minutes else if (time == 60) R.string.time_unit_hour else R.string.time_unit_hours)
    val doneBy = remember(time) { DateFormat.getTimeFormat(context).format(Date(System.currentTimeMillis() + time * 60_000L)) }
    // Sized by the shape they sit on, not by the font setting: they are far past readable already.
    val size = with(LocalDensity.current) { (badge * if (figures.length > 2) 0.29f else 0.38f).toSp() }
    val fade = ExpressiveMotion.finiteEffectsSpec()
    val roll = ExpressiveMotion.finiteSpatialSpec()
    // The ruler speaks for the dial.
    Column(Modifier.clearAndSetSemantics { }, horizontalAlignment = Alignment.CenterHorizontally) {
        Row {
            figures.forEachIndexed { index, figure ->
                // Counted from the end, so the minutes keep their place when the hours appear.
                key(figures.length - index) {
                    AnimatedContent(
                        targetState = figure,
                        transitionSpec = {
                            val up = targetState > initialState
                            val change = if (still) fadeIn(fade) togetherWith fadeOut(fade)
                            else (slideInVertically(roll) { if (up) it / 2 else -it / 2 } + fadeIn(fade)) togetherWith
                                (slideOutVertically(roll) { if (up) -it / 2 else it / 2 } + fadeOut(fade))
                            change using SizeTransform(clip = false) { _, _ -> if (still) snap() else spring(stiffness = 900f) }
                        },
                        label = "Figure"
                    ) {
                        Text("$it", fontFamily = AppSansWide, fontWeight = FontWeight.Black, fontSize = size, lineHeight = size, color = ink, maxLines = 1)
                    }
                }
            }
        }
        Text(unit, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = ink)
        Text(
            stringResource(R.string.time_done_by, doneBy),
            style = MaterialTheme.typography.labelLarge,
            color = ink.copy(alpha = 0.8f),
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

@Composable
internal fun lengthInWords(minutes: Int): String =
    if (minutes >= 60 && minutes % 60 > 0) stringResource(R.string.duration_hours_minutes, minutes / 60, minutes % 60)
    else if (minutes >= 60) stringResource(R.string.duration_hours_only, minutes / 60)
    else stringResource(R.string.duration_minutes, minutes)

internal const val START_MINUTES = 40
internal const val LEAST_MINUTES = 10
internal const val MOST_MINUTES = 180
internal const val STEP_MINUTES = 5
internal const val LABEL_EVERY = 30
internal const val LAST_MARK = (MOST_MINUTES - LEAST_MINUTES) / STEP_MINUTES
private const val DEGREES_PER_MARK = 10f
