package `in`.iambhvsh.haze.presentation.search

import androidx.annotation.StringRes
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.remote.model.AnimeDto
import `in`.iambhvsh.haze.domain.model.BrowseGenre
import kotlinx.serialization.Serializable

enum class SearchFilter(val label: String, @StringRes val labelRes: Int) {
    ALL("All", R.string.search_filter_all),
    MOVIES("Movies", R.string.search_filter_movies),
    SERIES("Series", R.string.search_filter_series),
    ANIME("Anime", R.string.search_filter_anime)
}

enum class SortOption(val label: String, @StringRes val labelRes: Int, val apiValue: String) {
    BEST_MATCH("Best match", R.string.search_sort_best, "relevance"),
    POPULAR("Popular", R.string.search_sort_popular, "popularity.desc"),
    TOP_RATED("Top rated", R.string.search_sort_rated, "vote_average.desc"),
    NEWEST("Newest", R.string.search_sort_newest, "first_air_date.desc")
}

enum class YearRange(val label: String, @StringRes val labelRes: Int?, val years: IntRange?) {
    ANY("Any", R.string.st_any, null),
    Y2020S("2020s", null, 2020..2029),
    Y2010S("2010s", null, 2010..2019),
    Y2000S("2000s", null, 2000..2009),
    Y1990S("1990s", null, 1990..1999),
    OLDER("Older", R.string.search_year_older, 0..1989)
}

enum class MinRating(val label: String, @StringRes val labelRes: Int?, val minimum: Double) {
    ANY("Any", R.string.st_any, 0.0),
    SIX("6+", null, 6.0),
    SEVEN("7+", null, 7.0),
    EIGHT("8+", null, 8.0)
}

/** Original languages offered as filters, as TMDB's ISO 639-1 codes. */
val FILTER_LANGUAGES = listOf(
    "en" to "English",
    "ja" to "Japanese",
    "ko" to "Korean",
    "hi" to "Hindi",
    "zh" to "Chinese",
    "es" to "Spanish",
    "fr" to "French",
    "ta" to "Tamil",
    "te" to "Telugu",
    "de" to "German"
)

/** Client-side filters (TMDB search endpoints don't support these). */
data class ResultFilters(
    val year: YearRange = YearRange.ANY,
    val minRating: MinRating = MinRating.ANY,
    val language: String? = null
) {
    val activeCount: Int
        get() = listOf(year != YearRange.ANY, minRating != MinRating.ANY, language != null).count { it }

    fun matches(item: AnimeDto): Boolean {
        year.years?.let { range ->
            val itemYear = item.date.take(4).toIntOrNull() ?: return false
            if (itemYear !in range) return false
        }
        if (minRating != MinRating.ANY && (item.voteAverage ?: 0.0) < minRating.minimum) return false
        if (language != null && !item.originalLanguage.equals(language, ignoreCase = true)) return false
        return true
    }
}

@Serializable
data class OpenedTitle(
    val id: Int,
    val mediaType: String,
    val name: String,
    val posterPath: String? = null,
    val backdropPath: String? = null,
    val query: String = ""
)

data class SearchGuess(val query: String, val sure: AnimeDto? = null, val titles: List<AnimeDto> = emptyList())

data class SearchUiState(
    val query: String = "",
    val genre: BrowseGenre? = null,
    val recent: List<String> = emptyList(),
    val opened: List<OpenedTitle> = emptyList(),
    val trending: List<AnimeDto> = emptyList(),
    val results: List<AnimeDto> = emptyList(),
    val filter: SearchFilter = SearchFilter.ALL,
    val sort: SortOption = SortOption.BEST_MATCH,
    val filters: ResultFilters = ResultFilters(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val endReached: Boolean = false,
    val error: String? = null,
    val answered: String? = null,
    val cover: AnimeDto? = null
) {
    /** Searches that didn't lead to an opened title (opened ones are shown by poster). */
    val recentWords: List<String> get() = recent.filter { words -> opened.none { it.query.equals(words, ignoreCase = true) } }

    val isBrowsing: Boolean get() = query.isBlank() && genre == null

    val visibleResults: List<AnimeDto>
        get() = results.filter { item ->
            val typeMatches = when (filter) {
                SearchFilter.ALL -> true
                SearchFilter.MOVIES -> item.isMovie
                SearchFilter.SERIES -> !item.isMovie
                SearchFilter.ANIME -> item.isAnime()
            }
            typeMatches && filters.matches(item)
        }
}

private fun AnimeDto.isAnime(): Boolean =
    16 in genreIds.orEmpty() && originalLanguage.equals("ja", ignoreCase = true)
