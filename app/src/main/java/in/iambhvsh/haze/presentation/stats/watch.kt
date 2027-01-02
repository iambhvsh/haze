package `in`.iambhvsh.haze.presentation.stats

import `in`.iambhvsh.haze.domain.model.WatchProgress

data class TitleTime(
    val mediaType: String,
    val tmdbId: Int,
    val title: String,
    val posterPath: String?,
    val watchedMs: Long,
    val finishedEpisodes: Int
) {
    val key: String get() = "$mediaType:$tmdbId"
}

data class GenreTime(val name: String, val watchedMs: Long)

data class TitleFacts(
    val genres: List<String>,
    val airedEpisodes: Int,
    val moreToCome: Boolean
)

/** Computed from saved progress (one row per movie/episode). */
object WatchStats {
    /** Progress stops saving at 90%, so completed rows count for their full duration. */
    fun watchedMs(row: WatchProgress): Long =
        if (row.completed) maxOf(row.durationMs, row.positionMs) else row.positionMs

    fun titles(rows: List<WatchProgress>): List<TitleTime> = rows
        .filterNot { it.isUpNext }
        .groupBy { it.mediaType to it.tmdbId }
        .map { (key, entries) ->
            val latest = entries.maxBy { it.updatedAt }
            TitleTime(
                mediaType = key.first,
                tmdbId = key.second,
                title = latest.title,
                posterPath = latest.posterPath,
                watchedMs = entries.sumOf(::watchedMs),
                finishedEpisodes = entries.count { !it.isMovie && it.completed && it.season > 0 }
            )
        }
        .sortedByDescending { it.watchedMs }

    /** A title counts in full toward each of its genres. */
    fun genres(titles: List<TitleTime>, facts: Map<String, TitleFacts>): List<GenreTime> = titles
        .flatMap { title -> facts[title.key]?.genres.orEmpty().distinct().map { it to title.watchedMs } }
        .groupBy({ it.first }, { it.second })
        .map { (name, times) -> GenreTime(name, times.sum()) }
        .filter { it.watchedMs > 0 }
        .sortedByDescending { it.watchedMs }

    fun finishedShows(titles: List<TitleTime>, facts: Map<String, TitleFacts>): Int = titles.count { title ->
        val show = facts[title.key]
        title.mediaType == "tv" && show != null && !show.moreToCome &&
            show.airedEpisodes > 0 && title.finishedEpisodes >= show.airedEpisodes
    }
}
