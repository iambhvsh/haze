package `in`.iambhvsh.haze.data.streaming.anime

import `in`.iambhvsh.haze.data.remote.TmdbApi
import `in`.iambhvsh.haze.domain.model.MediaIdentity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import java.io.IOException
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton
import kotlin.math.abs

data class AnimeEpisodeRef(
    val anilistId: Int,
    val malId: Int?,
    val episode: Int,
    val titles: List<String>
)

/** Maps TMDB episodes to AniList IDs via api.ani.zip and AniList sequel walking; non-anime maps to null. */
@Singleton
class AnimeEpisodeMapper @Inject constructor(
    @Named("StreamingClient") private val client: OkHttpClient,
    private val tmdbApi: TmdbApi,
    private val json: Json
) {
    private val locks = ConcurrentHashMap<String, Mutex>()
    private val refs = ConcurrentHashMap<String, Optional>()
    private val entries = ConcurrentHashMap<Int, Entry>()
    private val roots = ConcurrentHashMap<String, Optional>()

    suspend fun map(identity: MediaIdentity): AnimeEpisodeRef? = withContext(Dispatchers.IO) {
        refs[identity.cacheKey]?.let { return@withContext it.ref }
        locks.getOrPut(identity.cacheKey) { Mutex() }.withLock {
            refs[identity.cacheKey]?.let { return@withLock it.ref }
            val ref = runCatching { lookup(identity) }.getOrElse { error ->
                // Network trouble (or cancellation) is not an answer: don't cache it.
                if (error is IOException || error is CancellationException) throw error else null
            }
            if (ref != null) refs[identity.cacheKey] = Optional(ref)
            ref
        }
    }

    private suspend fun lookup(identity: MediaIdentity): AnimeEpisodeRef? {
        val isMovie = identity.tmdbType == "movie"
        val rootId = rootAnilistId(identity.tmdbId, isMovie) ?: return null
        val root = entry(rootId) ?: return null
        if (isMovie) return root.ref(1)

        // Walk the sequel chain lazily; most requests are for the first entry.
        val chain = mutableListOf(root)
        var cursor = root
        while (chain.size < MAX_CHAIN) {
            val next = cursor.sequelId?.let { entry(it) } ?: break
            if (chain.any { it.anilistId == next.anilistId }) break
            chain += next
            cursor = next
        }

        // TMDB seasons diverge from TVDB on long-running anime; match air date and absolute offset first.
        val airDate = (
            try {
                tmdbApi.getSeasonDetails(identity.tmdbId, identity.season)
                    .episodes.firstOrNull { it.episodeNumber == identity.episode }?.airDate
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            )?.takeIf { it.length >= 10 }?.take(10)

        val absoluteEpisode = if (identity.season > 1) {
            try {
                val seasons = tmdbApi.getAnimeDetails(identity.tmdbId, appendToResponse = null)
                    .seasons.orEmpty()
                val priorEpisodes = seasons
                    .filter { it.seasonNumber in 1 until identity.season }
                    .sumOf { it.episodeCount }
                if (priorEpisodes > 0) priorEpisodes + identity.episode else null
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
        } else {
            identity.episode
        }

        return resolveChainEpisode(
            chain = chain,
            season = identity.season,
            episode = identity.episode,
            airDate = airDate,
            absoluteEpisode = absoluteEpisode
        )
    }

    private fun rootAnilistId(tmdbId: Int, isMovie: Boolean): Int? {
        val key = "${if (isMovie) "movie" else "tv"}:$tmdbId"
        roots[key]?.let { return it.ref?.anilistId }
        val body = fetchAnizipText(client, "$ANIZIP_BASE_URL/mappings?themoviedb_id=$tmdbId") ?: run {
            roots[key] = Optional(null)
            return null
        }
        val mappings = json.parseToJsonElement(body).jsonObject["mappings"]?.jsonObject
        val type = mappings?.get("type")?.jsonPrimitive?.contentOrNull
        // TMDB movie and TV ids share numbers; the entry's type says which one ani.zip matched.
        val id = mappings?.get("anilist_id")?.jsonPrimitive?.intOrNull
            ?.takeIf { (type == "MOVIE") == isMovie }
        roots[key] = Optional(id?.let { AnimeEpisodeRef(it, null, 1, emptyList()) })
        return id
    }

    private fun entry(anilistId: Int): Entry? {
        entries[anilistId]?.let { return it }
        val media = fetchAnilistMedia(client, json, anilistId) ?: return null
        val episodes = fetchAnizipText(client, "$ANIZIP_BASE_URL/mappings?anilist_id=$anilistId")
            ?.let { parseAnizipEpisodes(json, it) }
            .orEmpty()
        return parseAnilistEntry(anilistId, media, episodes).also { entries[anilistId] = it }
    }

    private data class Optional(val ref: AnimeEpisodeRef?)

    internal data class EpisodeMapping(
        val anilistEpisode: Int,
        val season: Int?,
        val number: Int?,
        val absoluteEpisode: Int? = null,
        val airDate: String? = null
    )

    internal data class Entry(
        val anilistId: Int,
        val malId: Int?,
        val titles: List<String>,
        val episodeCount: Int?,
        val sequelId: Int?,
        val episodes: List<EpisodeMapping>
    ) {
        fun ref(episode: Int) = AnimeEpisodeRef(anilistId, malId, episode, titles)
    }

    internal companion object {
        const val MAX_CHAIN = 12

        /** Matches by air date (+/-1 day, disambiguating same-day double episodes), absolute/cour offset, TVDB season/ep, then S1 fallback. */
        fun resolveChainEpisode(
            chain: List<Entry>,
            season: Int,
            episode: Int,
            airDate: String?,
            absoluteEpisode: Int?
        ): AnimeEpisodeRef? {
            if (chain.isEmpty()) return null

            val targetDate = airDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

            if (airDate != null) {
                val exactDateMatches = chain.flatMap { entry ->
                    entry.episodes.filter { it.airDate == airDate }.map { entry to it }
                }
                pickBestDateMatch(exactDateMatches, episode, absoluteEpisode)
                    ?.let { (entry, mapping) -> return entry.ref(mapping.anilistEpisode) }

                if (targetDate != null) {
                    val nearDateMatches = chain.flatMap { entry ->
                        entry.episodes.filter { mapping ->
                            val epDate = mapping.airDate?.let { d -> runCatching { LocalDate.parse(d) }.getOrNull() }
                            epDate != null && abs(ChronoUnit.DAYS.between(epDate, targetDate)) <= 1L
                        }.map { entry to it }
                    }
                    pickBestDateMatch(nearDateMatches, episode, absoluteEpisode)
                        ?.let { (entry, mapping) -> return entry.ref(mapping.anilistEpisode) }
                }
            }

            if (absoluteEpisode != null && absoluteEpisode > 0) {
                chain.forEach { entry ->
                    entry.episodes.firstOrNull { it.absoluteEpisode == absoluteEpisode }
                        ?.let { return entry.ref(it.anilistEpisode) }
                }
                var remaining = absoluteEpisode
                for (entry in chain) {
                    val count = entry.episodeCount ?: break
                    if (count <= 0) break
                    if (remaining <= count) return entry.ref(remaining)
                    remaining -= count
                }
            }

            chain.forEach { entry ->
                entry.episodes.firstOrNull { mapping ->
                    mapping.season == season &&
                        mapping.number == episode &&
                        isAirDateCompatible(targetDate, mapping.airDate)
                }?.let { return entry.ref(it.anilistEpisode) }
            }

            val root = chain.first()
            if (season == 1 && (root.episodeCount == null || episode <= root.episodeCount)) {
                val rootEp = root.episodes.firstOrNull { it.anilistEpisode == episode }
                if (rootEp == null || isAirDateCompatible(targetDate, rootEp.airDate)) {
                    return root.ref(episode)
                }
            }
            return null
        }

        private fun pickBestDateMatch(
            matches: List<Pair<Entry, EpisodeMapping>>,
            episode: Int,
            absoluteEpisode: Int?
        ): Pair<Entry, EpisodeMapping>? {
            if (matches.size <= 1) return matches.firstOrNull()
            if (absoluteEpisode != null && absoluteEpisode > 0) {
                matches.firstOrNull { (_, mapping) -> mapping.absoluteEpisode == absoluteEpisode }
                    ?.let { return it }
            }
            matches.firstOrNull { (_, mapping) -> mapping.number == episode }
                ?.let { return it }
            return matches.firstOrNull()
        }

        private fun isAirDateCompatible(targetDate: LocalDate?, candidateAirDate: String?): Boolean {
            if (targetDate == null || candidateAirDate == null) return true
            val candidateDate = runCatching { LocalDate.parse(candidateAirDate) }.getOrNull() ?: return true
            return abs(ChronoUnit.DAYS.between(candidateDate, targetDate)) <= 7L
        }
    }
}
