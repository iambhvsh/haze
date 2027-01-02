package `in`.iambhvsh.haze.data.repository

import android.content.Context
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadManager
import androidx.media3.exoplayer.offline.DownloadService
import `in`.iambhvsh.haze.data.downloads.DownloadStorageExporter
import `in`.iambhvsh.haze.data.local.dao.DownloadDao
import `in`.iambhvsh.haze.data.local.entity.DownloadEntity
import `in`.iambhvsh.haze.data.service.HlsDownloadService
import `in`.iambhvsh.haze.data.settings.AppSettingsStore
import `in`.iambhvsh.haze.data.streaming.DownloadRequestHeaderStore
import `in`.iambhvsh.haze.data.subtitles.DownloadSubtitleSaver
import `in`.iambhvsh.haze.data.subtitles.SavedSubtitleRepository
import `in`.iambhvsh.haze.domain.model.DownloadStatus
import `in`.iambhvsh.haze.domain.model.DownloadTarget
import `in`.iambhvsh.haze.domain.model.VideoServer
import `in`.iambhvsh.haze.domain.repository.DownloadRepository
import `in`.iambhvsh.haze.domain.repository.SourcePreference
import `in`.iambhvsh.haze.domain.repository.StreamingRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton
import android.app.DownloadManager as SystemDownloadManager

/** Routes HLS and MP4 downloads through Media3 [DownloadManager]; legacy rows remain readable/removable. */
@OptIn(UnstableApi::class)
@Singleton
class DownloadRepositoryImpl @Inject constructor(
    @ApplicationContext internal val context: Context,
    internal val dao: DownloadDao,
    internal val media3: DownloadManager,
    internal val headerStore: DownloadRequestHeaderStore,
    internal val streamingRepository: StreamingRepository,
    @Named("StreamingClient") internal val client: OkHttpClient,
    internal val json: Json,
    internal val appSettings: AppSettingsStore,
    internal val savedSubtitles: SavedSubtitleRepository,
    internal val subtitleSaver: DownloadSubtitleSaver,
    internal val storageExporter: DownloadStorageExporter
) : DownloadRepository {

    internal val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    internal val resolutionJobs = ConcurrentHashMap<String, Job>()
    internal val resolutionSlots = Semaphore(MAX_PARALLEL_RESOLUTIONS)
    private val saveSlot = Semaphore(1)
    internal val systemDownloads by lazy {
        context.getSystemService(Context.DOWNLOAD_SERVICE) as? SystemDownloadManager
            ?: error("DownloadManager unavailable")
    }

    init {
        // Media3 calls listeners on the thread that created the manager (the main thread).
        media3.addListener(object : DownloadManager.Listener {
            override fun onDownloadChanged(manager: DownloadManager, download: Download, finalException: Exception?) {
                scope.launch { writeProgress(download, finalException) }
            }
        })
        scope.launch(Dispatchers.Main) { trackProgress() }
        scope.launch {
            try {
                reconcileWithMedia3()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Log.w(TAG, "Could not reconcile downloads", error)
            }
            recoverInterruptedResolutions()
            storageExporter.deleteAbandonedSaves()
            saveFinishedToStorage()
        }
    }

    override fun getAllDownloads(): Flow<List<DownloadEntity>> = dao.getAllDownloads()

    override fun getDownloadByContent(tmdbId: Int, season: Int, episode: Int, mediaType: String): Flow<DownloadEntity?> =
        dao.getDownloadByContent(tmdbId, season, episode, mediaType)

    override fun getDownloadsForTitle(tmdbId: Int, mediaType: String): Flow<List<DownloadEntity>> =
        dao.getDownloadsForTitle(tmdbId, mediaType)

    override suspend fun download(server: VideoServer, target: DownloadTarget) {
        check(server.isDownloadable) { "${server.name} does not support downloads" }
        resolutionJobs.remove(target.id)?.cancel()
        // App scope so leaving the player does not leave an orphaned "Queued" row.
        val job = scope.async { startDownload(server, target) }
        resolutionJobs[target.id] = job
        job.invokeOnCompletion { resolutionJobs.remove(target.id, job) }
        job.await()
    }

    override fun enqueue(targets: List<DownloadTarget>, preference: SourcePreference?) {
        targets.forEach { target ->
            scope.launch {
                val existing = dao.getDownloadById(target.id)
                if (existing != null && (existing.status == DownloadStatus.COMPLETED || DownloadStatus.isActive(existing.status))) {
                    return@launch
                }
                // Paused: carry on from where it stopped instead of starting over.
                if (existing?.status == DownloadStatus.PAUSED) {
                    resume(existing.downloadId)
                    return@launch
                }
                dao.insertDownload(placeholderDownload(target))
                resolveAndStart(target, preference)
            }
        }
    }

    override fun pause(downloadId: String) {
        if (!isMedia3Download(downloadId)) return
        DownloadService.sendSetStopReason(context, HlsDownloadService::class.java, downloadId, STOP_REASON_PAUSED, false)
    }

    override fun resume(downloadId: String) {
        if (!isMedia3Download(downloadId)) return
        DownloadService.sendSetStopReason(context, HlsDownloadService::class.java, downloadId, Download.STOP_REASON_NONE, false)
    }

    override fun retry(downloadId: String) {
        scope.launch {
            val entity = dao.getDownloadById(downloadId) ?: return@launch
            val target = entity.toDownloadTarget()
            if (downloadId != target.id) removeEntry(downloadId)
            removeFromMedia3(target.id)
            dao.insertDownload(placeholderDownload(target))
            resolveAndStart(target)
        }
    }

    override suspend fun removeDownload(downloadId: String) {
        val entity = dao.getDownloadById(downloadId)
        subtitleSaver.cancel(downloadId)
        removeEntry(downloadId)
        if (entity != null) {
            try {
                savedSubtitles.deleteAll(entity.mediaType, entity.tmdbId, entity.season, entity.episode)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Log.w(TAG, "Could not delete saved subtitles for $downloadId", error)
            }
        }
    }

    private suspend fun removeEntry(downloadId: String) {
        resolutionJobs.remove(downloadId)?.cancel()
        dao.getDownloadById(downloadId)?.takeIf { it.isSavedFile }?.let { deleteSavedFile(it.uri) }
        if (isMedia3Download(downloadId)) {
            removeFromMedia3(downloadId)
        } else {
            runCatching { systemDownloads.remove(downloadId.toLong()) }
        }
        dao.deleteDownloadById(downloadId)
    }

    override suspend fun getPlaybackUri(downloadId: String): String? {
        val entity = dao.getDownloadById(downloadId) ?: return null
        if (isMedia3Download(downloadId)) return entity.uri // Served from the download cache.
        return runCatching { systemDownloads.getUriForDownloadedFile(downloadId.toLong())?.toString() }
            .getOrNull() ?: entity.uri
    }

    override suspend fun getPlaybackMimeType(downloadId: String): String? {
        if (!isMedia3Download(downloadId) || dao.getDownloadById(downloadId)?.isSavedFile != false) return null
        return withContext(Dispatchers.IO) {
            runCatching { media3.downloadIndex.getDownload(downloadId)?.request?.mimeType }.getOrNull()
        }
    }

    override fun saveFinishedToStorage() {
        scope.launch {
            dao.getAllDownloads().first()
                .filter { it.status == DownloadStatus.COMPLETED && isMedia3Download(it.downloadId) && !it.isSavedFile }
                .forEach { saveToStorage(it.downloadId) }
        }
    }

    /** Exports finished cache downloads to Downloads/Haze, falling back to cache on failure. */
    internal suspend fun saveToStorage(downloadId: String) = saveSlot.withPermit {
        val entity = dao.getDownloadById(downloadId)
            ?.takeIf { it.status == DownloadStatus.COMPLETED && !it.isSavedFile } ?: return@withPermit
        storageExporter.exportToStorage(entity).onSuccess { uri ->
            // Deleted meanwhile: the file has nothing to belong to.
            if (dao.getDownloadById(downloadId) == null) {
                deleteSavedFile(uri.toString())
                return@onSuccess
            }
            dao.updateUri(downloadId, uri.toString())
            removeFromMedia3(downloadId)
        }
    }

    private fun deleteSavedFile(uri: String) = storageExporter.deleteSaved(uri)

    internal suspend fun removeFromMedia3(downloadId: String) = withContext(Dispatchers.Main) {
        runCatching {
            DownloadService.sendRemoveDownload(context, HlsDownloadService::class.java, downloadId, false)
        }.onFailure { media3.removeDownload(downloadId) }
    }

    internal companion object {
        const val TAG = "Downloads"
        const val STOP_REASON_PAUSED = 1
        const val MAX_PARALLEL_RESOLUTIONS = 2
    }
}
