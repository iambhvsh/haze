package `in`.iambhvsh.haze.presentation.settings

import android.content.Context
import android.net.Uri
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.backup.BackupFormatException
import `in`.iambhvsh.haze.data.backup.RestoreSummary
import `in`.iambhvsh.haze.data.downloads.DownloadStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal fun openOutputStream(context: Context, uri: Uri) =
    context.contentResolver.openOutputStream(uri) ?: error("No output stream for $uri")

internal fun openInputStream(context: Context, uri: Uri) =
    context.contentResolver.openInputStream(uri) ?: error("No input stream for $uri")

internal fun formatRestoreSummary(context: Context, summary: RestoreSummary): String =
    buildList {
        if (summary.watchLater > 0) add(context.getString(R.string.restore_saved, summary.watchLater))
        if (summary.progress > 0) add(context.getString(R.string.restore_progress, summary.progress))
        if (summary.hidden > 0) add(context.getString(R.string.restore_hidden, summary.hidden))
        if (summary.lists > 0) add(context.getString(R.string.restore_lists, summary.lists))
    }.let { parts ->
        if (parts.isEmpty()) context.getString(R.string.st_restored_settings)
        else context.getString(R.string.st_restored_counts, parts.joinToString(", "))
    }

internal fun fileJobErrorMessage(context: Context, error: Throwable, fallback: String): String =
    (error as? BackupFormatException)?.let { context.getString(it.resId) } ?: fallback

internal suspend fun loadStorageState(downloadStorage: DownloadStorage): SettingsViewModel.StorageState =
    withContext(Dispatchers.IO) {
        SettingsViewModel.StorageState(
            volumes = downloadStorage.volumes(),
            currentRoot = downloadStorage.currentRoot().absolutePath,
            downloadsBytes = downloadStorage.downloadsSize(),
            chosenMissing = downloadStorage.chosenVolumeMissing()
        )
    }
