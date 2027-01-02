package `in`.iambhvsh.haze.data.streaming

import `in`.iambhvsh.haze.data.local.dao.IdMappingDao
import `in`.iambhvsh.haze.data.local.entity.IdMappingEntity
import `in`.iambhvsh.haze.data.remote.TmdbApi
import `in`.iambhvsh.haze.domain.model.MediaIdentity
import kotlinx.coroutines.CancellationException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Caches TMDB to provider id lookups in Room with expiry and offline fallback.
 */
@Singleton
class IdMappingService @Inject constructor(
    private val tmdbApi: TmdbApi,
    private val mappingDao: IdMappingDao
) {
    private var sweptExpired = false

    suspend fun enrich(identity: MediaIdentity): MediaIdentity {
        if (!sweptExpired) {
            // Only remove rows well past TTL so expired entries remain available offline.
            try {
                mappingDao.deleteOlderThan(now() - SWEEP_AFTER_MS)
                sweptExpired = true
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                sweptExpired = true
            }
        }
        if (!identity.imdbId.isNullOrBlank()) return identity

        val cacheKey = "tmdb-external:${identity.tmdbType}:${identity.tmdbId}"
        val cached = mappingDao.get(cacheKey)
        if (cached != null && isFresh(cached.resolvedAt, now())) {
            return identity.copy(imdbId = cached.providerMediaId)
        }

        return try {
            val externalIds = tmdbApi.getExternalIds(identity.tmdbType, identity.tmdbId)
            val imdbId = externalIds.imdbId?.takeIf { it.isNotBlank() } ?: return identity
            mappingDao.insert(
                IdMappingEntity(
                    cacheKey = cacheKey,
                    providerId = "imdb",
                    providerMediaId = imdbId,
                    resolvedAt = now()
                )
            )
            identity.copy(imdbId = imdbId)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            identity.copy(imdbId = cached?.providerMediaId)
        }
    }

    suspend fun clear() = mappingDao.clear()

    private fun now(): Long = System.currentTimeMillis()

    internal companion object {
        internal const val TTL_MS = 30L * 24 * 60 * 60 * 1000
        private const val SWEEP_AFTER_MS = 6 * TTL_MS

        internal fun isFresh(resolvedAt: Long, now: Long): Boolean =
            now - resolvedAt in 0 until TTL_MS
    }
}
