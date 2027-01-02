package `in`.iambhvsh.haze.data.repository

import `in`.iambhvsh.haze.data.remote.model.SubtitleDto
import `in`.iambhvsh.haze.domain.model.MediaIdentity
import `in`.iambhvsh.haze.domain.repository.SubtitleRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import javax.inject.Inject
import javax.inject.Singleton

/** Searches all keyless subtitle sources in parallel and deduplicates results. */
@Singleton
class CombinedSubtitleRepository @Inject constructor(
    private val openSubtitles: OpenSubtitlesRepository,
    private val subSource: SubSourceRepository,
    private val addons: AddonSubtitleRepository
) : SubtitleRepository {
    override suspend fun search(identity: MediaIdentity): List<SubtitleDto> = coroutineScope {
        val fromOpenSubtitles = async {
            try {
                openSubtitles.search(identity)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                emptyList()
            }
        }
        val fromSubSource = async { subSource.search(identity) }
        val fromAddons = async { addons.search(identity) }
        buildList {
            addAll(fromOpenSubtitles.await())
            addAll(fromSubSource.await())
            addAll(fromAddons.await())
        }
            .distinctBy { it.url }
            // Keep the first copy when the same release appears on multiple sources.
            .distinctBy { listOf(it.language, it.release?.lowercase()?.trim(), it.isHearingImpaired).takeIf { _ -> it.release != null } ?: it.url }
            .sortedBy { if (it.language == "en") 0 else 1 }
    }

    override suspend fun searchLanguage(identity: MediaIdentity, language: String): List<SubtitleDto> = coroutineScope {
        val fromOpenSubtitles = async {
            try {
                openSubtitles.searchLanguage(identity, language)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                emptyList()
            }
        }
        val fromSubSource = async { subSource.searchLanguage(identity, language) }
        val fromAddons = async { addons.searchLanguage(identity, language) }
        buildList {
            addAll(fromOpenSubtitles.await())
            addAll(fromSubSource.await())
            addAll(fromAddons.await())
        }.distinctBy { it.url }
    }
}
