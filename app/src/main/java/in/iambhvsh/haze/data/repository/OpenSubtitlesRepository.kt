package `in`.iambhvsh.haze.data.repository

import android.util.Log
import `in`.iambhvsh.haze.data.remote.HazeCloud
import `in`.iambhvsh.haze.data.remote.model.SubtitleDto
import `in`.iambhvsh.haze.data.streaming.IdMappingService
import `in`.iambhvsh.haze.domain.model.MediaIdentity
import `in`.iambhvsh.haze.domain.repository.SubtitleRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.Locale
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

/**
 * Subtitles from OpenSubtitles' public REST search (rest.opensubtitles.org), which needs no API
 * key, only a User-Agent. It looks titles up by IMDb id, so the TMDB id is mapped first.
 *
 * Files come back gzipped (`.gz`); the player decompresses them when one is selected.
 * This relies on a legacy endpoint OpenSubtitles still serves but no longer documents.
 */
@Singleton
class OpenSubtitlesRepository @Inject constructor(
    private val idMappingService: IdMappingService,
    @Named("StreamingClient") private val client: OkHttpClient,
    private val json: Json
) : SubtitleRepository {

    override suspend fun search(identity: MediaIdentity): List<SubtitleDto> = withContext(Dispatchers.IO) {
        val base = basePath(identity) ?: return@withContext emptyList()
        // The unfiltered query caps its results and often leaves English out, so ask for it separately.
        val results = coroutineScope {
            val english = async { query("$base/sublanguageid-eng") }
            val all = async { query(base) }
            english.await() + all.await()
        }
        val isTv = identity.tmdbType != "movie"
        results.toDtos(
            maxPerLanguage = MAX_PER_LANGUAGE,
            season = identity.season.takeIf { isTv },
            episode = identity.episode.takeIf { isTv }
        )
    }

    /**
     * Every release in one language ([language] is ISO 639-1, like "hi"). The unfiltered search
     * stops at 100 results, so most languages only show up when asked for by name.
     */
    override suspend fun searchLanguage(identity: MediaIdentity, language: String): List<SubtitleDto> =
        withContext(Dispatchers.IO) {
            val base = basePath(identity) ?: return@withContext emptyList()
            val isTv = identity.tmdbType != "movie"
            query("$base/sublanguageid-${languageId(language)}").toDtos(
                maxPerLanguage = MAX_PER_LANGUAGE_ASKED,
                season = identity.season.takeIf { isTv },
                episode = identity.episode.takeIf { isTv }
            )
        }

    private suspend fun basePath(identity: MediaIdentity): String? {
        val imdb = idMappingService.enrich(identity).imdbId
            ?.removePrefix("tt")
            ?.toLongOrNull()
            ?: return null
        // Path segments must be in alphabetical order or the API rejects the query.
        return if (identity.tmdbType == "movie") {
            "imdbid-$imdb"
        } else {
            "episode-${identity.episode}/imdbid-$imdb/season-${identity.season}"
        }
    }

    private fun List<OpenSubtitle>.toDtos(
        maxPerLanguage: Int,
        season: Int?,
        episode: Int?
    ): List<SubtitleDto> =
        rankSubtitles(this, season, episode)
            .groupBy { it.languageName }
            .flatMap { (_, sameLanguage) -> sameLanguage.take(maxPerLanguage) }
            .map { subtitle ->
                SubtitleDto(
                    id = "os_${subtitle.fileId}",
                    url = subtitle.url,
                    display = subtitle.languageName + if (subtitle.hearingImpaired) " (SDH)" else "",
                    language = subtitle.languageCode,
                    isHearingImpaired = subtitle.hearingImpaired,
                    source = SOURCE_NAME,
                    release = subtitle.release
                )
            }

    /** OpenSubtitles' own ids: ISO 639-2/B ("ger", not "deu"), and "pob" for Brazilian Portuguese. */
    private fun languageId(language: String): String =
        BIBLIOGRAPHIC_CODES[language]
            ?: runCatching { Locale.forLanguageTag(language).isO3Language }.getOrNull()?.takeIf { it.isNotEmpty() }
            ?: language

    private fun query(path: String): List<OpenSubtitle> = runCatching {
        val request = Request.Builder()
            .url("$BASE_URL/$path")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@runCatching emptyList()
            val root = json.parseToJsonElement(response.body.string().orEmpty()) as? JsonArray
                ?: return@runCatching emptyList()
            root.mapNotNull { element ->
                val item = element as? JsonObject ?: return@mapNotNull null
                OpenSubtitle(
                    fileId = item.text("IDSubtitleFile") ?: return@mapNotNull null,
                    url = item.text("SubDownloadLink").orEmpty(),
                    format = item.text("SubFormat").orEmpty().lowercase(),
                    languageName = item.text("LanguageName") ?: "Unknown",
                    languageCode = item.text("ISO639"),
                    hearingImpaired = item.text("SubHearingImpaired") == "1",
                    downloads = item.text("SubDownloadsCnt")?.toIntOrNull() ?: 0,
                    release = item.text("MovieReleaseName")?.trim()?.takeIf { it.isNotEmpty() }
                )
            }
        }
    }.onFailure { Log.w(TAG, "OpenSubtitles search failed for $path", it) }.getOrDefault(emptyList())

    private fun JsonObject.text(key: String): String? = (get(key) as? JsonPrimitive)?.contentOrNull

    internal data class OpenSubtitle(
        val fileId: String,
        val url: String,
        val format: String,
        val languageName: String,
        val languageCode: String?,
        val hearingImpaired: Boolean,
        val downloads: Int,
        val release: String?
    )

    companion object {
        const val SOURCE_NAME = "OpenSubtitles"
        const val USER_AGENT = "TemporaryUserAgent"
        private const val TAG = "OpenSubtitles"
        private const val BASE_URL = HazeCloud.OPENSUBTITLES_URL
        private const val MAX_PER_LANGUAGE = 3
        private const val MAX_PER_LANGUAGE_ASKED = 12
        private val BIBLIOGRAPHIC_CODES = mapOf(
            "pb" to "pob", "de" to "ger", "fr" to "fre", "zh" to "chi", "cs" to "cze", "nl" to "dut",
            "el" to "gre", "fa" to "per", "ro" to "rum", "sq" to "alb", "hy" to "arm", "eu" to "baq",
            "my" to "bur", "ka" to "geo", "is" to "ice", "mk" to "mac", "ms" to "may", "sk" to "slo",
            "cy" to "wel", "bo" to "tib"
        )
        private val SUPPORTED_FORMATS = setOf("srt", "vtt")

        internal fun matchesSeasonEpisode(release: String?, season: Int, episode: Int): Boolean {
            if (release.isNullOrBlank()) return false
            val pattern = Regex(
                """(?i)(?:^|[^a-z0-9])(?:s0?$season[.\s_-]*e0?$episode|0?$season[x]0?$episode|season[.\s_-]*0?$season[.\s_-]*episode[.\s_-]*0?$episode)(?:$|[^0-9])"""
            )
            return pattern.containsMatchIn(release)
        }

        internal fun rankSubtitles(
            subtitles: List<OpenSubtitle>,
            season: Int?,
            episode: Int?
        ): List<OpenSubtitle> {
            val boostExact = season != null && season > 1 && episode != null
            return subtitles
                .filter { it.format in SUPPORTED_FORMATS && it.url.isNotBlank() }
                .distinctBy { it.fileId }
                .sortedWith(
                    compareByDescending<OpenSubtitle> { it.languageCode == "en" }
                        .thenBy { it.languageName }
                        .thenByDescending {
                            boostExact && matchesSeasonEpisode(it.release, season, episode)
                        }
                        .thenByDescending { it.downloads }
                )
        }
    }
}
