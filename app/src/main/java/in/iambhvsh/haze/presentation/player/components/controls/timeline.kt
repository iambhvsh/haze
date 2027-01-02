package `in`.iambhvsh.haze.presentation.player.components.controls

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.ui.theme.onScrim
import java.util.Date
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import `in`.iambhvsh.haze.presentation.player.components.snapSeekPosition
import `in`.iambhvsh.haze.presentation.player.components.touch.ScrubBubble
import `in`.iambhvsh.haze.presentation.player.components.touch.TimelineLook
import `in`.iambhvsh.haze.presentation.player.components.touch.TimelineTrack

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun Timeline(
    roomy: Boolean,
    currentTime: Long,
    totalTime: Long,
    onSeek: (Long) -> Unit,
    onTimelineDrag: (Boolean) -> Unit,
    onScrub: (Long?) -> Unit,
    look: TimelineLook,
    actions: @Composable RowScope.() -> Unit
) {
    val duration = totalTime.coerceAtLeast(0L)
    var isDragging by remember { mutableStateOf(false) }
    var dragTarget by remember { mutableLongStateOf(0L) }
    var dragOrigin by remember { mutableLongStateOf(0L) }
    val haptics = LocalHapticFeedback.current
    val dragStateChanged by rememberUpdatedState(onTimelineDrag)
    val scrubChanged by rememberUpdatedState(onScrub)
    DisposableEffect(Unit) {
        onDispose {
            dragStateChanged(false)
            scrubChanged(null)
        }
    }
    val playedProgress = if (duration > 0) (currentTime.toFloat() / duration).coerceIn(0f, 1f) else 0f
    val shownTime = if (isDragging) dragTarget else currentTime

    val colors = SliderDefaults.colors(
        thumbColor = MaterialTheme.colorScheme.primary,
        activeTrackColor = MaterialTheme.colorScheme.primary,
        inactiveTrackColor = MaterialTheme.colorScheme.onScrim.copy(alpha = 0.28f)
    )
    val interactionSource = remember { MutableInteractionSource() }
    val sliderState = rememberSliderState()
    LaunchedEffect(playedProgress, isDragging) {
        if (!isDragging) sliderState.value = playedProgress
    }

    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        TimelineTime(if (roomy) formatTime(shownTime) else "${formatTime(shownTime)} / ${formatTime(duration)}", large = roomy)
        Box(Modifier.weight(1f).padding(horizontal = if (roomy) 12.dp else 8.dp)) {
        Slider(
            state = sliderState,
            onValueChange = {
                if (!isDragging) {
                    dragOrigin = currentTime
                    dragTarget = currentTime
                    isDragging = true
                    onTimelineDrag(true)
                }
                val target = snapSeekPosition((it * duration).toLong(), dragOrigin, duration)
                if (duration > 0L) {
                    if (target * 50 / duration != dragTarget * 50 / duration) {
                        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    }
                    sliderState.value = target.toFloat() / duration
                }
                dragTarget = target
                onScrub(target)
            },
            onValueChangeFinished = {
                if (isDragging && duration > 0) onSeek(dragTarget)
                isDragging = false
                onTimelineDrag(false)
                onScrub(null)
            },
            enabled = duration > 0,
            colors = colors,
            interactionSource = interactionSource,
            thumb = {
                SliderDefaults.Thumb(
                    interactionSource = interactionSource,
                    colors = colors,
                    thumbSize = if (roomy) DpSize(6.dp, 30.dp) else DpSize(5.dp, 22.dp)
                )
            },
            track = { state ->
                TimelineTrack(
                    fraction = { state.value },
                    timeline = look,
                    durationMs = duration,
                    dragOrigin = if (isDragging && duration > 0) dragOrigin.toFloat() / duration else null,
                    bold = roomy
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .semantics {
                    contentDescription = "${formatTime(shownTime)} / ${formatTime(duration)}"
                    progressBarRangeInfo = ProgressBarRangeInfo(playedProgress, 0f..1f)
                }
        )
        if (isDragging && duration > 0) ScrubBubble(dragTarget, dragOrigin, dragTarget.toFloat() / duration, large = roomy)
        }
        if (roomy) TimelineTime(formatTime(duration), large = true)
        actions()
    }
}

@Composable
internal fun EndsAtLabel(positionMs: Long, durationMs: Long, speed: Float) {
    if (durationMs <= 0L) return
    val context = LocalContext.current
    val timeFormat = remember(context) { android.text.format.DateFormat.getTimeFormat(context) }
    val now by produceState(System.currentTimeMillis()) {
        while (true) {
            delay(1.seconds)
            value = System.currentTimeMillis()
        }
    }
    val remainingMs = ((durationMs - positionMs).coerceAtLeast(0L) / speed.coerceAtLeast(0.1f)).toLong()
    val endsAtMinute = (now + remainingMs + 30_000L) / 60_000L
    val clock = remember(endsAtMinute, timeFormat) { timeFormat.format(Date(endsAtMinute * 60_000L)) }
    Text(
        text = stringResource(R.string.player_ends_at, clock),
        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
        color = MaterialTheme.colorScheme.onScrim.copy(alpha = 0.82f),
        maxLines = 1,
        modifier = Modifier.padding(horizontal = 8.dp)
    )
}

@Composable
private fun TimelineTime(time: String, large: Boolean = false) {
    val base: TextStyle = if (large) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelMedium
    val style = base.copy(fontFeatureSettings = "tnum")
    Text(
        text = time,
        style = style,
        color = MaterialTheme.colorScheme.onScrim,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(horizontal = 4.dp),
        maxLines = 1
    )
}
