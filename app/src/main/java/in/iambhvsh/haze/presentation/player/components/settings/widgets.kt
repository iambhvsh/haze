@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.player.components.settings

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Error
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.domain.model.VideoServer
import `in`.iambhvsh.haze.presentation.player.ServersState
import java.util.Locale
import kotlin.math.roundToInt
import `in`.iambhvsh.haze.presentation.player.components.availableServers

@Composable
internal fun LabeledSlider(
    label: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
    steps: Int = 0
) {
    Column(
        modifier = Modifier
            .padding(horizontal = 8.dp, vertical = 4.dp)
            // Makes the slider D-pad operable on TV without changing touch behavior.
            .focusable()
            .onKeyEvent { event ->
                val step = (range.endInclusive - range.start) / if (steps > 0) steps + 1f else 40f
                when (event.type) {
                    KeyEventType.KeyDown -> when (event.key) {
                        Key.DirectionRight -> {
                            onChange(snapToStep(value + step, step, range, steps))
                            true
                        }
                        Key.DirectionLeft -> {
                            onChange(snapToStep(value - step, step, range, steps))
                            true
                        }
                        else -> false
                    }
                    else -> false
                }
            }
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Text(
                valueLabel,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        val labeledSliderState = rememberSliderState(value, steps, range)
        LaunchedEffect(value) {
            if (labeledSliderState.value != value) labeledSliderState.value = value
        }
        Slider(
            state = labeledSliderState,
            onValueChange = {
                labeledSliderState.value = it
                onChange(it)
            },
            onValueChangeFinished = null
        )
    }
}

private fun snapToStep(
    target: Float,
    step: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int
): Float {
    val snapped = if (steps > 0) {
        range.start + ((target - range.start) / step).roundToInt() * step
    } else {
        target
    }
    return snapped.coerceIn(range.start, range.endInclusive)
}

@Composable
internal fun SelectableRow(
    selected: Boolean,
    index: Int,
    count: Int,
    title: String,
    supporting: String?,
    onClick: () -> Unit,
    loadingState: SubtitleLoadingState? = null
) {
    SegmentedListItem(
        selected = selected,
        onClick = onClick,
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        colors = ListItemDefaults.segmentedColors(),
        supportingContent = supporting?.let { text -> { Text(text, maxLines = 1, overflow = TextOverflow.Ellipsis) } },
        trailingContent = {
            when {
                loadingState == SubtitleLoadingState.LOADING -> LoadingIndicator(modifier = Modifier.size(24.dp))
                loadingState == SubtitleLoadingState.ERROR -> Icon(
                    Icons.Default.Error,
                    contentDescription = stringResource(R.string.cd_could_not_load),
                    tint = MaterialTheme.colorScheme.error
                )
                selected -> Icon(
                    Icons.Default.Check,
                    contentDescription = stringResource(R.string.cd_selected),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    ) {
        Text(title, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
    }
}

internal fun formatSpeed(speed: Float): String =
    if (speed % 1f == 0f) speed.toInt().toString() else speed.toString().trimEnd('0')

@Composable
internal fun formatSpeedLabel(speed: Float): String =
    if (speed == 1f) stringResource(R.string.speed_normal) else "${formatSpeed(speed)}×"

@Composable
fun qualityDisplayLabel(selected: QualityOption?, activeVideoHeight: Int): String = when {
    selected != null && !selected.isAuto -> selected.label
    activeVideoHeight > 0 -> "${stringResource(R.string.sheet_auto)} · ${activeVideoHeight}p"
    else -> stringResource(R.string.sheet_auto)
}

@Composable
internal fun qualityOptionDescription(option: QualityOption, activeVideoHeight: Int): String {
    if (option.isAuto) {
        val adaptive = stringResource(R.string.player_adapts_connection)
        return if (activeVideoHeight > 0) stringResource(R.string.quality_active_now, adaptive, activeVideoHeight)
        else adaptive
    }
    return buildList {
        if (option.width > 0 && option.height > 0) add("${option.width} × ${option.height}")
        if (option.bitrate > 0) add(String.format(Locale.US, "%.1f Mbps", option.bitrate / 1_000_000f))
        option.codec?.let { add(codecName(it)) }
    }.joinToString(" · ").ifEmpty { stringResource(R.string.track_fixed) }
}

internal fun codecName(codec: String): String = when {
    codec.startsWith("avc1", ignoreCase = true) ||
        codec.startsWith("avc3", ignoreCase = true) -> "H.264"
    codec.startsWith("hvc1", ignoreCase = true) ||
        codec.startsWith("hev1", ignoreCase = true) -> "H.265"
    codec.startsWith("av01", ignoreCase = true) -> "AV1"
    codec.startsWith("vp09", ignoreCase = true) -> "VP9"
    codec.startsWith("vp8", ignoreCase = true) -> "VP8"
    else -> codec.substringBefore('.')
}

@Composable
internal fun AudioGroupLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 8.dp, top = 12.dp, bottom = 8.dp)
    )
}

internal fun ServersState.otherLanguageServers(): List<VideoServer> {
    val activeId = when (this) {
        is ServersState.Resolving -> activeId
        is ServersState.Ready -> activeId
        else -> null
    }
    val active = availableServers.firstOrNull { it.id == activeId }
    return availableServers
        .filter { it.audioLanguage != null && it.id != activeId && it.audioLanguage != active?.audioLanguage }
        .distinctBy { it.audioLanguage }
}

internal fun PlayerSettingsModel.originalLanguageName(): String? =
    originalLanguage?.let { Locale.forLanguageTag(it).getDisplayLanguage(Locale.ENGLISH) }
