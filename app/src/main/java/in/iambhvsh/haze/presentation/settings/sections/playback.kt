package `in`.iambhvsh.haze.presentation.settings.sections

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.DataUsage
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material.icons.filled.Speed
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.playback.VolumeBooster
import `in`.iambhvsh.haze.data.settings.AppSettings
import `in`.iambhvsh.haze.data.settings.PipAction
import `in`.iambhvsh.haze.presentation.downloads.formatBytes
import `in`.iambhvsh.haze.presentation.settings.EntryFactory
import `in`.iambhvsh.haze.presentation.settings.SettingsCategory
import `in`.iambhvsh.haze.presentation.settings.SettingsGroupSpec
import `in`.iambhvsh.haze.presentation.settings.SettingsViewModel

private fun formatSpeed(speed: Float): String =
    if (speed % 1f == 0f) speed.toInt().toString() else speed.toString().trimEnd('0')

@Composable
internal fun playbackCategory(
    appSettings: AppSettings,
    entry: EntryFactory,
    viewModel: SettingsViewModel
): SettingsCategory = SettingsCategory(
    key = "playback",
    title = stringResource(R.string.st_playback),
    icon = Icons.Default.PlayCircle,
    cluster = 1,
    status = stringResource(if (appSettings.autoPlayNext) R.string.set_stat_next_on else R.string.set_stat_next_off),
    groups = listOfNotNull(
        SettingsGroupSpec(
            key = "playing",
            entries = listOf(
                entry.choice(
                    key = "default-speed",
                    icon = Icons.Default.Speed,
                    title = stringResource(R.string.sheet_default_speed),
                    options = AppSettings.DEFAULT_SPEEDS.map { it to "${formatSpeed(it)}×" },
                    selected = appSettings.defaultSpeed,
                    onSelect = viewModel::setDefaultSpeed
                ),
                entry.choice(
                    key = "volume-boost",
                    icon = Icons.AutoMirrored.Filled.VolumeUp,
                    title = stringResource(R.string.sheet_volume_boost),
                    summary = stringResource(R.string.st_volume_boost_hint),
                    options = VolumeBooster.BOOST_PRESETS.map {
                        it to if (it == 100) stringResource(R.string.speed_normal) else "$it%"
                    },
                    selected = appSettings.volumeBoostPercent,
                    onSelect = viewModel::setVolumeBoostPercent
                ),
                entry.switch(
                    key = "autoplay-next",
                    icon = Icons.Default.SkipNext,
                    title = stringResource(R.string.sheet_autoplay_next),
                    summary = stringResource(R.string.set_next_hint),
                    checked = appSettings.autoPlayNext,
                    onCheckedChange = viewModel::setAutoPlayNext
                ),
                entry.switch(
                    key = "skip-button",
                    icon = Icons.Default.FastForward,
                    title = stringResource(R.string.sheet_skip_button),
                    summary = stringResource(R.string.set_skip_hint),
                    checked = appSettings.showSkipButton,
                    onCheckedChange = viewModel::setShowSkipButton
                ),
                entry.switch(
                    key = "background-playback",
                    icon = Icons.Default.NotificationsActive,
                    title = stringResource(R.string.st_background_playback),
                    summary = stringResource(R.string.set_background_hint),
                    checked = appSettings.keepPlayingInBackground,
                    onCheckedChange = viewModel::setKeepPlayingInBackground
                )
            )
        ),
        if (viewModel.isSmoothMotionSupported) {
            SettingsGroupSpec(
                key = "smooth-motion",
                title = stringResource(R.string.st_smooth_motion),
                footer = stringResource(R.string.st_smooth_motion_footer),
                entries = listOfNotNull(
                    entry.switch(
                        key = "smooth-motion",
                        icon = Icons.Default.SlowMotionVideo,
                        title = stringResource(R.string.st_smooth_motion),
                        summary = stringResource(R.string.st_smooth_motion_hint),
                        checked = appSettings.smoothMotionEnabled,
                        onCheckedChange = viewModel::setSmoothMotionEnabled
                    ),
                    if (appSettings.smoothMotionEnabled) {
                        entry.choice(
                            key = "smooth-motion-fps",
                            icon = Icons.Default.Speed,
                            title = stringResource(R.string.st_smooth_motion_max_fps),
                            summary = stringResource(R.string.st_smooth_motion_max_fps_hint),
                            options = AppSettings.SMOOTH_MOTION_FPS_OPTIONS.map {
                                it to stringResource(R.string.st_smooth_motion_fps_val, it)
                            },
                            selected = appSettings.smoothMotionMaxFps,
                            onSelect = viewModel::setSmoothMotionMaxFps
                        )
                    } else {
                        null
                    }
                )
            )
        } else {
            null
        },
        SettingsGroupSpec(
            key = "pip",
            title = stringResource(R.string.st_group_pip),
            footer = stringResource(R.string.st_pip_footer),
            entries = listOf(
                entry.choice(
                    key = "pip-left",
                    icon = Icons.Default.PictureInPictureAlt,
                    title = stringResource(R.string.sheet_left_button),
                    options = PipAction.entries.map { it to stringResource(it.labelRes) },
                    selected = appSettings.pipLeftAction,
                    onSelect = viewModel::setPipLeftAction
                ),
                entry.choice(
                    key = "pip-right",
                    icon = Icons.Default.PictureInPictureAlt,
                    title = stringResource(R.string.sheet_right_button),
                    options = PipAction.entries.map { it to stringResource(it.labelRes) },
                    selected = appSettings.pipRightAction,
                    onSelect = viewModel::setPipRightAction
                )
            )
        )
    )
)

@Composable
internal fun qualityCategory(
    appSettings: AppSettings,
    dataUsed: Long,
    entry: EntryFactory,
    viewModel: SettingsViewModel
): SettingsCategory = SettingsCategory(
    key = "quality",
    title = stringResource(R.string.st_section_quality),
    icon = Icons.Default.HighQuality,
    cluster = 1,
    status = when (val cap = appSettings.streamMaxHeight) {
        0 -> stringResource(R.string.set_quality_4k)
        2160 -> stringResource(R.string.src_up_to_quality, stringResource(R.string.q_2160p))
        else -> stringResource(R.string.src_up_to_quality, "${cap}p")
    },
    groups = listOf(
        SettingsGroupSpec(
            key = "stream-quality",
            entries = listOf(
                entry.choice(
                    key = "stream-cap",
                    icon = Icons.Default.HighQuality,
                    title = stringResource(R.string.set_best_quality),
                    summary = stringResource(R.string.set_best_quality_hint),
                    options = AppSettings.STREAM_CAPS.map {
                        it to when (it) {
                            0 -> stringResource(R.string.st_stream_cap_none)
                            2160 -> stringResource(R.string.q_2160p)
                            else -> "${it}p"
                        }
                    },
                    selected = appSettings.streamMaxHeight,
                    onSelect = viewModel::setStreamMaxHeight
                )
            )
        ),
        SettingsGroupSpec(
            key = "mobile-data",
            title = stringResource(R.string.set_mobile),
            footer = stringResource(R.string.st_data_mobile_used, formatBytes(dataUsed)),
            entries = listOf(
                entry.switch(
                    key = "metered-warn",
                    icon = Icons.Default.DataUsage,
                    title = stringResource(R.string.st_data_mobile_warn),
                    summary = stringResource(R.string.set_mobile_ask_hint),
                    checked = appSettings.warnBeforeMeteredStream,
                    onCheckedChange = viewModel::setWarnBeforeMeteredStream
                ),
                entry.choice(
                    key = "metered-cap",
                    icon = Icons.Default.HighQuality,
                    title = stringResource(R.string.set_mobile_quality),
                    summary = stringResource(R.string.st_data_mobile_cap_hint),
                    options = AppSettings.METERED_CAPS.map { it to if (it == 0) stringResource(R.string.st_data_mobile_remember_none) else "${it}p" },
                    selected = appSettings.meteredMaxHeight,
                    onSelect = viewModel::setMeteredMaxHeight
                )
            )
        )
    )
)
