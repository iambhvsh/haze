package `in`.iambhvsh.haze.data.downloads

import android.content.ContentValues
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import `in`.iambhvsh.haze.data.local.entity.DownloadEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.OutputStream
import java.util.Locale

private val SUBTITLE_MIME_TYPES = mapOf(
    "srt" to "application/x-subrip",
    "vtt" to "text/vtt",
    "ass" to "text/x-ssa",
    "ssa" to "text/x-ssa"
)

internal class ExportTargetFile(
    val uri: Uri,
    val outputStream: OutputStream,
    val finish: () -> Unit,
    val discard: () -> Unit
)

@OptIn(UnstableApi::class)
internal suspend fun DownloadStorageExporter.exportSubtitles(
    download: DownloadEntity,
    folder: String,
    baseName: String
) {
    try {
        val saved = savedSubtitles.observe(download.mediaType, download.tmdbId, download.season, download.episode).first()
        saved.forEachIndexed { index, subtitle ->
            val source = savedSubtitles.fileFor(download.mediaType, download.tmdbId, download.season, download.episode, subtitle)
            if (!source.exists()) return@forEachIndexed
            val language = subtitle.language?.takeIf { it.isNotBlank() } ?: "und"
            val extension = source.extension.lowercase(Locale.US).ifEmpty { "srt" }
            // Two subtitles in one language keep apart instead of overwriting each other.
            val suffix = if (saved.count { (it.language ?: "und") == language } > 1) ".${index + 1}" else ""
            val target = createExportTargetFile(
                folder,
                "$baseName.$language$suffix.$extension",
                SUBTITLE_MIME_TYPES[extension] ?: "text/plain"
            )
            try {
                source.inputStream().use { input -> target.outputStream.use { input.copyTo(it) } }
                target.finish()
            } catch (error: Exception) {
                runCatching { target.discard() }
                throw error
            }
        }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        Log.w(DownloadStorageExporter.TAG, "Could not save subtitles for ${download.downloadId}", error)
    }
}

@OptIn(UnstableApi::class)
internal fun DownloadStorageExporter.createExportTargetFile(
    folder: String,
    fileName: String,
    mimeType: String
): ExportTargetFile {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/Haze/$folder")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: throw IOException("Could not create $fileName in Downloads")
        val output = try {
            resolver.openOutputStream(uri, "w") ?: throw IOException("Could not open $uri")
        } catch (error: Exception) {
            runCatching { resolver.delete(uri, null, null) }
            throw error
        }
        return ExportTargetFile(
            uri = uri,
            outputStream = output,
            finish = {
                resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
            },
            discard = {
                runCatching { output.close() }
                resolver.delete(uri, null, null)
            }
        )
    }
    @Suppress("DEPRECATION")
    val directory = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "Haze/$folder")
    if (!directory.exists() && !directory.mkdirs()) throw IOException("Could not create $directory")
    val file = File(directory, fileName)
    val output = FileOutputStream(file)
    return ExportTargetFile(
        uri = Uri.fromFile(file),
        outputStream = output,
        finish = { MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), arrayOf(mimeType), null) },
        discard = {
            runCatching { output.close() }
            file.delete()
        }
    )
}
