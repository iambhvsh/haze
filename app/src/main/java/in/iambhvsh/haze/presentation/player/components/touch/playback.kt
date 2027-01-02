@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.player.components.touch

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.playback.VolumeBooster
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import `in`.iambhvsh.haze.presentation.player.components.ScrollingPage
import `in`.iambhvsh.haze.presentation.player.components.settings.PlayerSettingsActions
import `in`.iambhvsh.haze.presentation.player.components.settings.PlayerSettingsModel
import `in`.iambhvsh.haze.presentation.player.components.settings.SPEED_OPTIONS
import `in`.iambhvsh.haze.presentation.player.components.settings.codecName
import `in`.iambhvsh.haze.presentation.player.components.settings.formatSpeed

@Composable
internal fun SpeedPage(model: PlayerSettingsModel, actions: PlayerSettingsActions) = ScrollingPage {
    val speed = model.currentSpeed
    Dial(
        stops = SPEED_OPTIONS,
        current = SPEED_OPTIONS.indices.minBy { abs(SPEED_OPTIONS[it] - speed) },
        normal = SPEED_OPTIONS.indexOf(1f),
        label = { "${formatSpeed(it)}×" },
        caption = if (speed == 1f) stringResource(R.string.set_speed_normal) else stringResource(R.string.set_speed_hour, (60f / speed).roundToInt()),
        onPick = actions.onSpeedSelected
    )
}

@Composable
internal fun VolumePage(model: PlayerSettingsModel, actions: PlayerSettingsActions) = ScrollingPage {
    val stops = VolumeBooster.BOOST_PRESETS
    Dial(
        stops = stops,
        current = stops.indices.minBy { abs(stops[it] - model.volumeBoostPercent) },
        normal = stops.indexOf(100),
        label = { "$it%" },
        caption = stringResource(R.string.sheet_volume_boost_desc),
        onPick = actions.onVolumeBoostChange
    )
}

@Composable
internal fun QualityPage(model: PlayerSettingsModel, actions: PlayerSettingsActions, onDone: () -> Unit, onOpenSources: () -> Unit) = ScrollingPage(spacing = 2) {
    val options = model.qualityOptions
    val real = options.count { !it.isAuto }
    if (real == 0) PageNote(stringResource(R.string.player_waiting_tracks), stringResource(R.string.player_quality_once_started), Modifier.padding(bottom = 8.dp))
    options.forEachIndexed { index, option ->
        ChoiceCard(
            title = option.label,
            selected = if (option.isAuto) model.selectedQuality?.isAuto != false else model.selectedQuality?.label == option.label,
            first = index == 0,
            last = index == options.lastIndex,
            detail = when {
                !option.isAuto -> listOfNotNull(qualityWord(option.height)?.let { stringResource(it) }, dataPerHour(option.bitrate)?.let { stringResource(R.string.set_data_hour, it) }).joinToString(" · ")
                model.activeVideoHeight > 0 -> stringResource(R.string.quality_active_now, stringResource(R.string.player_adapts_connection), model.activeVideoHeight)
                else -> stringResource(R.string.player_adapts_connection)
            },
            finePrint = if (option.isAuto) null else listOfNotNull(
                "${option.width} × ${option.height}".takeIf { option.width > 0 && option.height > 0 },
                option.codec?.let(::codecName)
            ).joinToString(" · "),
            onClick = {
                actions.onQualitySelected(option)
                onDone()
            }
        )
    }
    if (real == 1) PageNote(
        stringResource(R.string.player_fixed_quality),
        stringResource(R.string.player_pick_resolution),
        Modifier.padding(top = 12.dp),
        action = if (model.canChangeSource) stringResource(R.string.sheet_sources) else null,
        onAction = onOpenSources
    )
}

private fun qualityWord(height: Int): Int? = when {
    height <= 0 -> null
    height >= 2000 -> R.string.set_quality_4k
    height >= 1300 -> R.string.set_quality_qhd
    height >= 900 -> R.string.set_quality_fhd
    height >= 650 -> R.string.set_quality_hd
    height >= 400 -> R.string.set_quality_sd
    else -> R.string.set_quality_low
}

/** What an hour of a stream at [bitrate] bits a second uses, or null when that isn't known. */
internal fun dataPerHour(bitrate: Int): String? {
    if (bitrate <= 0) return null
    val megabytes = bitrate / 8.0 * 3_600 / 1_000_000
    return if (megabytes >= 950) String.format(Locale.US, "%.1f GB", megabytes / 1_000) else "${(megabytes / 10).roundToInt().coerceAtLeast(1) * 10} MB"
}
