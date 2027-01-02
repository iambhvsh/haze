package `in`.iambhvsh.haze.domain.repository

import `in`.iambhvsh.haze.data.remote.model.AnimeDetailsDto
import `in`.iambhvsh.haze.data.remote.model.AnimeDto
import `in`.iambhvsh.haze.data.remote.model.SeasonDetailsDto
import `in`.iambhvsh.haze.domain.model.AnimeCatalog
import `in`.iambhvsh.haze.domain.model.BrowseGenre
import `in`.iambhvsh.haze.domain.model.GenreShelf
import `in`.iambhvsh.haze.domain.model.StreamingService

interface AnimeRepository {
    suspend fun getPopularAnime(page: Int): Result<List<AnimeDto>>
    suspend fun getTrendingAnime(timeWindow: String = "day", page: Int = 1): Result<List<AnimeDto>>
    suspend fun getTopRatedAnime(page: Int = 1): Result<List<AnimeDto>>
    suspend fun getAiringTodayAnime(page: Int = 1): Result<List<AnimeDto>>

    suspend fun getCatalog(catalog: AnimeCatalog, forceRefresh: Boolean = false): Result<List<AnimeDto>>

    suspend fun getServiceCatalog(service: StreamingService, forceRefresh: Boolean = false): Result<List<AnimeDto>>

    fun clearCachedCatalogs()

    suspend fun discoverByGenre(genre: BrowseGenre, page: Int): Result<List<AnimeDto>>

    suspend fun discoverShelf(shelf: GenreShelf): Result<List<AnimeDto>>

    suspend fun discoverByLength(mediaType: String, minutes: IntRange, anime: Boolean = false): Result<List<AnimeDto>>

    suspend fun getShortDetails(id: Int, mediaType: String): Result<AnimeDetailsDto>

    suspend fun searchAnime(
        query: String,
        page: Int,
        mediaType: String = "all",
        sortBy: String = "popularity.desc"
    ): Result<List<AnimeDto>>
    suspend fun getAnimeDetails(id: Int): Result<AnimeDetailsDto>
    suspend fun getMovieDetails(id: Int): Result<AnimeDetailsDto>
    suspend fun getMediaDetails(id: Int, mediaType: String, fresh: Boolean = false): Result<AnimeDetailsDto>
    suspend fun getSeasonDetails(animeId: Int, seasonNumber: Int, fresh: Boolean = false): Result<SeasonDetailsDto>
    suspend fun addToWatchHistory(anime: AnimeDto)
    suspend fun getWatchHistory(): List<AnimeDto>
    suspend fun clearWatchHistory()
}
