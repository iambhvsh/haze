package `in`.iambhvsh.haze.data.repository

import android.util.Log
import `in`.iambhvsh.haze.data.remote.HazeCloud
import `in`.iambhvsh.haze.data.streaming.BROWSER_USER_AGENT
import `in`.iambhvsh.haze.data.streaming.IdMappingService
import `in`.iambhvsh.haze.data.streaming.anime.AnimeEpisodeMapper
import `in`.iambhvsh.haze.domain.model.MediaIdentity
import `in`.iambhvsh.haze.domain.model.SkipSegment
import `in`.iambhvsh.haze.domain.model.SkipType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

/**
 * Fetches intro, recap, and credits skip segments from AniSkip (MAL id) and TheIntroDB (IMDb id)
 * concurrently, merging missing segment types so both sources complement each other.
 */
@Singleton
class SkipTimesRepository @Inject constructor(
    @Named("StreamingClient") private val client: OkHttpClient,
    private val json: Json,
    private val episodeMapper: AnimeEpisodeMapper,
    private val idMappingService: IdMappingService
) {
    private val malIds = ConcurrentHashMap<String, Int>()

    suspend fun segmentsFor(identity: MediaIdentity, seasonYear: Int?): List<SkipSegment> =
        withContext(Dispatchers.IO) {
            val isMovie = identity.tmdbType == "movie"
            coroutineScope {
                val aniSkipJob = async { fetchAniSkip(identity, isMovie, seasonYear) }
                val introDbJob = async { fetchIntroDb(identity, isMovie) }
                mergeSegments(aniSkipJob.await(), introDbJob.await())
            }
        }

    private suspend fun fetchAniSkip(
        identity: MediaIdentity,
        isMovie: Boolean,
        seasonYear: Int?
    ): List<SkipSegment> {
        val mapped = try {
            episodeMapper.map(identity)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Log.w(TAG, "Episode mapping failed for ${identity.title}: ${error.message}")
            null
        }
        val fromMapping = mapped?.malId?.let { malId ->
            try {
                skipTimes(malId, if (isMovie) 1 else mapped.episode)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Log.w(TAG, "AniSkip failed for MAL $malId: ${error.message}")
                null
            }
        }
        if (!fromMapping.isNullOrEmpty()) return fromMapping
        if (mapped?.malId != null && fromMapping != null) return emptyList()

        return try {
            val malId = malIdFor(identity.title, isMovie, seasonYear)
            if (malId != null) skipTimes(malId, if (isMovie) 1 else identity.episode) else emptyList()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Log.w(TAG, "No AniSkip times for ${identity.title}: ${error.message}")
            emptyList()
        }
    }

    private suspend fun fetchIntroDb(identity: MediaIdentity, isMovie: Boolean): List<SkipSegment> = try {
        val imdbId = idMappingService.enrich(identity).imdbId
            ?.takeIf { IMDB_ID_REGEX.matches(it) }
            ?: return emptyList()
        introDbSegments(imdbId, isMovie, identity.season, identity.episode)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        Log.w(TAG, "IntroDB failed for ${identity.title}: ${error.message}")
        emptyList()
    }

    private fun mergeSegments(primary: List<SkipSegment>, secondary: List<SkipSegment>): List<SkipSegment> {
        if (secondary.isEmpty()) return primary
        if (primary.isEmpty()) return secondary
        val coveredTypes = primary.map { it.type }.toSet()
        return (primary + secondary.filterNot { it.type in coveredTypes }).sortedBy { it.startMs }
    }

    private fun malIdFor(title: String, isMovie: Boolean, seasonYear: Int?): Int? {
        val key = "$title|$isMovie|$seasonYear"
        malIds[key]?.let { return it }

        val body = buildJsonObject {
            put("query", ANILIST_QUERY)
            putJsonObject("variables") { put("search", title) }
        }.toString()
        val request = Request.Builder()
            .url("https://graphql.anilist.co")
            .post(body.toRequestBody("application/json".toMediaType()))
            .header("Accept", "application/json")
            .header("User-Agent", BROWSER_USER_AGENT)
            .build()
        val text = client.newCall(request).execute().use { if (it.isSuccessful) it.body.string() else null } ?: return null
        val media = json.decodeFromString(AniListResponse.serializer(), text).data?.page?.media.orEmpty()
            .filter { it.idMal != null }

        // Prefer full series over ONA shorts/specials that often rank higher in search.
        val formatGroups = if (isMovie) listOf(setOf("MOVIE")) else listOf(setOf("TV"), setOf("TV_SHORT", "ONA"))
        val candidates = formatGroups.asSequence()
            .map { formats -> media.filter { it.format in formats } }
            .firstOrNull { group -> group.isNotEmpty() && (seasonYear == null || group.any { it.startDate?.year == seasonYear }) }
            ?: formatGroups.asSequence().map { formats -> media.filter { it.format in formats } }.firstOrNull { it.isNotEmpty() }
            ?: return null
        // Later seasons are separate AniList entries; the one that started the year the TMDB season did wins.
        val chosen = seasonYear?.let { year -> candidates.firstOrNull { it.startDate?.year == year } }
            ?: candidates.firstOrNull()
            ?: return null
        return chosen.idMal?.also { malIds[key] = it }
    }

    private fun skipTimes(malId: Int, episode: Int): List<SkipSegment> {
        val url = "${HazeCloud.ANISKIP_URL}/skip-times/$malId/$episode" +
            "?types=op&types=ed&types=recap&types=mixed-op&types=mixed-ed&episodeLength=0"
        val request = Request.Builder().url(url).header("User-Agent", BROWSER_USER_AGENT).build()
        val text = client.newCall(request).execute().use { response ->
            when {
                response.isSuccessful -> response.body.string()
                // AniSkip answers 404 when an episode has no submissions.
                response.code == 404 -> return emptyList()
                else -> throw java.io.IOException("AniSkip returned HTTP ${response.code}")
            }
        }
        val response = json.decodeFromString(AniSkipResponse.serializer(), text)
        if (!response.found) return emptyList()
        return response.results.mapNotNull { result ->
            val type = when (result.skipType) {
                "op", "mixed-op" -> SkipType.INTRO
                "recap" -> SkipType.RECAP
                "ed", "mixed-ed" -> SkipType.CREDITS
                else -> return@mapNotNull null
            }
            val interval = result.interval ?: return@mapNotNull null
            SkipSegment(
                type = type,
                startMs = (interval.startTime * 1000).toLong(),
                endMs = (interval.endTime * 1000).toLong(),
                episodeLengthMs = (result.episodeLength * 1000).toLong()
            ).takeIf { it.endMs > it.startMs }
        }.sortedBy { it.startMs }
    }

    private fun introDbSegments(imdbId: String, isMovie: Boolean, season: Int, episode: Int): List<SkipSegment> {
        val url = if (isMovie) {
            "$INTRODB_URL?imdb_id=$imdbId&is_movie=true"
        } else {
            "$INTRODB_URL?imdb_id=$imdbId&season=$season&episode=$episode"
        }
        val request = Request.Builder().url(url).header("User-Agent", BROWSER_USER_AGENT).build()
        val text = client.newCall(request).execute().use { response ->
            when {
                response.isSuccessful -> response.body.string()
                response.code == 404 -> return emptyList()
                else -> throw java.io.IOException("IntroDB returned HTTP ${response.code}")
            }
        }
        val response = json.decodeFromString(IntroDbResponse.serializer(), text)
        return buildList {
            response.intro?.toSegment(SkipType.INTRO)?.let(::add)
            response.recap?.toSegment(SkipType.RECAP)?.let(::add)
            response.outro?.toSegment(SkipType.CREDITS)?.let(::add)
        }.sortedBy { it.startMs }
    }

    private companion object {
        const val TAG = "SkipTimes"
        const val INTRODB_URL = HazeCloud.INTRODB_URL
        val IMDB_ID_REGEX = Regex("^tt\\d{7,9}$")
        const val ANILIST_QUERY =
            $$"query ($search: String) { Page(perPage: 10) { media(search: $search, type: ANIME) " +
                "{ idMal format startDate { year } } } }"
    }
}

@Serializable
private data class AniListResponse(val data: AniListData? = null)

@Serializable
private data class AniListData(@kotlinx.serialization.SerialName("Page") val page: AniListPage? = null)

@Serializable
private data class AniListPage(val media: List<AniListMedia> = emptyList())

@Serializable
private data class AniListMedia(val idMal: Int? = null, val format: String? = null, val startDate: AniListDate? = null)

@Serializable
private data class AniListDate(val year: Int? = null)

@Serializable
private data class AniSkipResponse(val found: Boolean = false, val results: List<AniSkipResult> = emptyList())

@Serializable
private data class AniSkipResult(
    val skipType: String? = null,
    val interval: AniSkipInterval? = null,
    val episodeLength: Double = 0.0
)

@Serializable
private data class AniSkipInterval(val startTime: Double = 0.0, val endTime: Double = 0.0)

@Serializable
private data class IntroDbResponse(
    val intro: IntroDbSegment? = null,
    val recap: IntroDbSegment? = null,
    val outro: IntroDbSegment? = null
)

@Serializable
private data class IntroDbSegment(
    @kotlinx.serialization.SerialName("start_ms") val startMs: Long = 0L,
    @kotlinx.serialization.SerialName("end_ms") val endMs: Long = 0L
) {
    fun toSegment(type: SkipType): SkipSegment? =
        SkipSegment(type = type, startMs = startMs, endMs = endMs, episodeLengthMs = 0L)
            .takeIf { it.endMs > it.startMs }
}
