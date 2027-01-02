package `in`.iambhvsh.haze.data.repository

import android.content.res.Resources
import `in`.iambhvsh.haze.data.remote.TmdbApi
import `in`.iambhvsh.haze.data.remote.model.AnimeDto
import `in`.iambhvsh.haze.domain.model.AnimeCatalog
import `in`.iambhvsh.haze.domain.model.BrowseGenre
import `in`.iambhvsh.haze.domain.model.GenreShelf
import `in`.iambhvsh.haze.domain.model.StreamingService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import java.time.LocalDate
import java.util.Locale

private const val ANIMATION_GENRE = 16
private const val SERVICE_ROW_SIZE = 20
private const val RECENT_EPISODE_DAYS = 7L
private const val DEFAULT_WATCH_REGION = "US"

/** News and talk shows: long lists of episodes nobody starts because they have half an hour. */
private val NOT_FOR_AN_EVENING = setOf(10763, 10767)

/** The device's country, not the app language's, for TMDB's `watch_region`; US when there is none. */
internal fun deviceWatchRegion(): String =
    Resources.getSystem().configuration.locales.get(0)?.country
        ?.takeIf { it.length == 2 && it.all(Char::isLetter) }
        ?.uppercase(Locale.ROOT)
        ?: DEFAULT_WATCH_REGION

internal suspend fun fetchAnimeCatalog(
    catalog: AnimeCatalog,
    api: TmdbApi,
    kids: KidsContentFilter
): Result<List<AnimeDto>> = try {
    val anime = mapOf(
        "with_genres" to "$ANIMATION_GENRE",
        "with_original_language" to "ja",
        "include_adult" to "false"
    )
    val movieKids = kids.movieDiscoverParams()
    val tvKids = kids.tvDiscoverParams()
    val results = when (catalog) {
        AnimeCatalog.TRENDING -> api.getTrendingAll("week").results
            // The mixed feed also lists people.
            .filter { it.mediaType == "movie" || it.mediaType == "tv" }
        AnimeCatalog.NEW_EPISODES -> api.getOnTheAir().results
        AnimeCatalog.POPULAR_MOVIES -> api.discoverMovieWith(
            mapOf("sort_by" to "popularity.desc", "vote_count.gte" to "300", "include_adult" to "false") + movieKids
        ).results.map { it.copy(mediaType = "movie") }
        AnimeCatalog.POPULAR_SERIES -> api.discoverTvWith(
            mapOf("sort_by" to "popularity.desc", "vote_count.gte" to "200", "include_adult" to "false") + tvKids
        ).results.map { it.copy(mediaType = "tv") }
        AnimeCatalog.TOP_RATED_MOVIES -> api.discoverMovieWith(
            mapOf("sort_by" to "vote_average.desc", "vote_count.gte" to "3000", "include_adult" to "false") + movieKids
        ).results.map { it.copy(mediaType = "movie") }
        AnimeCatalog.TRENDING_ANIME -> coroutineScope {
            // TMDB's trending feed cannot be filtered server-side, so read a few pages and keep anime.
            (1..3).map { page -> async { api.getTrendingAnime("week", page).results } }
                .awaitAll()
                .flatten()
                .filter { it.originalLanguage == "ja" && it.genreIds.orEmpty().contains(ANIMATION_GENRE) }
        }.ifEmpty { api.discoverTvWith(anime + ("sort_by" to "popularity.desc") + tvKids).results }
        AnimeCatalog.RECENT_ANIME_EPISODES -> {
            // Discover's air_date matches any episode airing in range; vote_count filters dormant shows.
            val today = LocalDate.now()
            api.discoverTvWith(
                anime + mapOf(
                    "air_date.gte" to today.minusDays(RECENT_EPISODE_DAYS).toString(),
                    "air_date.lte" to today.toString(),
                    "sort_by" to "popularity.desc",
                    "vote_count.gte" to "10"
                ) + tvKids
            ).results.map { it.copy(mediaType = "tv") }
        }
        AnimeCatalog.ANIME_MOVIES -> api.discoverMovieWith(
            anime + mapOf("sort_by" to "popularity.desc", "vote_count.gte" to "100") + movieKids
        ).results.map { it.copy(mediaType = "movie") }
    }
    val moviesPreFiltered = catalog == AnimeCatalog.POPULAR_MOVIES || catalog == AnimeCatalog.TOP_RATED_MOVIES ||
        catalog == AnimeCatalog.ANIME_MOVIES
    Result.success(
        kids.filter(
            results.filter { it.posterPath != null }.distinctBy { "${it.mediaType}:${it.id}" },
            moviesPreFiltered = moviesPreFiltered
        )
    )
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (error: Exception) {
    Result.failure(error)
}

internal suspend fun fetchServiceAnimeCatalog(
    service: StreamingService,
    region: String,
    api: TmdbApi,
    kids: KidsContentFilter
): Result<List<AnimeDto>> = try {
    val filtered = coroutineScope {
        val common = mapOf(
            "sort_by" to "popularity.desc",
            "include_adult" to "false",
            "watch_region" to region,
            // Pipe means "any of": the service's ids for every region.
            "with_watch_providers" to service.providerIds.joinToString("|"),
            // Included with the subscription, not rented or bought through the service.
            "with_watch_monetization_types" to "flatrate"
        )
        val movies = async {
            api.discoverMovieWith(common + ("vote_count.gte" to "50") + kids.movieDiscoverParams())
                .results.map { it.copy(mediaType = "movie") }
        }
        val series = async {
            api.discoverTvWith(common + ("vote_count.gte" to "30") + kids.tvDiscoverParams())
                .results.map { it.copy(mediaType = "tv") }
        }
        val combined = (movies.await() + series.await())
            .filter { it.posterPath != null }
            // Home's rows key their cards by TMDB id, which a movie and a show can share.
            .distinctBy { it.id }
            .sortedByDescending { it.popularity ?: 0.0 }
            .take(SERVICE_ROW_SIZE)
        kids.filter(combined, moviesPreFiltered = true)
    }
    Result.success(filtered)
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (error: Exception) {
    Result.failure(error)
}

internal suspend fun discoverAnimeByGenre(
    genre: BrowseGenre,
    page: Int,
    api: TmdbApi,
    kids: KidsContentFilter
): Result<List<AnimeDto>> = try {
    val filtered = coroutineScope {
        val common = mapOf("sort_by" to "popularity.desc", "include_adult" to "false", "page" to "$page") +
            if (genre.isAnime) mapOf("with_original_language" to "ja") else emptyMap()
        val movies = genre.movieGenreId?.let { id ->
            async {
                api.discoverMovieWith(common + mapOf("with_genres" to "$id", "vote_count.gte" to "50") + kids.movieDiscoverParams())
                    .results.map { it.copy(mediaType = "movie") }
            }
        }
        val series = genre.tvGenreId?.let { id ->
            async {
                api.discoverTvWith(common + mapOf("with_genres" to "$id", "vote_count.gte" to "30") + kids.tvDiscoverParams())
                    .results.map { it.copy(mediaType = "tv") }
            }
        }
        val combined = (movies?.await().orEmpty() + series?.await().orEmpty())
            .filter { it.posterPath != null }
            .sortedByDescending { it.popularity ?: 0.0 }
        kids.filter(combined, moviesPreFiltered = true)
    }
    Result.success(filtered)
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (error: Exception) {
    Result.failure(error)
}

internal suspend fun discoverAnimeShelf(
    shelf: GenreShelf,
    api: TmdbApi,
    kids: KidsContentFilter
): Result<List<AnimeDto>> = try {
    fun filters(genres: String, votes: Int) = buildMap {
        put("sort_by", "popularity.desc")
        put("include_adult", "false")
        put("vote_count.gte", "$votes")
        if (genres.isNotEmpty()) put("with_genres", genres)
        shelf.keywords?.let { put("with_keywords", it) }
        putAll(shelf.filters)
    }
    val filtered = coroutineScope {
        // A kids profile's own limits come last, so they win over the shelf's.
        val films = shelf.movieGenres?.let { genres ->
            async { api.discoverMovieWith(filters(genres, shelf.votes) + kids.movieDiscoverParams()).results.map { it.copy(mediaType = "movie") } }
        }
        val series = shelf.tvGenres?.let { genres ->
            async { api.discoverTvWith(filters(genres, shelf.votes / 3) + kids.tvDiscoverParams()).results.map { it.copy(mediaType = "tv") } }
        }
        val combined = (films?.await().orEmpty() + series?.await().orEmpty())
            .filter { it.posterPath != null }
            .sortedByDescending { it.popularity ?: 0.0 }
        kids.filter(combined, moviesPreFiltered = true)
    }
    Result.success(filtered)
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (error: Exception) {
    Result.failure(error)
}

internal suspend fun discoverAnimeByLength(
    mediaType: String,
    minutes: IntRange,
    anime: Boolean,
    api: TmdbApi,
    kids: KidsContentFilter
): Result<List<AnimeDto>> = try {
    val isMovie = mediaType == "movie"
    val filters = mapOf(
        "sort_by" to "popularity.desc",
        "include_adult" to "false",
        "with_runtime.gte" to "${minutes.first}",
        "with_runtime.lte" to "${minutes.last}",
        // Fewer people vote on anime films, above all on short ones.
        "vote_count.gte" to if (isMovie && !anime) "100" else if (isMovie) "30" else "50"
    ) + if (anime) mapOf("with_genres" to "$ANIMATION_GENRE", "with_original_language" to "ja") else emptyMap()
    val found = if (isMovie) {
        api.discoverMovieWith(filters + kids.movieDiscoverParams()).results
    } else {
        api.discoverTvWith(filters + kids.tvDiscoverParams()).results
            .filterNot { show -> show.genreIds.orEmpty().any { it in NOT_FOR_AN_EVENING } }
    }
    Result.success(kids.filter(found.filter { it.posterPath != null }.map { it.copy(mediaType = mediaType) }, moviesPreFiltered = true))
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (error: Exception) {
    Result.failure(error)
}
