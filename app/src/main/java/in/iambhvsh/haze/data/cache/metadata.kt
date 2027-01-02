package `in`.iambhvsh.haze.data.cache

import `in`.iambhvsh.haze.data.remote.HazeCloud
import okhttp3.CacheControl
import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import java.io.IOException
import java.util.concurrent.TimeUnit

/** Overrides TMDB's cache headers with explicit lifetimes since TMDB's own are not contractual. */
object MetadataCachePolicy {
    const val TMDB_HOST = "api.themoviedb.org"
    const val CLOUD_HOST = HazeCloud.HOST

    val MAX_STALE_SECONDS: Long = TimeUnit.DAYS.toSeconds(30)

    private val HOUR = TimeUnit.HOURS.toSeconds(1)
    private val DAY = TimeUnit.DAYS.toSeconds(1)

    fun isTmdb(url: HttpUrl): Boolean =
        url.host == TMDB_HOST || (url.host == CLOUD_HOST && url.encodedPath.startsWith("/tmdb/"))

    fun freshSeconds(url: HttpUrl): Long {
        // "/3/movie/550/release_dates" or "/tmdb/movie/550/release_dates" -> ["movie", "550", "release_dates"]
        val segments = url.pathSegments.dropWhile { it == "3" || it == "tmdb" }.filter { it.isNotEmpty() }
        val first = segments.firstOrNull() ?: return HOUR
        return when {
            segments.lastOrNull() in SLOW_CHANGING -> 7 * DAY
            segments.lastOrNull() == "external_ids" -> 30 * DAY
            first == "search" && segments.getOrNull(1) == "keyword" -> 7 * DAY
            first == "search" -> HOUR
            first == "person" -> DAY
            first == "discover" || first == "trending" -> 3 * HOUR
            (first == "tv" || first == "movie") && segments.getOrNull(1)?.toIntOrNull() != null -> 6 * HOUR
            else -> 3 * HOUR
        }
    }

    private val SLOW_CHANGING = setOf("release_dates", "content_ratings")
}

class MetadataCacheHeadersInterceptor(
    private val appliesTo: (HttpUrl) -> Boolean = MetadataCachePolicy::isTmdb
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val response = chain.proceed(request)
        if (request.method != "GET" || !appliesTo(request.url)) return response
        // 304 too: its headers replace the stored ones when a refresh revalidates.
        if (response.code != 200 && response.code != 304) return response
        return response.newBuilder()
            .removeHeader("Pragma")
            .removeHeader("Expires")
            .apply { if (response.header("Vary")?.trim() == "*") removeHeader("Vary") }
            .header("Cache-Control", "public, max-age=${MetadataCachePolicy.freshSeconds(request.url)}")
            .build()
    }
}

/** Falls back to stale cache entries on network errors, 429s, or 5xx responses. */
class StaleIfErrorInterceptor(
    private val maxStaleSeconds: Long = MetadataCachePolicy.MAX_STALE_SECONDS,
    private val appliesTo: (HttpUrl) -> Boolean = MetadataCachePolicy::isTmdb
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (request.method != "GET" || !appliesTo(request.url)) return chain.proceed(request)

        val response = try {
            chain.proceed(request)
        } catch (error: IOException) {
            if (chain.call().isCanceled()) throw error
            return cached(chain) ?: throw error
        }
        if (response.code < 500 && response.code != 429) return response

        // Keep the error to hand back if nothing is cached; its body is small.
        val errorBody = response.body.let { body -> body.bytes().toResponseBody(body.contentType()) }
        response.close()
        return cached(chain) ?: response.newBuilder().body(errorBody).build()
    }

    private fun cached(chain: Interceptor.Chain): Response? {
        val request = chain.request().newBuilder()
            .cacheControl(
                CacheControl.Builder()
                    .onlyIfCached()
                    .maxStale(maxStaleSeconds.toInt(), TimeUnit.SECONDS)
                    .build()
            )
            .build()
        val response = try {
            chain.proceed(request)
        } catch (_: IOException) {
            return null
        }
        // Nothing usable stored: OkHttp answers 504 without touching the network.
        if (!response.isSuccessful) {
            response.close()
            return null
        }
        return response
    }
}

class ForceRefreshInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (request.header("Cache-Control") != null) return chain.proceed(request)
        return chain.proceed(request.newBuilder().cacheControl(CacheControl.FORCE_NETWORK).build())
    }
}
