package `in`.iambhvsh.haze.data.repository

import android.content.SharedPreferences
import `in`.iambhvsh.haze.data.remote.TmdbApi
import `in`.iambhvsh.haze.data.remote.model.AnimeDetailsDto
import `in`.iambhvsh.haze.data.remote.model.AnimeDto
import `in`.iambhvsh.haze.data.remote.model.SeasonDetailsDto
import `in`.iambhvsh.haze.data.settings.AppSettingsStore
import `in`.iambhvsh.haze.di.NetworkModule
import `in`.iambhvsh.haze.domain.model.AnimeCatalog
import `in`.iambhvsh.haze.domain.model.BrowseGenre
import `in`.iambhvsh.haze.domain.model.GenreShelf
import `in`.iambhvsh.haze.domain.model.StreamingService
import `in`.iambhvsh.haze.domain.repository.AnimeRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Named

class AnimeRepositoryImpl @Inject constructor(
    private val api: TmdbApi,
    /** Checks with TMDB before answering; for pull to refresh. */
    @Named(NetworkModule.FRESH_TMDB) private val freshApi: TmdbApi,
    private val sharedPreferences: SharedPreferences,
    private val json: Json,
    private val kids: KidsContentFilter,
    private val appSettings: AppSettingsStore
) : AnimeRepository {

    /** In-memory filtered catalog cache; raw responses live in the HTTP cache. */
    private val catalogCache = ConcurrentHashMap<String, CachedCatalog>()

    override suspend fun getPopularAnime(page: Int): Result<List<AnimeDto>> = try {
        Result.success(api.getPopularAnime(page = page).results)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        Result.failure(error)
    }

    override suspend fun getTrendingAnime(timeWindow: String, page: Int): Result<List<AnimeDto>> = try {
        Result.success(api.getTrendingAnime(timeWindow, page).results)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        Result.failure(error)
    }

    override suspend fun getTopRatedAnime(page: Int): Result<List<AnimeDto>> = try {
        Result.success(api.getTopRatedAnime(page).results)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        Result.failure(error)
    }

    override suspend fun getAiringTodayAnime(page: Int): Result<List<AnimeDto>> = try {
        Result.success(api.getAiringTodayAnime(page).results)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        Result.failure(error)
    }

    override suspend fun getCatalog(catalog: AnimeCatalog, forceRefresh: Boolean): Result<List<AnimeDto>> {
        // Kids profiles get their own filtered copy of each list.
        val key = catalogKey(catalog)
        val cached = catalogCache[key]
        val age = cached?.let { System.currentTimeMillis() - it.savedAt }
        if (!forceRefresh && age != null && age in 0L until CATALOG_TTL_MS) return Result.success(cached.items)
        return fetchAnimeCatalog(catalog, if (forceRefresh) freshApi else api, kids)
            .onSuccess { items ->
                catalogCache[key] = CachedCatalog(System.currentTimeMillis(), items)
                // Lists used to be kept here; the HTTP cache holds them now.
                if (sharedPreferences.contains(key)) sharedPreferences.edit().remove(key).apply()
            }
            // Offline with nothing in the HTTP cache either: an older list beats an empty Home.
            .recoverCatching { error -> (cached ?: readLegacyCatalog(key))?.items ?: throw error }
    }

    /** A list saved by an older version, until the first successful load replaces it. */
    private fun readLegacyCatalog(key: String): CachedCatalog? = runCatching {
        sharedPreferences.getString(key, null)?.let { json.decodeFromString<CachedCatalog>(it) }
    }.getOrNull()

    override fun clearCachedCatalogs() = catalogCache.clear()

    private fun catalogKey(catalog: AnimeCatalog) =
        if (kids.isActive) "catalog_cache_kids_${catalog.name}" else "catalog_cache_${catalog.name}"

    override suspend fun getServiceCatalog(service: StreamingService, forceRefresh: Boolean): Result<List<AnimeDto>> {
        val region = deviceWatchRegion()
        val key = (if (kids.isActive) "service_kids_" else "service_") + "${service.name}_$region"
        val cached = catalogCache[key]
        if (!forceRefresh && cached != null && System.currentTimeMillis() - cached.savedAt in 0L until CATALOG_TTL_MS) {
            return Result.success(cached.items)
        }
        return fetchServiceAnimeCatalog(service, region, if (forceRefresh) freshApi else api, kids)
            .onSuccess { items -> catalogCache[key] = CachedCatalog(System.currentTimeMillis(), items) }
            .recoverCatching { error -> cached?.items ?: throw error }
    }

    override suspend fun discoverByGenre(genre: BrowseGenre, page: Int): Result<List<AnimeDto>> =
        discoverAnimeByGenre(genre, page, api, kids)

    override suspend fun discoverShelf(shelf: GenreShelf): Result<List<AnimeDto>> =
        discoverAnimeShelf(shelf, api, kids)

    override suspend fun discoverByLength(mediaType: String, minutes: IntRange, anime: Boolean): Result<List<AnimeDto>> =
        discoverAnimeByLength(mediaType, minutes, anime, api, kids)

    override suspend fun getShortDetails(id: Int, mediaType: String): Result<AnimeDetailsDto> = try {
        Result.success(
            if (mediaType == "movie") api.getMovieDetails(id, appendToResponse = null) else api.getAnimeDetails(id, appendToResponse = null)
        )
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        Result.failure(error)
    }

    override suspend fun searchAnime(
        query: String,
        page: Int,
        mediaType: String,
        sortBy: String
    ): Result<List<AnimeDto>> = try {
        require(query.isNotBlank()) { "Search query cannot be blank" }

        val (tvShows, movies) = coroutineScope {
            when (mediaType) {
                "tv" -> api.searchTv(query.trim(), page).results to emptyList()
                "movie" -> emptyList<AnimeDto>() to api.searchMovie(query.trim(), page).results
                else -> {
                    val tvRequest = async { api.searchTv(query.trim(), page).results }
                    val movieRequest = async { api.searchMovie(query.trim(), page).results }
                    tvRequest.await() to movieRequest.await()
                }
            }
        }

        Result.success(
            kids.filter(
                AnimeSearchResults.prepare(
                    tvShows = tvShows,
                    movies = movies,
                    sortBy = sortBy,
                    query = query
                )
            )
        )
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        Result.failure(error)
    }

    override suspend fun getAnimeDetails(id: Int): Result<AnimeDetailsDto> = try {
        Result.success(api.getAnimeDetails(id = id))
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        Result.failure(error)
    }

    override suspend fun getMovieDetails(id: Int): Result<AnimeDetailsDto> = try {
        Result.success(api.getMovieDetails(id = id))
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        Result.failure(error)
    }

    override suspend fun getMediaDetails(id: Int, mediaType: String, fresh: Boolean): Result<AnimeDetailsDto> = try {
        val api = if (fresh) freshApi else api
        // Everything the title page shows, in one request (and one cache entry the screens share).
        Result.success(
            if (mediaType == "movie") {
                api.getMovieDetails(id = id, appendToResponse = "videos,credits,recommendations")
            } else {
                api.getAnimeDetails(id = id, appendToResponse = "videos,aggregate_credits,recommendations")
            }
        )
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        Result.failure(error)
    }

    override suspend fun getSeasonDetails(animeId: Int, seasonNumber: Int, fresh: Boolean): Result<SeasonDetailsDto> = try {
        Result.success((if (fresh) freshApi else api).getSeasonDetails(id = animeId, seasonNumber = seasonNumber))
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        Result.failure(error)
    }

    override suspend fun addToWatchHistory(anime: AnimeDto) {
        // "Pause watch history" covers everything that records a title, so it is checked here
        // rather than at each caller (Details, the player).
        if (appSettings.current.pauseWatchHistory) return
        val history = getWatchHistory().toMutableList()
        history.removeIf { it.id == anime.id }
        history.add(0, anime)
        if (history.size > 50) history.removeAt(history.lastIndex)

        sharedPreferences.edit().putString(HISTORY_KEY, json.encodeToString(history)).apply()
    }

    override suspend fun getWatchHistory(): List<AnimeDto> {
        val jsonString = sharedPreferences.getString(HISTORY_KEY, null) ?: return emptyList()
        return try {
            json.decodeFromString(jsonString)
        } catch (_: Exception) {
            emptyList()
        }
    }

    override suspend fun clearWatchHistory() {
        sharedPreferences.edit().remove(HISTORY_KEY).apply()
    }

    @kotlinx.serialization.Serializable
    private data class CachedCatalog(val savedAt: Long, val items: List<AnimeDto>)

    private companion object {
        const val HISTORY_KEY = "watch_history_list"
        const val CATALOG_TTL_MS = 3 * 60 * 60 * 1000L
    }
}
