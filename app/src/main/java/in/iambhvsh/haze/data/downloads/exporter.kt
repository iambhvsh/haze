package `in`.iambhvsh.haze.data.downloads

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.cache.Cache
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.local.entity.DownloadEntity
import `in`.iambhvsh.haze.data.subtitles.SavedSubtitleRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

sealed interface ExportState {
    data object Idle : ExportState
    data class Progress(val downloadId: String, val percent: Int) : ExportState
    data class Success(val downloadId: String, val title: String, val uri: Uri) : ExportState
    data class Failed(val downloadId: String, val message: String) : ExportState
}

class ExportException(message: String) : IOException(message)

/**
 * Exports completed downloads from the cache to public `Downloads/Openstream`.
 * Encrypted HLS and split-audio master playlists are refused instead of producing broken files.
 */
@OptIn(UnstableApi::class)
@Singleton
class DownloadStorageExporter @Inject constructor(
    @ApplicationContext internal val context: Context,
    internal val cache: Cache,
    internal val json: Json,
    internal val savedSubtitles: SavedSubtitleRepository
) {
    private val _exportStates = MutableStateFlow<Map<String, ExportState>>(emptyMap())
    val exportStates: StateFlow<Map<String, ExportState>> = _exportStates.asStateFlow()

    private val inFlight = ConcurrentHashMap.newKeySet<String>()

    fun needsStoragePermission(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) !=
            PackageManager.PERMISSION_GRANTED

    suspend fun exportToStorage(download: DownloadEntity): Result<Uri> {
        val downloadId = download.downloadId
        if (!inFlight.add(downloadId)) {
            return Result.failure(ExportException(context.getString(R.string.dl_save_in_progress)))
        }
        try {
            return withContext(Dispatchers.IO) { export(download) }
        } finally {
            inFlight.remove(downloadId)
        }
    }

    private suspend fun export(download: DownloadEntity): Result<Uri> {
        val downloadId = download.downloadId
        var target: ExportTargetFile? = null
        return try {
            if (needsStoragePermission()) throw ExportException(context.getString(R.string.dl_storage_permission_needed))
            updateState(downloadId, ExportState.Progress(downloadId, 0))
            val dataSource = exportDataSourceFor(download)
            val plan = planExport(download, dataSource)

            val folder = sanitizeFileName(download.displayTitle.ifBlank { "Openstream" })
            val baseName = baseFileName(download, folder)
            target = createExportTargetFile(folder, "$baseName.${plan.extension}", plan.mimeType)
            target.outputStream.use { output ->
                when (plan) {
                    is ExportPlan.Progressive -> copyProgressive(download, dataSource, output) { percent ->
                        updateState(downloadId, ExportState.Progress(downloadId, percent))
                    }
                    is ExportPlan.Segments -> copySegments(plan, dataSource, output) { percent ->
                        updateState(downloadId, ExportState.Progress(downloadId, percent))
                    }
                }
            }
            target.finish()

            exportSubtitles(download, folder, baseName)
            updateState(downloadId, ExportState.Success(downloadId, download.displayTitle, target.uri))
            Result.success(target.uri)
        } catch (error: Exception) {
            target?.let { runCatching { it.discard() } }
            if (error is CancellationException) throw error
            Log.e(TAG, "Export failed for $downloadId", error)
            val message = (error as? ExportException)?.message ?: context.getString(R.string.dl_save_to_storage_failed)
            updateState(downloadId, ExportState.Failed(downloadId, message))
            Result.failure(error)
        }
    }

    fun deleteSaved(uri: String) {
        runCatching {
            val parsed = Uri.parse(uri)
            if (parsed.scheme == "file") {
                val file = File(parsed.path ?: return)
                val base = file.nameWithoutExtension
                file.delete()
                file.parentFile?.listFiles { sibling -> sibling.name.startsWith("$base.") }?.forEach { it.delete() }
                file.parentFile?.takeIf { it.list().isNullOrEmpty() }?.delete()
                return
            }
            val resolver = context.contentResolver
            var folder: String? = null
            var name: String? = null
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                resolver.query(
                    parsed,
                    arrayOf(MediaStore.MediaColumns.RELATIVE_PATH, MediaStore.MediaColumns.DISPLAY_NAME),
                    null, null, null
                )?.use { if (it.moveToFirst()) { folder = it.getString(0); name = it.getString(1) } }
            }
            resolver.delete(parsed, null, null)
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
            val base = name?.substringBeforeLast('.') ?: return
            val relativePath = folder ?: return
            // Subtitles were saved as "<video name>.<language>.<ext>" in the same folder.
            val escaped = base.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")
            resolver.delete(
                MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                "${MediaStore.MediaColumns.RELATIVE_PATH} = ? AND ${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ? ESCAPE '\\'",
                arrayOf(relativePath, "$escaped.%")
            )
        }.onFailure { Log.w(TAG, "Could not delete $uri", it) }
    }

    /** Cleans up pending MediaStore files left by killed processes (Android retains them for a week). */
    fun deleteAbandonedSaves() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R || inFlight.isNotEmpty()) return
        runCatching {
            val resolver = context.contentResolver
            val args = android.os.Bundle().apply {
                putInt(MediaStore.QUERY_ARG_MATCH_PENDING, MediaStore.MATCH_ONLY)
                putString(
                    android.content.ContentResolver.QUERY_ARG_SQL_SELECTION,
                    "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?"
                )
                putStringArray(
                    android.content.ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS,
                    arrayOf("${Environment.DIRECTORY_DOWNLOADS}/Openstream/%")
                )
            }
            resolver.query(MediaStore.Downloads.EXTERNAL_CONTENT_URI, arrayOf(MediaStore.MediaColumns._ID), args, null)
                ?.use { cursor ->
                    while (cursor.moveToNext()) {
                        resolver.delete(
                            android.content.ContentUris.withAppendedId(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cursor.getLong(0)),
                            null, null
                        )
                    }
                }
        }.onFailure { Log.w(TAG, "Could not clear unfinished saves", it) }
    }

    private fun updateState(downloadId: String, state: ExportState) {
        _exportStates.update { it + (downloadId to state) }
    }

    companion object {
        internal const val TAG = "DownloadStorageExporter"

        fun baseFileName(download: DownloadEntity, folder: String): String =
            if (download.mediaType == "movie") {
                if (download.year != null) "$folder (${download.year})" else folder
            } else {
                val code = String.format(Locale.US, "S%02dE%02d", download.season, download.episode)
                val name = download.episodeTitle?.takeIf { it.isNotBlank() }?.let { " - ${sanitizeFileName(it)}" }.orEmpty()
                "$folder - $code$name"
            }

        fun sanitizeFileName(name: String): String =
            name.replace(Regex("[\\\\/:*?\"<>|]"), "_")
                .replace(Regex("\\s+"), " ")
                .trim('.', ' ')
                .take(120)
                .ifBlank { "Untitled" }
    }
}
