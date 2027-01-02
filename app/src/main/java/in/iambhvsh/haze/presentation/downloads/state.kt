package `in`.iambhvsh.haze.presentation.downloads

import `in`.iambhvsh.haze.data.local.entity.DownloadEntity
import `in`.iambhvsh.haze.data.remote.model.SubtitleDto
import `in`.iambhvsh.haze.data.subtitles.SavedSubtitle
import `in`.iambhvsh.haze.data.subtitles.SavedSubtitleRepository
import `in`.iambhvsh.haze.domain.model.MediaIdentity

data class DownloadSubtitlesUiState(
    val download: DownloadEntity? = null,
    val saved: List<SavedSubtitle> = emptyList(),
    val online: List<SubtitleDto> = emptyList(),
    val isSearching: Boolean = false,
    /** Looking the title up in the stream sources for the subtitles the video itself carries. */
    val isCheckingSource: Boolean = false,
    /** Languages the user asked for by name, still being searched. */
    val searchingLanguages: Set<String> = emptySet(),
    /** Null shows every language. */
    val languageFilter: String? = null,
    /** Hides hearing-impaired (SDH) releases from the online list. */
    val hideHearingImpaired: Boolean = false,
    /** Ids of online subtitles ticked for saving. */
    val selected: Set<String> = emptySet(),
    /** Ids of online subtitles being downloaded right now. */
    val saving: Set<String> = emptySet(),
    val isImporting: Boolean = false,
    val message: String? = null
) {
    val savedOriginIds: Set<String> get() = saved.mapNotNullTo(HashSet()) { it.originId }

    /** Languages in the results, English first, then by name. */
    val languages: List<String>
        get() = online.mapNotNull { it.language }.distinct()
            .sortedWith(compareBy<String> { it != "en" }.thenBy { SavedSubtitleRepository.languageName(it) })

    val visibleOnline: List<SubtitleDto>
        get() = online
            .filter { languageFilter == null || it.language == languageFilter }
            .filter { !hideHearingImpaired || !it.isHearingImpaired }

    /** The visible results by language, in [languages] order; unknown languages last. */
    val groupedOnline: List<Pair<String?, List<SubtitleDto>>>
        get() {
            val byLanguage = visibleOnline.groupBy { it.language }
            return buildList<String?> { addAll(languages); add(null) }.mapNotNull { language ->
                byLanguage[language]?.let { language to it }
            }
        }
}

internal fun DownloadEntity.identity() = MediaIdentity(
    tmdbId = tmdbId,
    tmdbType = mediaType,
    title = displayTitle,
    season = season,
    episode = episode,
    year = year
)
