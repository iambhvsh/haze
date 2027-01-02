package `in`.iambhvsh.haze.presentation.settings.sections

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.settings.AppSettings
import `in`.iambhvsh.haze.data.settings.VideoGestureCustomization
import `in`.iambhvsh.haze.presentation.settings.EntryFactory
import `in`.iambhvsh.haze.presentation.settings.SettingsCategory
import `in`.iambhvsh.haze.presentation.settings.SettingsGroupSpec
import `in`.iambhvsh.haze.presentation.settings.SettingsViewModel

@Composable
internal fun playerCategory(
    appSettings: AppSettings,
    entry: EntryFactory,
    viewModel: SettingsViewModel
): SettingsCategory {
    val gestures = appSettings.videoGestures
    return SettingsCategory(
        key = "player",
        title = stringResource(R.string.st_cat_player),
        icon = Icons.Default.Gesture,
        cluster = 1,
        status = stringResource(R.string.set_stat_skip, appSettings.seekStepSeconds),
        groups = listOf(
            SettingsGroupSpec(
                key = "look",
                entries = listOf(
                    entry.choice(
                        key = "controls-hide",
                        icon = Icons.Default.Visibility,
                        title = stringResource(R.string.cz_video_controls_hide),
                        summary = stringResource(R.string.cz_video_controls_hide_sub),
                        options = VideoGestureCustomization.CONTROLS_HIDE_SECONDS.map { it to stringResource(R.string.cz_video_controls_hide_value, it) },
                        selected = gestures.controlsHideSeconds,
                        onSelect = { viewModel.setVideoGestures(gestures.copy(controlsHideSeconds = it)) }
                    )
                )
            ),
            SettingsGroupSpec(
                key = "gestures",
                title = stringResource(R.string.st_group_gestures),
                footer = stringResource(R.string.cz_video_gestures_note),
                entries = listOfNotNull(
                    entry.choice(
                        key = "seek-step",
                        icon = Icons.Default.Forward10,
                        title = stringResource(R.string.set_skip_length),
                        summary = stringResource(R.string.player_double_tap),
                        options = AppSettings.SEEK_STEPS.map { it to "${it}s" },
                        selected = appSettings.seekStepSeconds,
                        onSelect = viewModel::setSeekStep
                    ),
                    entry.switch(
                        key = "hold-speed",
                        icon = Icons.Default.FastForward,
                        title = stringResource(R.string.cz_video_hold_speed),
                        summary = stringResource(R.string.cz_video_hold_speed_sub),
                        checked = gestures.holdToSpeedUp,
                        onCheckedChange = { viewModel.setVideoGestures(gestures.copy(holdToSpeedUp = it)) }
                    ),
                    if (gestures.holdToSpeedUp) {
                        entry.choice(
                            key = "hold-rate",
                            icon = Icons.Default.Speed,
                            title = stringResource(R.string.cz_video_hold_rate),
                            summary = stringResource(R.string.cz_video_hold_rate_sub),
                            options = VideoGestureCustomization.HOLD_SPEEDS.map { it to stringResource(R.string.cz_video_hold_rate_value, it.toInt()) },
                            selected = gestures.holdSpeed,
                            onSelect = { viewModel.setVideoGestures(gestures.copy(holdSpeed = it)) }
                        )
                    } else {
                        null
                    },
                    entry.switch(
                        key = "brightness-swipe",
                        icon = Icons.Default.BrightnessMedium,
                        title = stringResource(R.string.cz_video_brightness),
                        summary = stringResource(R.string.cz_video_brightness_sub),
                        checked = gestures.brightnessSwipe,
                        onCheckedChange = { viewModel.setVideoGestures(gestures.copy(brightnessSwipe = it)) }
                    ),
                    entry.switch(
                        key = "volume-swipe",
                        icon = Icons.AutoMirrored.Filled.VolumeUp,
                        title = stringResource(R.string.cz_video_volume),
                        summary = stringResource(R.string.cz_video_volume_sub),
                        checked = gestures.volumeSwipe,
                        onCheckedChange = { viewModel.setVideoGestures(gestures.copy(volumeSwipe = it)) }
                    )
                )
            )
        )
    )
}
