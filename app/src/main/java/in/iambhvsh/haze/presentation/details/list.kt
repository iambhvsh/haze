package `in`.iambhvsh.haze.presentation.details

import `in`.iambhvsh.haze.data.remote.model.EpisodeDto

internal const val LONG_SEASON = 15

/** Picks in-progress, then after the last watched, then first unwatched (keeps mid-season viewers in place). */
internal fun nextEpisode(released: List<EpisodeDto>, nextUp: Pair<Int, Int>?, seen: (EpisodeDto) -> Boolean): EpisodeDto? =
    released.firstOrNull { (it.seasonNumber to it.episodeNumber) == nextUp }
        ?: released.indexOfLast(seen).takeIf { it >= 0 }?.let { released.getOrNull(it + 1) }
        ?: released.firstOrNull { !seen(it) }

internal fun newestOut(episodes: List<EpisodeDto>, isOut: (EpisodeDto) -> Boolean): Int =
    episodes.indexOfFirst { !isOut(it) }.let { if (it < 0) episodes.lastIndex else it - 1 }

/** Window of [size] episodes from [next], capped at the first unreleased episode. */
internal fun episodeWindow(episodes: List<EpisodeDto>, next: EpisodeDto?, size: Int, isOut: (EpisodeDto) -> Boolean): List<EpisodeDto> {
    val end = (newestOut(episodes, isOut) + 2).coerceAtMost(episodes.size)
    val lastStart = (end - size).coerceAtLeast(0)
    val at = episodes.indexOfFirst { it.id == next?.id }
    val start = if (at < 0) lastStart else at.coerceAtMost(lastStart)
    return episodes.drop(start).take(size)
}

/** Exact number matches rank ahead of prefix and title matches. */
internal fun findEpisodes(episodes: List<EpisodeDto>, query: String): List<EpisodeDto> {
    val wanted = query.trim()
    if (wanted.isEmpty()) return episodes
    val number = wanted.toIntOrNull()?.toString()
    return episodes
        .mapNotNull { episode ->
            val own = episode.episodeNumber.toString()
            val rank = when {
                own == number -> 0
                number != null && own.startsWith(number) -> 1
                episode.name.contains(wanted, ignoreCase = true) -> 2
                else -> return@mapNotNull null
            }
            rank to episode
        }
        .sortedBy { it.first }
        .map { it.second }
}
