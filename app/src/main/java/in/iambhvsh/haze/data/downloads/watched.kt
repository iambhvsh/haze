package `in`.iambhvsh.haze.data.downloads

import `in`.iambhvsh.haze.data.settings.AppSettingsStore
import `in`.iambhvsh.haze.data.settings.AutoDeleteWatched
import `in`.iambhvsh.haze.domain.model.DownloadStatus
import `in`.iambhvsh.haze.domain.repository.DownloadRepository
import `in`.iambhvsh.haze.domain.repository.WatchProgressRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.seconds

/** Deletes completed downloads after the configured [AutoDeleteWatched] delay. */
@Singleton
class WatchedDownloadCleaner @Inject constructor(
    private val appSettingsStore: AppSettingsStore,
    private val watchProgressRepository: WatchProgressRepository,
    private val downloadRepository: DownloadRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()
    private var started = false

    /** Starts watching; call once from HazeApp.onCreate. */
    @OptIn(kotlinx.coroutines.FlowPreview::class)
    fun start() {
        if (started) return
        started = true
        scope.launch {
            val finished = watchProgressRepository.allProgress()
                .map { rows -> rows.filter { it.completed }.map { Triple(it.tmdbId, it.season, it.episode) }.toSet() }
                .distinctUntilChanged()
            val setting = appSettingsStore.settings.map { it.autoDeleteWatched }.distinctUntilChanged()
            combine(setting, finished) { _, _ -> }
                .debounce(3.seconds)
                .collect { clean() }
        }
    }

    private suspend fun clean() {
        if (!mutex.tryLock()) return
        try {
            val delay = appSettingsStore.current.autoDeleteWatched.delayMs
            if (delay < 0) return
            val now = System.currentTimeMillis()
            val finishedAt = watchProgressRepository.allProgress().first()
                .filter { it.completed }
                // A movie has one entry whatever its season and episode say.
                .associate { progress ->
                    val key = if (progress.isMovie) "movie:${progress.tmdbId}" else "tv:${progress.tmdbId}:${progress.season}:${progress.episode}"
                    key to progress.updatedAt
                }
            val downloads = downloadRepository.getAllDownloads().first()
                .filter { it.status == DownloadStatus.COMPLETED }
            for (download in downloads) {
                val key = if (download.mediaType == "movie") {
                    "movie:${download.tmdbId}"
                } else {
                    "tv:${download.tmdbId}:${download.season}:${download.episode}"
                }
                val watchedAt = finishedAt[key] ?: continue
                if (now - watchedAt < delay) continue
                try {
                    downloadRepository.removeDownload(download.downloadId)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // One bad row never stops the rest.
                }
            }
        } finally {
            mutex.unlock()
        }
    }
}
