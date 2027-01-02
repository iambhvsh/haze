package `in`.iambhvsh.haze.data.repository

import `in`.iambhvsh.haze.data.remote.model.AnimeDto

/** Merges TV and movie search results into one list, removes low-quality noise, and sorts. */
internal object AnimeSearchResults {
    private const val GENRE_DOCUMENTARY = 99
    private const val MIN_DOCUMENTARY_VOTES = 20
    private val EXTRA_TITLE_PATTERN = Regex(
        """(?i)\b(making\s+of|behind\s+the\s+scenes|featurette|deleted\s+scenes|gag\s+reel|bloopers?|outtakes?|bonus\s+features?|return\s+to)\b"""
    )

    fun prepare(
        tvShows: List<AnimeDto>,
        movies: List<AnimeDto>,
        sortBy: String,
        query: String = ""
    ): List<AnimeDto> {
        val normalizedQuery = query.trim().lowercase()
        val anime = buildList {
            addAll(tvShows.map { it.copy(mediaType = "tv") })
            addAll(movies.map { it.copy(mediaType = "movie") })
        }
            .distinctBy { "${it.mediaType}:${it.id}" }
            .filter { shouldKeep(it, normalizedQuery) }

        return when (sortBy) {
            "popularity.desc" -> anime.sortedByDescending { it.popularity ?: 0.0 }
            "popularity.asc" -> anime.sortedBy { it.popularity ?: 0.0 }
            "vote_average.desc" -> anime.sortedByDescending { it.voteAverage ?: 0.0 }
            "vote_average.asc" -> anime.sortedBy { it.voteAverage ?: 0.0 }
            "first_air_date.desc", "primary_release_date.desc" ->
                anime.sortedByDescending(AnimeDto::date)
            "first_air_date.asc", "primary_release_date.asc" ->
                anime.sortedBy(AnimeDto::date)
            // Best match: exact titles, then titles starting with the query, then the rest by popularity.
            "relevance" -> anime.sortedWith(
                compareByDescending<AnimeDto> { matchScore(it.name, query) }.thenByDescending { it.popularity ?: 0.0 }
            )
            else -> anime
        }
    }

    private fun shouldKeep(item: AnimeDto, normalizedQuery: String): Boolean {
        val title = item.name.trim()
        if (title.isEmpty() || item.posterPath.isNullOrBlank()) return false

        val isExactMatch = normalizedQuery.isNotEmpty() && title.lowercase() == normalizedQuery
        if (isExactMatch) return true

        val votes = item.voteCount
        val popularity = item.popularity ?: 0.0
        val isDocumentary = item.genreIds?.contains(GENRE_DOCUMENTARY) == true

        // Drop making-of/featurette extras and obscure documentaries attached to popular searches.
        if (isDocumentary && (EXTRA_TITLE_PATTERN.containsMatchIn(title) || (votes != null && votes < MIN_DOCUMENTARY_VOTES))) {
            return false
        }

        // Drop incomplete stub entries with no votes, no overview, and negligible popularity.
        if (votes == 0 && item.overview.isNullOrBlank() && popularity < 1.0) return false

        return true
    }

    private fun matchScore(title: String, query: String): Int {
        val t = title.trim().lowercase()
        val q = query.trim().lowercase()
        return when {
            q.isEmpty() -> 0
            t == q -> 3
            t.startsWith(q) -> 2
            q in t -> 1
            else -> 0
        }
    }
}
