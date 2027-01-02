package `in`.iambhvsh.haze.data.settings

import `in`.iambhvsh.haze.domain.model.StreamingService

object HomeRows {
    const val CONTINUE_WATCHING = "continue_watching"
    const val TOP_MATCHES = "top-matches"
    const val TOP10 = "top10"
    const val NEW_EPISODES = "new-episodes"
    const val POPULAR_MOVIES = "popular-movies"
    const val POPULAR_SERIES = "popular-series"
    const val ANIME = "anime"
    const val RECENT_ANIME_EPISODES = "recent-anime-episodes"
    const val TOP_RATED = "top-rated"
    const val ANIME_MOVIES = "anime-movies"

    /** "Popular on Netflix" and the like: this prefix plus [StreamingService.key]. */
    const val SERVICE_PREFIX = "service-"

    fun serviceKey(service: StreamingService) = SERVICE_PREFIX + service.key

    val DEFAULT_ORDER: List<String> = listOf(
        CONTINUE_WATCHING,
        TOP_MATCHES,
        TOP10,
        NEW_EPISODES,
        POPULAR_MOVIES,
        POPULAR_SERIES,
        ANIME,
        RECENT_ANIME_EPISODES,
        TOP_RATED,
        ANIME_MOVIES
    ) + StreamingService.entries.map(::serviceKey)

    /** Inserts rows missing from [order] after their default predecessor so new rows land in context. */
    fun ordered(order: List<String>): List<String> {
        val rows = order.filter { it in DEFAULT_ORDER }.distinct().toMutableList()
        DEFAULT_ORDER.forEachIndexed { index, key ->
            if (key in rows) return@forEachIndexed
            val anchor = DEFAULT_ORDER.subList(0, index).lastOrNull { it in rows }
            rows.add(if (anchor == null) 0 else rows.indexOf(anchor) + 1, key)
        }
        return rows
    }

    fun move(order: List<String>, key: String, delta: Int): List<String> {
        val rows = ordered(order).toMutableList()
        val from = rows.indexOf(key)
        if (from < 0) return rows
        val to = (from + delta).coerceIn(0, rows.lastIndex)
        rows.add(to, rows.removeAt(from))
        return rows
    }
}
