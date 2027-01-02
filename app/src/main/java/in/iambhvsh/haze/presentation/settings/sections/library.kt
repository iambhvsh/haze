package `in`.iambhvsh.haze.presentation.settings.sections

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.HistoryToggleOff
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.settings.AppSettings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import `in`.iambhvsh.haze.presentation.settings.EntryFactory
import `in`.iambhvsh.haze.presentation.settings.SettingsCategory
import `in`.iambhvsh.haze.presentation.settings.SettingsGroupSpec
import `in`.iambhvsh.haze.presentation.settings.SettingsViewModel

/** Date for suggested file names, e.g. 2026-09-27 or 2026-09-27-1715. */
internal fun fileDate(withTime: Boolean = false): String =
    SimpleDateFormat(if (withTime) "yyyy-MM-dd-HHmm" else "yyyy-MM-dd", Locale.US).format(Date())

@Composable
internal fun notificationsCategory(
    appSettings: AppSettings,
    entry: EntryFactory,
    viewModel: SettingsViewModel
): SettingsCategory = SettingsCategory(
    key = "notifications",
    title = stringResource(R.string.st_group_notifications),
    icon = Icons.Default.Notifications,
    cluster = 3,
    status = stringResource(if (appSettings.episodeNotifications) R.string.set_stat_episodes_on else R.string.set_stat_episodes_off),
    groups = listOf(
        SettingsGroupSpec(
            key = "notifications",
            entries = listOf(
                entry.switch(
                    key = "episode-notifications",
                    icon = Icons.Default.Notifications,
                    title = stringResource(R.string.st_episode_notify),
                    summary = stringResource(R.string.set_new_episode_hint),
                    checked = appSettings.episodeNotifications,
                    onCheckedChange = viewModel::setEpisodeNotifications
                )
            )
        )
    )
)

@Composable
internal fun libraryCategory(
    appSettings: AppSettings,
    hasKidsLock: Boolean,
    hiddenTitleCount: Int,
    isWorking: Boolean,
    entry: EntryFactory,
    viewModel: SettingsViewModel,
    onOpenProfiles: () -> Unit,
    onEditKidsLock: () -> Unit,
    onExportBackup: () -> Unit,
    onRestoreBackup: () -> Unit,
    onConfirmClearHistory: () -> Unit
): SettingsCategory = SettingsCategory(
    key = "library",
    title = stringResource(R.string.st_cat_library),
    icon = Icons.Default.VideoLibrary,
    cluster = 3,
    status = stringResource(R.string.set_stat_library),
    busy = isWorking,
    groups = listOf(
        SettingsGroupSpec(
            key = "profiles",
            entries = listOf(
                entry.navigation(
                    key = "profiles",
                    icon = Icons.Default.People,
                    title = stringResource(R.string.st_profiles),
                    summary = stringResource(R.string.st_profiles_hint),
                    onClick = onOpenProfiles
                ),
                entry.navigation(
                    key = "kids-lock",
                    icon = Icons.Default.Lock,
                    title = stringResource(R.string.st_kids_lock),
                    summary = stringResource(if (hasKidsLock) R.string.st_kids_lock_hint_on else R.string.st_kids_lock_hint_off),
                    terms = listOf(stringResource(R.string.pf_kids), stringResource(R.string.pin_title)),
                    onClick = onEditKidsLock
                )
            )
        ),
        SettingsGroupSpec(
            key = "backup",
            title = stringResource(R.string.st_library),
            entries = listOf(
                entry.navigation(
                    key = "backup",
                    icon = Icons.Default.Backup,
                    title = stringResource(R.string.st_backup),
                    summary = stringResource(R.string.st_backup_hint),
                    enabled = !isWorking,
                    onClick = onExportBackup
                ),
                entry.navigation(
                    key = "restore",
                    icon = Icons.Default.Restore,
                    title = stringResource(R.string.st_restore),
                    summary = stringResource(R.string.st_merge_note),
                    enabled = !isWorking,
                    onClick = onRestoreBackup
                )
            )
        ),
        SettingsGroupSpec(
            key = "history",
            title = stringResource(R.string.st_history),
            entries = listOfNotNull(
                entry.switch(
                    key = "pause-history",
                    icon = Icons.Default.HistoryToggleOff,
                    title = stringResource(R.string.st_pause_history),
                    summary = stringResource(R.string.st_pause_history_hint),
                    checked = appSettings.pauseWatchHistory,
                    onCheckedChange = viewModel::setPauseWatchHistory
                ),
                if (hiddenTitleCount > 0) {
                    entry.navigation(
                        key = "show-hidden",
                        icon = Icons.Default.VisibilityOff,
                        title = stringResource(R.string.st_show_hidden),
                        summary = stringResource(R.string.count_hidden, hiddenTitleCount),
                        onClick = viewModel::unhideAllTitles
                    )
                } else {
                    null
                },
                entry.navigation(
                    key = "clear-history",
                    icon = Icons.Default.History,
                    title = stringResource(R.string.st_clear_history),
                    summary = stringResource(R.string.pf_this_history),
                    onClick = onConfirmClearHistory
                )
            )
        )
    )
)
