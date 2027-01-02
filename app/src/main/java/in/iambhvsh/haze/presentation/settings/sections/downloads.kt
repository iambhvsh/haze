package `in`.iambhvsh.haze.presentation.settings.sections

import android.text.format.Formatter
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoDelete
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.SdCard
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.settings.AppSettings
import `in`.iambhvsh.haze.data.settings.AutoDeleteWatched
import `in`.iambhvsh.haze.presentation.settings.EntryFactory
import `in`.iambhvsh.haze.presentation.settings.SettingEntry
import `in`.iambhvsh.haze.presentation.settings.SettingsCategory
import `in`.iambhvsh.haze.presentation.settings.SettingsGroupSpec
import `in`.iambhvsh.haze.presentation.settings.SettingsViewModel
import `in`.iambhvsh.haze.presentation.settings.subtitleLanguagesSummary
import `in`.iambhvsh.haze.presentation.settings.components.NavigationRow
import `in`.iambhvsh.haze.presentation.settings.components.SpacePart
import `in`.iambhvsh.haze.presentation.settings.components.SpaceRow

@Composable
internal fun downloadsCategory(
    appSettings: AppSettings,
    storage: SettingsViewModel.StorageState?,
    storageMoveActive: Boolean,
    entry: EntryFactory,
    viewModel: SettingsViewModel,
    onPickStorage: () -> Unit,
    onPickSubtitleLanguages: () -> Unit
): SettingsCategory {
    val context = LocalContext.current
    return SettingsCategory(
        key = "downloads",
        title = stringResource(R.string.dl_title),
        icon = Icons.Default.Download,
        cluster = 2,
        status = storage?.downloadsBytes?.takeIf { it > 0 }?.let {
            stringResource(R.string.set_stat_kept, Formatter.formatShortFileSize(context, it))
        } ?: stringResource(R.string.dl_nothing_yet),
        groups = listOf(
            SettingsGroupSpec(
                key = "downloads",
                entries = listOf(
                    storageEntry(storage, enabled = !storageMoveActive, onChange = onPickStorage),
                    entry.choice(
                        key = "download-quality",
                        icon = Icons.Default.HighQuality,
                        title = stringResource(R.string.sheet_quality),
                        summary = stringResource(R.string.set_download_quality_hint),
                        options = AppSettings.DOWNLOAD_HEIGHTS.map { it to "${it}p" },
                        selected = appSettings.downloadMaxHeight,
                        onSelect = viewModel::setDownloadMaxHeight
                    ),
                    entry.navigation(
                        key = "download-subtitles",
                        icon = Icons.Default.ClosedCaption,
                        title = stringResource(R.string.player_subtitles),
                        summary = stringResource(R.string.dl_saved_suffix, subtitleLanguagesSummary(appSettings.subtitleDownloadLanguages)),
                        onClick = onPickSubtitleLanguages
                    )
                )
            ),
            SettingsGroupSpec(
                key = "downloading",
                title = stringResource(R.string.st_group_downloading),
                entries = listOf(
                    entry.switch(
                        key = "wifi-only",
                        icon = Icons.Default.Wifi,
                        title = stringResource(R.string.dl_wifi_only),
                        summary = stringResource(R.string.action_wait_for_unmetered),
                        checked = appSettings.wifiOnlyDownloads,
                        onCheckedChange = viewModel::setWifiOnlyDownloads
                    ),
                    entry.switch(
                        key = "charging-only",
                        icon = Icons.Default.BatteryChargingFull,
                        title = stringResource(R.string.st_charging_only),
                        summary = stringResource(R.string.st_charging_only_hint),
                        checked = appSettings.chargingOnlyDownloads,
                        onCheckedChange = viewModel::setChargingOnlyDownloads
                    )
                )
            ),
            SettingsGroupSpec(
                key = "smart-downloads",
                title = stringResource(R.string.set_auto_download),
                entries = listOf(
                    entry.switch(
                        key = "smart-downloads",
                        icon = Icons.Default.Download,
                        title = stringResource(R.string.set_auto_download),
                        summary = stringResource(R.string.set_auto_download_hint),
                        checked = appSettings.smartDownloads,
                        onCheckedChange = viewModel::setSmartDownloads
                    ),
                    entry.choice(
                        key = "smart-ahead",
                        icon = Icons.Default.HighQuality,
                        title = stringResource(R.string.set_auto_download_count),
                        options = AppSettings.SMART_AHEAD_OPTIONS.map { it to it.toString() },
                        selected = appSettings.smartKeepAhead,
                        onSelect = viewModel::setSmartKeepAhead
                    )
                )
            ),
            SettingsGroupSpec(
                key = "cleanup",
                title = stringResource(R.string.st_group_cleanup),
                entries = listOf(
                    entry.choice(
                        key = "auto-delete",
                        icon = Icons.Default.AutoDelete,
                        title = stringResource(R.string.st_auto_delete),
                        summary = stringResource(R.string.st_auto_delete_hint),
                        options = AutoDeleteWatched.entries.map { it to stringResource(autoDeleteLabel(it)) },
                        selected = appSettings.autoDeleteWatched,
                        onSelect = viewModel::setAutoDeleteWatched
                    )
                )
            )
        )
    )
}

private fun autoDeleteLabel(mode: AutoDeleteWatched): Int = when (mode) {
    AutoDeleteWatched.OFF -> R.string.misc_off
    AutoDeleteWatched.AFTER_WATCHING -> R.string.st_auto_delete_now
    AutoDeleteWatched.AFTER_DAY -> R.string.st_auto_delete_day
    AutoDeleteWatched.AFTER_WEEK -> R.string.st_auto_delete_week
}

/** Where downloads are now, or a warning when that SD card is out. */
@Composable
private fun storageSummary(storage: SettingsViewModel.StorageState?): String {
    val context = LocalContext.current
    storage ?: return stringResource(R.string.st_storage_internal)
    if (storage.chosenMissing) return stringResource(R.string.st_storage_missing)
    val volume = storage.volumes.firstOrNull { it.root.absolutePath == storage.currentRoot }
    val name = stringResource(if (volume?.removable == true) R.string.st_storage_sd else R.string.st_storage_internal)
    return volume?.let {
        "$name · " + stringResource(
            R.string.st_storage_free,
            Formatter.formatShortFileSize(context, it.freeBytes),
            Formatter.formatShortFileSize(context, it.totalBytes)
        )
    } ?: name
}

/** How full the place downloads go to is. Plain words while it is being measured, or when its card is out. */
@Composable
private fun storageEntry(storage: SettingsViewModel.StorageState?, enabled: Boolean, onChange: () -> Unit): SettingEntry {
    val context = LocalContext.current
    val volume = storage?.volumes?.firstOrNull { it.root.absolutePath == storage.currentRoot }
    val icon = if (volume?.removable == true) Icons.Default.SdCard else Icons.Default.Smartphone
    val title = stringResource(R.string.st_storage_location)
    val summary = storageSummary(storage)
    val terms = listOf(stringResource(R.string.st_storage_sd), stringResource(R.string.st_storage_internal))
    if (storage == null || volume == null || volume.totalBytes <= 0 || storage.chosenMissing) {
        return SettingEntry("storage-location", icon, title, summary, terms = terms) { index, count, modifier, highlight ->
            NavigationRow(index, count, icon, title, summary, onChange, modifier, enabled, highlight = highlight)
        }
    }
    fun size(bytes: Long) = Formatter.formatShortFileSize(context, bytes)
    val total = volume.totalBytes.toFloat()
    val other = (volume.totalBytes - volume.freeBytes - storage.downloadsBytes).coerceAtLeast(0)
    val scheme = MaterialTheme.colorScheme
    val parts = listOf(
        SpacePart(storage.downloadsBytes / total, scheme.primary, stringResource(R.string.set_space_downloads, size(storage.downloadsBytes))),
        SpacePart(other / total, scheme.outline, stringResource(R.string.set_space_other, size(other))),
        SpacePart(volume.freeBytes / total, scheme.surfaceContainerHighest, stringResource(R.string.set_space_free, size(volume.freeBytes)))
    )
    val where = stringResource(if (volume.removable) R.string.st_storage_sd else R.string.st_storage_internal)
    val action = stringResource(R.string.set_space_change)
    return SettingEntry("storage-location", icon, title, summary, terms = terms) { index, count, modifier, highlight ->
        SpaceRow(index, count, icon, title, where, parts, action, enabled, onChange, modifier, highlight)
    }
}
