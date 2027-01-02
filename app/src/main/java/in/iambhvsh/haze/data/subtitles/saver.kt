package `in`.iambhvsh.haze.data.subtitles

import android.util.Log
import `in`.iambhvsh.haze.data.local.dao.DownloadDao
import `in`.iambhvsh.haze.data.remote.model.SubtitleDto
import `in`.iambhvsh.haze.data.settings.AppSettingsStore
import `in`.iambhvsh.haze.domain.model.DownloadTarget
import `in`.iambhvsh.haze.domain.repository.SubtitleRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/** Saves subtitles in selected languages alongside each download. */
@Singleton
class DownloadSubtitleSaver @Inject constructor(
    private val savedSubtitles: SavedSubtitleRepository,
    private val subtitleRepository: SubtitleRepository,
    private val appSettings: AppSettingsStore,
    private val downloadDao: DownloadDao
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val jobs = ConcurrentHashMap<String, Job>()

    fun saveFor(target: DownloadTarget, stream: List<StreamSubtitleCandidate>) {
        val settings = appSettings.current
        val languages = settings.subtitleDownloadLanguages.toSet()
        if (languages.isEmpty()) return
        jobs.remove(target.id)?.cancel()
        val job = scope.launch {
            val picks = mutableListOf<Pair<SubtitleDto, Map<String, String>>>()
            stream.filter { it.subtitle.language in languages }.forEach { picks += it.subtitle to it.headers }
            if (settings.subtitleDownloadFromSites) picks += fromSites(target, languages).map { it to emptyMap() }

            picks.distinctBy { it.first.url }.forEach { (subtitle, headers) ->
                try {
                    savedSubtitles.save(
                        target.mediaType, target.tmdbId, target.season, target.episode, subtitle, headers
                    )
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    Log.w(TAG, "Could not save ${subtitle.display} for ${target.id}: ${error.message}")
                }
            }
            // Deleted while these were being fetched: don't leave them behind.
            if (downloadDao.getDownloadById(target.id) == null) {
                savedSubtitles.deleteAll(target.mediaType, target.tmdbId, target.season, target.episode)
            }
        }
        jobs[target.id] = job
        job.invokeOnCompletion { jobs.remove(target.id, job) }
    }

    /** Stops saving for a download that is being removed. */
    fun cancel(downloadId: String) {
        jobs.remove(downloadId)?.cancel()
    }

    private suspend fun fromSites(target: DownloadTarget, languages: Set<String>): List<SubtitleDto> {
        val identity = target.toIdentity()
        val general = try {
            subtitleRepository.search(identity)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            emptyList()
        }
        // The general search covers English and a few others; request the rest by language.
        val missing = languages.filter { language -> general.none { it.language == language } }
        val asked = missing.flatMap { language ->
            try {
                subtitleRepository.searchLanguage(identity, language)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                emptyList()
            }
        }
        return (general + asked).filter { it.language in languages }
    }

    private companion object {
        const val TAG = "DownloadSubtitles"
    }
}
