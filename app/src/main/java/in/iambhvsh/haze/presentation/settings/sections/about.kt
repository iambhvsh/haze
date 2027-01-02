package `in`.iambhvsh.haze.presentation.settings.sections

import android.text.format.Formatter
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import `in`.iambhvsh.haze.BuildConfig
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.settings.AppSettings
import `in`.iambhvsh.haze.data.settings.CacheSize
import `in`.iambhvsh.haze.presentation.settings.EntryFactory
import `in`.iambhvsh.haze.presentation.settings.SettingEntry
import `in`.iambhvsh.haze.presentation.settings.SettingsCategory
import `in`.iambhvsh.haze.presentation.settings.SettingsGroupSpec
import `in`.iambhvsh.haze.presentation.settings.SettingsViewModel
import `in`.iambhvsh.haze.presentation.settings.components.AppRow
import `in`.iambhvsh.haze.presentation.settings.components.SpacePart
import `in`.iambhvsh.haze.presentation.settings.components.SpaceRow

/** GitHub issues page, where problems are reported and tracked. */
private const val COMMUNITY_URL = "https://github.com/iambhvsh/haze/issues"

@Composable
internal fun storageCategory(
    appSettings: AppSettings,
    cacheBytes: Long?,
    entry: EntryFactory,
    viewModel: SettingsViewModel
): SettingsCategory {
    val context = LocalContext.current
    return SettingsCategory(
        key = "storage",
        title = stringResource(R.string.tv_st_storage),
        icon = Icons.Default.Storage,
        cluster = 4,
        status = cacheBytes?.let { stringResource(R.string.set_stat_kept, Formatter.formatShortFileSize(context, it)) }
            ?: stringResource(R.string.st_cache_hint),
        groups = listOf(
            SettingsGroupSpec(
                key = "storage",
                entries = listOf(
                    cacheEntry(cacheBytes, appSettings.cacheSize.totalBytes, viewModel::clearCache),
                    entry.choice(
                        key = "cache-limit",
                        icon = Icons.Default.Storage,
                        title = stringResource(R.string.set_space_limit),
                        summary = stringResource(R.string.set_space_limit_hint),
                        options = CacheSize.entries.map { it to Formatter.formatShortFileSize(context, it.totalBytes) },
                        selected = appSettings.cacheSize,
                        onSelect = viewModel::setCacheSize
                    ),
                    entry.switch(
                        key = "preload-artwork",
                        icon = Icons.Default.Wifi,
                        title = stringResource(R.string.set_early_posters),
                        summary = stringResource(R.string.set_early_posters_hint),
                        checked = appSettings.preloadArtwork,
                        onCheckedChange = viewModel::setPreloadArtwork
                    )
                )
            )
        )
    )
}

/** What pictures and streamed video take up, out of what they may. */
@Composable
private fun cacheEntry(used: Long?, limit: Long, onClear: () -> Unit): SettingEntry {
    val context = LocalContext.current
    val title = stringResource(R.string.set_space_now)
    val action = stringResource(R.string.set_space_clear)
    val summary = used?.let { stringResource(R.string.set_space_used, Formatter.formatShortFileSize(context, it)) }
        ?: stringResource(R.string.st_cache_hint)
    val left = (limit - (used ?: 0)).coerceAtLeast(0)
    val whole = ((used ?: 0) + left).coerceAtLeast(1).toFloat()
    val scheme = MaterialTheme.colorScheme
    val parts = listOf(
        SpacePart((used ?: 0) / whole, scheme.primary, stringResource(R.string.set_space_taken, Formatter.formatShortFileSize(context, used ?: 0))),
        SpacePart(left / whole, scheme.surfaceContainerHighest, stringResource(R.string.set_space_left, Formatter.formatShortFileSize(context, left)))
    )
    return SettingEntry("clear-cache", Icons.Default.Image, action, summary) { index, count, modifier, highlight ->
        SpaceRow(index, count, Icons.Default.Image, title, stringResource(R.string.st_cache_hint), parts, action, enabled = (used ?: 0) > 0, onClear, modifier, highlight)
    }
}

@Composable
internal fun aboutCategory(
    crashCount: Int,
    isWorking: Boolean,
    entry: EntryFactory,
    viewModel: SettingsViewModel,
    onOpenUpdates: () -> Unit,
    onShowLicenses: () -> Unit,
    onExportDiagnostics: () -> Unit
): SettingsCategory {
    val uriHandler = LocalUriHandler.current
    return SettingsCategory(
        key = "about",
        title = stringResource(R.string.st_cat_about),
        icon = Icons.Default.Info,
        cluster = 4,
        status = stringResource(R.string.up_version_format, BuildConfig.VERSION_NAME),
        groups = listOf(
            SettingsGroupSpec(
                key = "support",
                entries = listOf(
                    stringResource(R.string.action_check_for_updates).let { title ->
                        val version = stringResource(R.string.up_version_format, BuildConfig.VERSION_NAME)
                        SettingEntry("check-updates", Icons.Default.SystemUpdate, title, summary = version) { index, count, modifier, highlight ->
                            AppRow(index, count, version, title, onOpenUpdates, modifier, highlight)
                        }
                    },
                    entry.navigation(
                        key = "report-problem",
                        icon = Icons.Default.Forum,
                        title = stringResource(R.string.st_report_problem),
                        summary = stringResource(R.string.st_report_problem_hint),
                        terms = listOf("GitHub", "issue", "bug", "help"),
                        onClick = { runCatching { uriHandler.openUri(COMMUNITY_URL) } }
                    ),
                    entry.navigation(
                        key = "licenses",
                        icon = Icons.Default.Gavel,
                        title = stringResource(R.string.st_licenses),
                        summary = stringResource(R.string.st_licenses_hint),
                        onClick = onShowLicenses
                    )
                )
            ),
            SettingsGroupSpec(
                key = "diagnostics",
                title = stringResource(R.string.st_group_support),
                footer = stringResource(R.string.up_version_build, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
                entries = listOfNotNull(
                    entry.navigation(
                        key = "export-diagnostics",
                        icon = Icons.Default.BugReport,
                        title = stringResource(R.string.st_export_diag),
                        summary = when (crashCount) {
                            0 -> stringResource(R.string.st_diag_hint)
                            1 -> stringResource(R.string.st_crash_include, 1)
                            else -> stringResource(R.string.st_crash_include_other, crashCount)
                        },
                        enabled = !isWorking,
                        onClick = onExportDiagnostics
                    ),
                    if (crashCount > 0) {
                        entry.navigation(
                            key = "clear-crashes",
                            icon = Icons.Default.DeleteSweep,
                            title = stringResource(R.string.st_clear_crash),
                            summary = stringResource(R.string.dl_stored_only_device),
                            onClick = viewModel::clearCrashReports
                        )
                    } else {
                        null
                    }
                )
            )
        )
    )
}
