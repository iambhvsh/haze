package `in`.iambhvsh.haze.data.repository

import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadManager
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.domain.model.DownloadStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.time.Duration.Companion.seconds
import android.app.DownloadManager as SystemDownloadManager

private val PROGRESS_INTERVAL = 1.seconds

@OptIn(UnstableApi::class)
internal suspend fun DownloadRepositoryImpl.trackProgress() {
    var tick = 0
    while (true) {
        // Listeners fire on state changes only; byte progress has to be polled while running.
        media3.currentDownloads
            .filter { it.state == Download.STATE_DOWNLOADING }
            .forEach { download -> scope.launch { writeProgress(download, null) } }
        if (tick++ % 3 == 0) scope.launch { syncLegacySystemDownloads() }
        delay(PROGRESS_INTERVAL)
    }
}

@OptIn(UnstableApi::class)
internal suspend fun DownloadRepositoryImpl.writeProgress(download: Download, finalException: Exception?) {
    // Removing a saved download's cache copy reports it as removing; the row is the file now.
    if (download.state == Download.STATE_REMOVING) return
    if (dao.getDownloadById(download.request.id)?.isSavedFile == true) return
    val status = when (download.state) {
        Download.STATE_COMPLETED -> DownloadStatus.COMPLETED
        Download.STATE_FAILED -> DownloadStatus.FAILED
        Download.STATE_DOWNLOADING -> DownloadStatus.RUNNING
        Download.STATE_STOPPED -> DownloadStatus.PAUSED
        Download.STATE_QUEUED -> if (download.stopReason != Download.STOP_REASON_NONE) DownloadStatus.PAUSED else DownloadStatus.QUEUED
        else -> DownloadStatus.QUEUED
    }
    val progress = when {
        status == DownloadStatus.COMPLETED -> 100
        download.percentDownloaded < 0 -> 0
        else -> download.percentDownloaded.toInt().coerceIn(0, 100)
    }
    val error = finalException?.let { context.getString(R.string.player_source_stopped) }
        ?: if (status == DownloadStatus.FAILED) context.getString(R.string.dl_failed) else null
    if (finalException != null) Log.w(DownloadRepositoryImpl.TAG, "Download ${download.request.id} failed", finalException)
    // Read before the update: only a download that has just finished is saved to storage.
    val wasCompleted = status == DownloadStatus.COMPLETED &&
        dao.getDownloadById(download.request.id)?.status == DownloadStatus.COMPLETED
    dao.updateProgress(
        downloadId = download.request.id,
        status = status,
        progress = progress,
        downloadedBytes = download.bytesDownloaded,
        // HLS has no length up front (C.LENGTH_UNSET); once finished, what was fetched is the size.
        totalBytes = when {
            download.contentLength > 0 -> download.contentLength
            status == DownloadStatus.COMPLETED -> download.bytesDownloaded
            else -> 0L
        },
        errorMessage = error
    )

    // Only a download that has just finished; older ones are picked up at startup.
    if (status == DownloadStatus.COMPLETED && !wasCompleted) {
        val id = download.request.id
        scope.launch { saveToStorage(id) }
    }
}

@OptIn(UnstableApi::class)
private suspend fun DownloadRepositoryImpl.syncLegacySystemDownloads() {
    val legacy = dao.getAllDownloads().first().filter { !isMedia3Download(it.downloadId) }
    if (legacy.isEmpty()) return
    val query = SystemDownloadManager.Query().setFilterById(*legacy.map { it.downloadId.toLong() }.toLongArray())
    try {
        systemDownloads.query(query).use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getLong(cursor.getColumnIndexOrThrow(SystemDownloadManager.COLUMN_ID)).toString()
                val status = cursor.getInt(cursor.getColumnIndexOrThrow(SystemDownloadManager.COLUMN_STATUS))
                val done = cursor.getLong(cursor.getColumnIndexOrThrow(SystemDownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
                val total = cursor.getLong(cursor.getColumnIndexOrThrow(SystemDownloadManager.COLUMN_TOTAL_SIZE_BYTES))
                val progress = if (total > 0) ((done * 100) / total).toInt() else 0
                dao.updateProgress(id, status, progress, done, total, null)
            }
        }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        return
    }
}

/** Reconciles Room rows with Media3's download index once per launch to clear orphans and drift. */
@OptIn(UnstableApi::class)
internal suspend fun DownloadRepositoryImpl.reconcileWithMedia3() {
    awaitMedia3Initialized()
    val startedAt = System.currentTimeMillis()
    // Read the index before the rows: a download added in between then has its row too.
    val indexed = HashMap<String, Download>()
    media3.downloadIndex.getDownloads().use { cursor ->
        while (cursor.moveToNext()) cursor.download.let { indexed[it.request.id] = it }
    }
    val rows = dao.getAllDownloads().first().filter { isMedia3Download(it.downloadId) && !it.isSavedFile }
    val rowIds = rows.mapTo(HashSet()) { it.downloadId }

    indexed.values
        .filter { it.request.id !in rowIds && it.startTimeMs < startedAt }
        .forEach { orphan ->
            Log.i(DownloadRepositoryImpl.TAG, "Removing download ${orphan.request.id} that has no entry in the list")
            removeFromMedia3(orphan.request.id)
        }

    rows.filter { it.status != DownloadStatus.RESOLVING && it.dateAdded < startedAt && !resolutionJobs.containsKey(it.downloadId) }
        .forEach { row ->
            val download = indexed[row.downloadId]
            when {
                download != null -> writeProgress(download, null)
                row.status == DownloadStatus.FAILED -> Unit
                else -> dao.updateProgress(
                    row.downloadId, DownloadStatus.FAILED, 0, 0, 0,
                    if (row.status == DownloadStatus.COMPLETED) {
                        context.getString(R.string.dl_files_missing)
                    } else {
                        context.getString(R.string.dl_interrupted)
                    }
                )
            }
        }
}

@OptIn(UnstableApi::class)
private suspend fun DownloadRepositoryImpl.awaitMedia3Initialized() = withContext(Dispatchers.Main) {
    if (media3.isInitialized) return@withContext
    suspendCancellableCoroutine { continuation ->
        media3.addListener(object : DownloadManager.Listener {
            override fun onInitialized(downloadManager: DownloadManager) {
                downloadManager.removeListener(this)
                if (continuation.isActive) continuation.resume(Unit)
            }
        })
    }
}

internal suspend fun DownloadRepositoryImpl.recoverInterruptedResolutions() {
    dao.getAllDownloads().first()
        .filter { it.status == DownloadStatus.RESOLVING }
        .forEach { resolveAndStart(it.toDownloadTarget()) }
}
