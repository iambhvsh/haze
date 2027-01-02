package `in`.iambhvsh.haze.presentation.search

import `in`.iambhvsh.haze.data.remote.model.AnimeDto
import `in`.iambhvsh.haze.domain.matching.SpellingGuess
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.update

internal const val RECENT_KEY = "search_history_list"
internal const val OPENED_KEY = "search_opened_titles_"
internal const val MAX_RECENT = 10
internal const val MAX_GUESSES = 12

internal suspend fun SearchViewModel.guessSpelling(query: String): SearchGuess {
    val found = coroutineScope {
        SpellingGuess.searches(query)
            .map { async { repository.searchAnime(it, 1, "all", SortOption.BEST_MATCH.apiValue).getOrDefault(emptyList()) } }
            .awaitAll()
    }.flatten() + mutableUiState.value.trending
    val alike = found.distinctBy { "${it.mediaType}:${it.id}" }
        .map { it to SpellingGuess.likeness(query, it.name) }
        .filter { (title, likeness) -> likeness >= SpellingGuess.ALIKE && title.posterPath != null }
        // Of two that are as close, the one more people look for.
        .sortedByDescending { (title, likeness) -> likeness + ((title.popularity ?: 0.0) / 500).coerceAtMost(0.1) }
    return SearchGuess(
        query,
        alike.firstOrNull()?.takeIf { it.second >= SpellingGuess.SURE }?.first,
        alike.take(MAX_GUESSES).map { it.first }
    )
}

internal fun SearchViewModel.saveOpened(titles: List<OpenedTitle>) {
    mutableUiState.update { it.copy(opened = titles) }
    sharedPreferences.edit().putString(OPENED_KEY + settings.activeProfileId.value, json.encodeToString(titles)).apply()
}

internal fun SearchViewModel.loadOpened(profile: Long): List<OpenedTitle> = runCatching {
    json.decodeFromString<List<OpenedTitle>>(sharedPreferences.getString(OPENED_KEY + profile, "[]") ?: "[]")
}.getOrDefault(emptyList())

internal fun SearchViewModel.rememberQuery(query: String) {
    val updated = (listOf(query) + mutableUiState.value.recent.filterNot { it.equals(query, ignoreCase = true) }).take(MAX_RECENT)
    mutableUiState.update { it.copy(recent = updated) }
    persistRecent(updated)
}

internal fun SearchViewModel.loadRecent(): List<String> = runCatching {
    json.decodeFromString<List<String>>(sharedPreferences.getString(RECENT_KEY, "[]") ?: "[]")
}.getOrDefault(emptyList())

internal fun SearchViewModel.persistRecent(list: List<String>) {
    sharedPreferences.edit().putString(RECENT_KEY, json.encodeToString(list)).apply()
}
