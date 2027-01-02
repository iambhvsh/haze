package `in`.iambhvsh.haze.data.downloads

import android.content.Context
import android.net.ConnectivityManager
import `in`.iambhvsh.haze.data.remote.model.EpisodeDto
import `in`.iambhvsh.haze.data.settings.AppSettingsStore
import `in`.iambhvsh.haze.domain.model.DownloadStatus
import `in`.iambhvsh.haze.domain.model.DownloadTarget
import `in`.iambhvsh.haze.domain.model.WatchProgress
import `in`.iambhvsh.haze.domain.repository.AnimeRepository
import `in`.iambhvsh.haze.domain.repository.DownloadRepository
import `in`.iambhvsh.haze.domain.repository.WatchProgressRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.seconds

/**
 * Keeps the next few unwatched episodes of active shows offline and removes smart rows once
 * watched. Manual downloads (`isSmart == false`) are untouched.
 */
@Singleton
class SmartDownloads @Inject constructor(
    private val appSettingsStore: AppSettingsStore,
    private val watchProgressRepository: WatchProgressRepository,
    private val downloadRepository: DownloadRepository,
    private val animeRepository: AnimeRepository,
    @ApplicationContext private val context: Context
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()
    private var started = false

    @OptIn(kotlinx.coroutines.FlowPreview::class)
    fun start() {
        if (started) return
        started = true
        scope.launch {
            // Ignore per-second position updates so playback does not trigger repeated TMDB calls.
            val watched = watchProgressRepository.allProgress()
                .map { rows -> rows.map { listOf(it.tmdbId, it.season, it.episode, it.completed) }.toSet() }
                .distinctUntilChanged()
            val smartSettings = appSettingsStore.settings
                .map { it.smartDownloads to it.smartKeepAhead }
                .distinctUntilChanged()
            combine(smartSettings, watched) { _, _ -> }
                .debounce(2.seconds)
                .collect { reconcile() }
        }
    }

    fun reconcileNow() {
        scope.launch { reconcile() }
    }

    suspend fun reconcile() {
        if (!mutex.tryLock()) return
        try {
            withContext(Dispatchers.IO) { reconcileLocked() }
        } finally {
            mutex.unlock()
        }
    }

    private suspend fun reconcileLocked() {
        val settings = appSettingsStore.current
        if (!settings.smartDownloads) return
        val keepAhead = settings.smartKeepAhead

        val all = watchProgressRepository.allProgress().first()
        val now = System.currentTimeMillis()
        val completed = all.filter { it.completed }
        val completedKeys = completed
            .map { progressKey(it.mediaType, it.tmdbId, it.season, it.episode) }
            .toSet()
        // Watched a moment ago: the player may still be showing its credits from this very file.
        val justCompletedKeys = completed
            .filter { now - it.updatedAt < DELETE_GRACE_MS }
            .map { progressKey(it.mediaType, it.tmdbId, it.season, it.episode) }
            .toSet()

        // Deletion runs even on metered networks; only new enqueues are gated below.
        try {
            val smartRows = downloadRepository.getAllDownloads().first().filter { it.isSmart }
            for (row in smartRows) {
                try {
                    val key = progressKey(row.mediaType, row.tmdbId, row.season, row.episode)
                    if (key in completedKeys && key !in justCompletedKeys) {
                        downloadRepository.removeDownload(row.downloadId)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // One bad row never blocks the rest.
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Do not block enqueue if reading smart rows fails.
        }

        val metered = runCatching {
            context.getSystemService(ConnectivityManager::class.java)?.isActiveNetworkMetered == true
        }.getOrDefault(true)
        if (metered) return

        val series = all.filter { !it.isMovie }
            .groupBy { it.tmdbId }
            .mapValues { entry -> entry.value.maxBy { it.updatedAt } }
            .filterValues { now - it.updatedAt < ACTIVE_WINDOW_MS }
            .entries
            .sortedByDescending { it.value.updatedAt }
            .take(MAX_SHOWS_PER_RUN)

        for (entry in series) {
            try {
                reconcileShow(entry.key, entry.value, completedKeys, keepAhead)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // One bad show never blocks the rest.
            }
        }
    }

    private suspend fun reconcileShow(
        tmdbId: Int,
        current: WatchProgress,
        completedKeys: Set<String>,
        keepAhead: Int
    ) {
        val details = animeRepository.getMediaDetails(tmdbId, "tv").getOrNull() ?: return
        val curS = current.season
        val curE = current.episode
        val fromEpisode = if (current.completed) curE + 1 else curE

        val existing = downloadRepository.getDownloadsForTitle(tmdbId, "tv").first()
            // Do not re-enqueue paused/failed rows, which would wipe manual progress or retry state.
            .filter {
                it.status == DownloadStatus.COMPLETED ||
                    DownloadStatus.isActive(it.status) ||
                    it.status == DownloadStatus.FAILED ||
                    it.status == DownloadStatus.PAUSED
            }
            .map { it.season to it.episode }
            .toSet()

        val seasonNumbers = details.seasons.orEmpty()
            .filter { it.seasonNumber > 0 }
            .map { it.seasonNumber }
            .sorted()

        val targets = mutableListOf<Pair<Int, EpisodeDto>>()
        var season = curS
        while (targets.size < keepAhead) {
            val seasonNumber = season
            val episodes = animeRepository.getSeasonDetails(tmdbId, season).getOrNull()?.episodes.orEmpty()
                .filter { isReleased(it.airDate) }
                .filter { if (seasonNumber == curS) it.episodeNumber >= fromEpisode else true }
                .filter { progressKey("tv", tmdbId, seasonNumber, it.episodeNumber) !in completedKeys }
                .sortedBy { it.episodeNumber }
            for (episode in episodes) {
                if (targets.size >= keepAhead) break
                targets += season to episode
            }
            if (targets.size >= keepAhead) break
            season = seasonNumbers.firstOrNull { it > season } ?: break
        }

        for (target in targets) {
            val seasonNumber = target.first
            val episode = target.second
            try {
                if (seasonNumber to episode.episodeNumber in existing) continue
                if (context.filesDir.usableSpace < MIN_FREE_BYTES) continue
                downloadRepository.enqueue(
                    listOf(
                        DownloadTarget(
                            tmdbId = tmdbId,
                            mediaType = "tv",
                            season = seasonNumber,
                            episode = episode.episodeNumber,
                            showTitle = details.name,
                            episodeTitle = episode.name,
                            posterPath = details.posterPath,
                            stillPath = episode.stillPath ?: details.backdropPath,
                            year = details.date.take(4).toIntOrNull(),
                            isSmart = true
                        )
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // One bad episode never blocks the rest.
            }
        }
    }

    private companion object {
        const val MAX_SHOWS_PER_RUN = 5
        const val ACTIVE_WINDOW_MS = 21L * 24 * 60 * 60 * 1000
        const val DELETE_GRACE_MS = 30L * 60 * 1000
        const val MIN_FREE_BYTES = 500L * 1024L * 1024L

        fun progressKey(mediaType: String, tmdbId: Int, season: Int, episode: Int) =
            "$mediaType:$tmdbId:$season:$episode"

        fun isReleased(airDate: String?): Boolean {
            val date = airDate?.takeIf { it.isNotBlank() } ?: return true
            return runCatching { !LocalDate.parse(date.take(10)).isAfter(LocalDate.now()) }
                .getOrDefault(true)
        }
    }
}
