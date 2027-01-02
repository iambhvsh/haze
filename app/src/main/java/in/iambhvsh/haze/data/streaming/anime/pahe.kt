package `in`.iambhvsh.haze.data.streaming.anime

import `in`.iambhvsh.haze.domain.model.StreamAudio
import `in`.iambhvsh.haze.domain.model.StreamQuality
import `in`.iambhvsh.haze.domain.model.VideoServer
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import java.util.concurrent.ConcurrentHashMap

/**
 * animepahe: sits behind a Cloudflare JavaScript challenge, cleared once in a hidden WebView
 * ([CloudflareClearance]); its kwik player pages hide the HLS URL in a p.a.c.k.e.r script.
 * Challenges that need the user (Turnstile) make this source fail; the others still play.
 */
class AnimePaheProvider(
    spec: AnimeSiteSpec,
    mapper: AnimeEpisodeMapper,
    private val client: OkHttpClient,
    private val json: Json,
    private val clearance: CloudflareClearance
) : AnimeSiteProvider(spec, mapper) {
    private val sessions = ConcurrentHashMap<Int, String>()

    override suspend fun streams(ref: AnimeEpisodeRef): List<VideoServer> {
        val session = animeSession(ref) ?: return emptyList()
        val episodeSession = episodeSession(session, ref.episode) ?: return emptyList()
        val play = clearance.fetch("$base/play/$session/$episodeSession", referer = "$base/")
        val buttons = Regex("""<button[^>]*data-src="[^"]*"[^>]*>""").findAll(play)
            .map { dataAttributes(it.value) }
            .filter { !it["src"].isNullOrBlank() }
            .sortedByDescending { it["resolution"]?.toIntOrNull() ?: 0 }
            .toList()
        return coroutineScope {
            buttons.map { button ->
                async {
                    runCatching {
                        val kwik = button.getValue("src")
                        val kwikUrl = kwik.toHttpUrl()
                        val html = client.fetch(kwik, mapOf("Referer" to "$base/"))
                        val m3u8 = Regex("""https?://[^'"\\\s]+\.m3u8[^'"\\\s]*""")
                            .find(PackerUnpacker.unpack(html))?.value
                            ?: return@runCatching null
                        val audio = if (button["audio"] == "eng") StreamAudio.DUB else StreamAudio.SUB
                        val resolution = button["resolution"].orEmpty()
                        VideoServer(
                            id = "$id-${m3u8.hashCode()}",
                            providerId = id,
                            providerName = spec.name,
                            name = "${button["fansub"]?.let(::decodeHtml) ?: "Kwik"} · ${audio.label}",
                            url = m3u8,
                            quality = StreamQuality.parse("${resolution}p"),
                            audio = audio,
                            headers = mapOf(
                                "Referer" to "${kwikUrl.scheme}://${kwikUrl.host}/",
                                "User-Agent" to clearance.userAgent()
                            ),
                            audioLanguage = if (audio == StreamAudio.DUB) "English" else "Japanese"
                        )
                    }.getOrNull()
                }
            }.awaitAll().filterNotNull()
        }
    }

    private suspend fun api(query: String) =
        json.parseToJsonElement(clearance.fetch("$base/api?$query")).jsonObject

    private suspend fun animeSession(ref: AnimeEpisodeRef): String? {
        sessions[ref.anilistId]?.let { return it }
        val links = Regex(
            "anilist\\.co/anime/${ref.anilistId}\\b|myanimelist\\.net/anime/${ref.malId ?: "none"}\\b"
        )
        for (title in ref.titles) {
            val results = api("m=search&q=${title.urlEncoded()}")["data"]
                ?.let { it as? JsonArray }
                .orEmpty()
                .mapNotNull { it.jsonObject["session"]?.jsonPrimitive?.contentOrNull }
            for (session in results.take(3)) {
                if (links.containsMatchIn(clearance.fetch("$base/anime/$session"))) {
                    sessions[ref.anilistId] = session
                    return session
                }
            }
        }
        return null
    }

    /**
     * animepahe keeps counting across seasons (a second season may start at 13), so episodes are
     * renumbered from the first one listed; only the page holding [episode] is fetched.
     */
    private suspend fun episodeSession(session: String, episode: Int): String? {
        val first = api("m=release&id=$session&sort=episode_asc&page=1")
        val firstData = first["data"] as? JsonArray ?: return null
        val firstNumber = firstData.firstOrNull()?.jsonObject?.get("episode")?.jsonPrimitive?.contentOrNull
            ?.toDoubleOrNull()?.toInt() ?: return null
        val offset = (firstNumber - 1).coerceAtLeast(0)
        val perPage = first["per_page"]?.jsonPrimitive?.contentOrNull?.toIntOrNull()?.takeIf { it > 0 }
            ?: firstData.size.coerceAtLeast(1)
        val target = episode + offset
        val page = (target - firstNumber) / perPage + 1
        val data = if (page <= 1) {
            firstData
        } else {
            api("m=release&id=$session&sort=episode_asc&page=$page")["data"]
                as? JsonArray ?: return null
        }
        return data.map { it.jsonObject }
            .firstOrNull { it["episode"]?.jsonPrimitive?.contentOrNull?.toDoubleOrNull() == target.toDouble() }
            ?.get("session")?.jsonPrimitive?.contentOrNull
    }
}
