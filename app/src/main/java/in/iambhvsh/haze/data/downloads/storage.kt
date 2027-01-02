package `in`.iambhvsh.haze.data.downloads

import android.content.Context
import android.content.SharedPreferences
import android.os.Environment
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.coroutineContext

/**
 * Manages download storage location (internal or removable volume).
 * Media3 opens the cache folder once per process, so changes take effect after [moveTo] + restart.
 */
@Singleton
class DownloadStorage @Inject constructor(
    @ApplicationContext private val context: Context,
    private val prefs: SharedPreferences
) {
    data class Volume(val root: File, val removable: Boolean, val freeBytes: Long, val totalBytes: Long)

    fun volumes(): List<Volume> =
        context.getExternalFilesDirs(null).filterNotNull()
            .filter { runCatching { Environment.getExternalStorageState(it) == Environment.MEDIA_MOUNTED }.getOrDefault(false) }
            .map { dir ->
                Volume(
                    root = dir,
                    removable = runCatching { Environment.isExternalStorageRemovable(dir) }.getOrDefault(false),
                    freeBytes = dir.usableSpace,
                    totalBytes = dir.totalSpace
                )
            }
            .ifEmpty { listOf(Volume(primaryRoot(), removable = false, freeBytes = primaryRoot().usableSpace, totalBytes = primaryRoot().totalSpace)) }

    /** Falls back to internal storage if the chosen removable volume is unmounted. */
    fun currentRoot(): File {
        val chosen = prefs.getString(KEY_ROOT, null)?.let(::File) ?: return primaryRoot()
        return volumes().firstOrNull { it.root.absolutePath == chosen.absolutePath }?.root ?: primaryRoot()
    }

    fun chosenVolumeMissing(): Boolean {
        val chosen = prefs.getString(KEY_ROOT, null) ?: return false
        return volumes().none { it.root.absolutePath == chosen }
    }

    fun downloadDirectory(): File = File(currentRoot(), DIRECTORY)

    fun downloadsSize(): Long = downloadDirectory().walkTopDown().filter { it.isFile }.sumOf { it.length() }

    /**
     * Moves downloads to [target], committing the new root before deleting the source.
     * Requires downloads paused and an app restart afterwards.
     */
    suspend fun moveTo(target: Volume, onProgress: (copied: Long, total: Long) -> Unit) = withContext(Dispatchers.IO) {
        val source = downloadDirectory()
        val destination = File(target.root, DIRECTORY)
        if (source.absolutePath == destination.absolutePath) return@withContext
        val files = if (source.exists()) source.walkTopDown().filter { it.isFile }.toList() else emptyList()
        val total = files.sumOf { it.length() }
        if (total + SPACE_MARGIN_BYTES > target.root.usableSpace) {
            throw IOException("Not enough space")
        }

        val staging = File(target.root, "$DIRECTORY.moving")
        staging.deleteRecursively()
        var copied = 0L
        try {
            for (file in files) {
                coroutineContext.ensureActive()
                val out = File(staging, file.relativeTo(source).path)
                out.parentFile?.mkdirs()
                file.inputStream().use { input ->
                    out.outputStream().use { output ->
                        val buffer = ByteArray(COPY_BUFFER_BYTES)
                        while (true) {
                            val read = input.read(buffer)
                            if (read < 0) break
                            output.write(buffer, 0, read)
                            copied += read
                            onProgress(copied, total)
                        }
                    }
                }
            }
            staging.mkdirs()
            // A leftover folder from an earlier move to this volume would mix two caches.
            destination.deleteRecursively()
            if (!staging.renameTo(destination)) throw IOException("Could not finish moving downloads")
        } catch (error: Throwable) {
            staging.deleteRecursively()
            throw error
        }
        // Commit synchronously so the restart immediately opens the new folder.
        val isPrimary = target.root.absolutePath == primaryRoot().absolutePath
        val saved = prefs.edit().apply {
            if (isPrimary) remove(KEY_ROOT) else putString(KEY_ROOT, target.root.absolutePath)
        }.commit()
        if (!saved) throw IOException("Could not save the new location")
        source.deleteRecursively()
        onProgress(total, total)
    }

    private fun primaryRoot(): File = context.getExternalFilesDir(null) ?: context.filesDir

    private companion object {
        const val DIRECTORY = "downloads"
        const val KEY_ROOT = "download_storage_root"
        const val COPY_BUFFER_BYTES = 256 * 1024
        const val SPACE_MARGIN_BYTES = 64L * 1024 * 1024
    }
}
