package `in`.iambhvsh.haze.presentation.home

import `in`.iambhvsh.haze.domain.matching.TitleMatcher

internal fun matchForState(state: HomeUiState, inputs: MatchInputs): List<MatchUi> {
    val success = state as? HomeUiState.Success ?: return emptyList()
    val likes = inputs.ratings.filter { it.rating > 0 }
    if (likes.isEmpty()) return emptyList()
    val rated = inputs.ratings.map {
        TitleMatcher.RatedTitle(
            key = it.mediaType to it.tmdbId,
            name = it.title,
            genres = it.genreSet,
            language = it.language,
            rating = it.rating
        )
    }
    val savedKeys = inputs.saved.map { it.mediaType to it.id }.toSet()
    val completedKeys = inputs.progress.filter { it.completed }.map { it.mediaType to it.tmdbId }.toSet()
    val hiddenParsed = inputs.hidden.mapNotNull { key ->
        val (type, id) = key.split(':').takeIf { it.size == 2 } ?: return@mapNotNull null
        type to (id.toIntOrNull() ?: return@mapNotNull null)
    }.toSet()
    val candidates = (success.rails.flatMap { it.items } + success.hero)
        .distinctBy { (it.mediaType ?: if (it.isMovie) "movie" else "tv") to it.id }
    val byKey = candidates.associateBy { item ->
        (item.mediaType ?: if (item.isMovie) "movie" else "tv") to item.id
    }
    val pool = byKey.map { (key, item) ->
        TitleMatcher.Candidate(
            key = key,
            genres = item.genreIds.orEmpty().toSet(),
            language = item.originalLanguage,
            voteAverage = item.voteAverage
        )
    }
    val affinity = buildList { addAll(inputs.lists); add(savedKeys) }
    return TitleMatcher.match(
        candidates = pool,
        ratings = rated,
        lists = affinity,
        // Titles already saved, completed, hidden or disliked are never suggested again.
        // List membership stays out of this on purpose: sharing a list with a liked title is
        // what makes the affinity signal in TitleMatcher mean anything.
        excluded = buildSet {
            addAll(completedKeys)
            addAll(hiddenParsed)
            rated.forEach { if (it.rating < 0) add(it.key) }
        },
        minScore = 0.40,
        limit = 20
    ).filter { it.key !in savedKeys }
        .take(10)
        .mapNotNull { match ->
            byKey[match.key]?.let { item ->
                MatchUi(
                    item = item,
                    percent = match.percent,
                    becauseName = match.becauseName,
                    key = "${match.key.first}:${match.key.second}"
                )
            }
        }
}
