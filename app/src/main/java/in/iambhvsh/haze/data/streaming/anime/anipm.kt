package `in`.iambhvsh.haze.data.streaming.anime

import `in`.iambhvsh.haze.data.streaming.providers.WebEmbedResolver
import `in`.iambhvsh.haze.domain.model.HLS_MIME_TYPE
import `in`.iambhvsh.haze.domain.model.StreamAudio
import `in`.iambhvsh.haze.domain.model.VideoServer
import kotlin.jvm.Volatile
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class AnipmBetaProvider(
    spec: AnimeSiteSpec,
    mapper: AnimeEpisodeMapper,
    private val client: OkHttpClient,
    private val json: Json
) : AnimeSiteProvider(spec, mapper) {

    private val libraryClient by lazy {
        client.newBuilder().callTimeout(LIBRARY_TIMEOUT_MS, TimeUnit.MILLISECONDS).build()
    }

    override suspend fun streams(ref: AnimeEpisodeRef): List<VideoServer> {
        val meta = meta(ref.anilistId) ?: return emptyList()
        if (ref.episode !in meta.episodes) return emptyList()
        val episode = ref.episode.toString().padStart(4, '0')

        fun serverFor(folder: String): VideoServer? {
            val master = "${meta.origin}/hls/$folder/E$episode/master.m3u8"
            val playlist = runCatching { client.fetch(master) }.getOrNull() ?: return null
            if (!playlist.trimStart('\uFEFF', ' ', '\t', '\r', '\n').startsWith("#EXTM3U")) return null
            return VideoServer(
                id = "$id-${ref.anilistId}-${ref.episode}",
                providerId = id,
                providerName = spec.name,
                name = "AniPM Beta · ${StreamAudio.MULTI.label}",
                url = master,
                quality = bestPlaylistQuality(playlist),
                audio = StreamAudio.MULTI,
                mimeType = HLS_MIME_TYPE
            )
        }

        serverFor(meta.folder)?.let { return listOf(it) }
        val actual = libraryFolder(meta.origin, ref.anilistId)?.takeIf { it != meta.folder } ?: return emptyList()
        return listOfNotNull(serverFor(actual))
    }

    private fun meta(anilistId: Int): BetaMeta? = runCatching {
        val root = json.parseToJsonElement(
            client.fetch("$base/api/anime/beta-server/$anilistId", mapOf("Accept" to "application/json", "Referer" to "$base/"))
        ).jsonObject
        if (root["available"]?.jsonPrimitive?.booleanOrNull != true) return null
        val origin = root["origin"]?.jsonPrimitive?.contentOrNull?.trimEnd('/')?.takeIf { it.startsWith("https://") } ?: return null
        val folder = anipmBetaFolder(root["path"]?.jsonPrimitive?.contentOrNull, anilistId) ?: return null
        val episodes = (root["episodes"] as? JsonArray)?.mapNotNull { it.jsonPrimitive.intOrNull }?.toSet().orEmpty()
        BetaMeta(origin, folder, episodes)
    }.getOrNull()

    @Synchronized
    private fun libraryFolder(origin: String, anilistId: Int): String? {
        val cached = libraryRaw
        if (cached != null && System.currentTimeMillis() - libraryFetchedAt < LIBRARY_TTL_MS) {
            return anipmLibraryFolder(cached, anilistId)
        }
        val fresh = runCatching { libraryClient.fetch("$origin/library.json") }.getOrNull()
            ?: return cached?.let { anipmLibraryFolder(it, anilistId) }
        libraryRaw = fresh
        libraryFetchedAt = System.currentTimeMillis()
        return anipmLibraryFolder(fresh, anilistId)
    }

    private data class BetaMeta(val origin: String, val folder: String, val episodes: Set<Int>)

    private companion object {
        const val LIBRARY_TTL_MS = 30 * 60 * 1000L
        const val LIBRARY_TIMEOUT_MS = 15_000L
        @Volatile var libraryRaw: String? = null
        @Volatile var libraryFetchedAt: Long = 0L
    }
}

internal fun anipmBetaFolder(path: String?, anilistId: Int): String? {
    val slug = path.orEmpty().trimEnd('/').substringAfterLast('/')
    if (slug.isEmpty()) return null
    val dash = slug.lastIndexOf('-')
    if (dash <= 0) return null
    val id = slug.substring(dash + 1).toIntOrNull() ?: return null
    if (id != anilistId) return null
    val name = slug.substring(0, dash)
    if (name.isEmpty() || name.any { !it.isLetterOrDigit() && it != '-' }) return null
    return "$id-$name"
}

internal fun anipmLibraryFolder(raw: String, anilistId: Int): String? = runCatching {
    val root = Json.parseToJsonElement(raw) as? JsonObject ?: return@runCatching null
    val titles = root["titles"] as? JsonArray ?: return@runCatching null
    for (title in titles) {
        if (title !is JsonObject) continue
        if (title["id"]?.jsonPrimitive?.intOrNull != anilistId) continue
        val folder = (title["lib"] as? JsonObject)?.get("folder")?.jsonPrimitive?.contentOrNull
            ?.takeIf { it.isNotBlank() && it.none { c -> c.isWhitespace() || c == '/' || c == '\\' } }
        if (folder != null) return@runCatching folder
    }
    null
}.getOrNull()

class AnipmDefaultProvider(
    spec: AnimeSiteSpec,
    mapper: AnimeEpisodeMapper,
    private val client: OkHttpClient,
    private val json: Json,
    private val webEmbed: WebEmbedResolver
) : AnimeSiteProvider(spec, mapper) {

    override val isFallback: Boolean = true
    @Volatile private var activeBase: String = base

    private val settlar by lazy {
        AnipmSettlarResolver(client, json, webEmbed, id, spec.name, "AniPM Default")
    }

    override suspend fun streams(ref: AnimeEpisodeRef): List<VideoServer> =
        settlar.resolveChannels(activeBase, base, { activeBase = it }, ref)
}
