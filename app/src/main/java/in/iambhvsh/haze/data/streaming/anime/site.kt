package `in`.iambhvsh.haze.data.streaming.anime

import `in`.iambhvsh.haze.data.streaming.StreamProvider
import `in`.iambhvsh.haze.data.streaming.hosters.HosterExtractors
import `in`.iambhvsh.haze.domain.model.HLS_MIME_TYPE
import `in`.iambhvsh.haze.domain.model.MediaIdentity
import `in`.iambhvsh.haze.domain.model.StreamAudio
import `in`.iambhvsh.haze.domain.model.VideoServer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

data class AnimeSiteSpec(
    val id: String,
    val name: String,
    val baseUrl: String,
    val priority: Int
)

abstract class AnimeSiteProvider(
    protected val spec: AnimeSiteSpec,
    private val mapper: AnimeEpisodeMapper
) : StreamProvider {
    override val id: String = "anime-${spec.id}"
    override val displayName: String = spec.name
    override val priority: Int = spec.priority
    override val isEnabled: Boolean = true

    protected val base: String = spec.baseUrl.trimEnd('/')

    override suspend fun resolve(identity: MediaIdentity): Result<List<VideoServer>> = try {
        val ref = mapper.map(identity)
        if (ref == null) {
            Result.success(emptyList())
        } else {
            Result.success(withContext(Dispatchers.IO) { streams(ref) })
        }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        Result.failure(error)
    }

    protected abstract suspend fun streams(ref: AnimeEpisodeRef): List<VideoServer>
}

internal fun String.urlEncoded(): String = URLEncoder.encode(this, "UTF-8")

internal fun decodeHtml(value: String): String = value
    .replace("&#039;", "'")
    .replace("&quot;", "\"")
    .replace("&lt;", "<")
    .replace("&gt;", ">")
    .replace("&amp;", "&")

internal fun dataAttributes(tag: String): Map<String, String> =
    Regex("""data-([\w-]+)="([^"]*)"""").findAll(tag).associate { it.groupValues[1] to it.groupValues[2] }

class AnikotoProvider(
    spec: AnimeSiteSpec,
    mapper: AnimeEpisodeMapper,
    private val client: OkHttpClient,
    private val json: Json,
    private val megaplay: MegaplayExtractor,
    private val hosters: HosterExtractors
) : AnimeSiteProvider(spec, mapper) {
    private val showPages = ConcurrentHashMap<Int, String>()
    private val episodeLists = ConcurrentHashMap<String, List<Map<String, String>>>()

    private val ajax get() = mapOf("X-Requested-With" to "XMLHttpRequest", "Referer" to "$base/")

    override suspend fun streams(ref: AnimeEpisodeRef): List<VideoServer> {
        val page = showPage(ref) ?: return emptyList()
        val episode = episodes(page).firstOrNull { it["num"]?.toDoubleOrNull() == ref.episode.toDouble() }
            ?: return emptyList()
        val ids = episode["ids"] ?: return emptyList()
        val html = ajaxResult(client.fetch("$base/ajax/server/list?servers=$ids", ajax))

        val servers = listOf(StreamAudio.SUB to "sub", StreamAudio.DUB to "dub").flatMap { (audio, type) ->
            val block = Regex("""data-type="$type">(.*?)</ul>""", RegexOption.DOT_MATCHES_ALL)
                .find(html)?.groupValues?.get(1).orEmpty()
            Regex("""data-link-id="([^"]+)"[^>]*>([^<]+)<""").findAll(block)
                .map { Triple(audio, it.groupValues[1], it.groupValues[2].trim()) }
                .toList()
        }
        return coroutineScope {
            servers.map { (audio, linkId, label) ->
                async {
                    try {
                        val result = json.parseToJsonElement(
                            client.fetch("$base/ajax/server?get=$linkId", ajax)
                        ).jsonObject["result"]?.jsonObject
                        val url = result?.get("url")?.jsonPrimitive?.contentOrNull.orEmpty()
                        when {
                            "megaplay" in url -> megaplay.extract(url, "$base/", id, spec.name, label, audio)
                            hosters.supports(url) -> hosters.extract(url, "$base/").map { stream ->
                                VideoServer(
                                    id = "$id-${stream.url.hashCode()}",
                                    providerId = id,
                                    providerName = spec.name,
                                    name = "$label · ${stream.host} · ${audio.label}",
                                    url = stream.url,
                                    quality = stream.quality,
                                    audio = audio,
                                    headers = stream.headers,
                                    audioLanguage = if (audio == StreamAudio.DUB) "English" else "Japanese",
                                    mimeType = if (stream.isHls) HLS_MIME_TYPE else null
                                )
                            }
                            else -> emptyList()
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        emptyList()
                    }
                }
            }.awaitAll().flatten()
        }
    }

    private fun showPage(ref: AnimeEpisodeRef): String? {
        showPages[ref.anilistId]?.let { return it }
        for (title in ref.titles) {
            val html = client.fetch("$base/filter?keyword=${title.urlEncoded()}")
            val results = html.split("<div class=\"item ").drop(1).mapNotNull { item ->
                Regex("""<a class="name d-title" href="([^"]+)"""").find(item)?.groupValues?.get(1)
            }
            for (href in results.take(5)) {
                val first = episodes(href).firstOrNull() ?: continue
                if (ref.malId == null || first["mal"] == ref.malId.toString()) {
                    showPages[ref.anilistId] = href
                    return href
                }
            }
        }
        return null
    }

    private fun episodes(href: String): List<Map<String, String>> {
        episodeLists[href]?.let { return it }
        val url = if (href.startsWith("http")) href else "$base/${href.trimStart('/')}"
        val page = client.fetch(url)
        val showId = Regex("""id="watch-main"[^>]*?data-id="(\d+)"""").find(page)?.groupValues?.get(1)
            ?: return emptyList()
        val html = ajaxResult(client.fetch("$base/ajax/episode/list/$showId", ajax))
        return Regex("""<a [^>]*data-num="[^>]*>""").findAll(html)
            .map { dataAttributes(it.value) }
            .toList()
            .also { episodeLists[href] = it }
    }

    private fun ajaxResult(body: String): String =
        json.parseToJsonElement(body).jsonObject["result"]?.jsonPrimitive?.contentOrNull.orEmpty()
}

class ReAnimeProvider(
    spec: AnimeSiteSpec,
    mapper: AnimeEpisodeMapper,
    private val megaplay: MegaplayExtractor
) : AnimeSiteProvider(spec, mapper) {
    override suspend fun streams(ref: AnimeEpisodeRef): List<VideoServer> = coroutineScope {
        listOf(StreamAudio.SUB to "sub", StreamAudio.DUB to "dub").flatMap { (audio, type) ->
            listOf("HD-1" to "tcdn", "HD-2" to "bcdn").map { (label, server) ->
                async {
                    runCatching {
                        megaplay.extract(
                            embed = "$MEGAPLAY/stream/ani/${ref.anilistId}/${ref.episode}/$type?s=$server",
                            referer = "$base/",
                            providerId = id,
                            providerName = spec.name,
                            label = label,
                            audio = audio
                        )
                    }.getOrDefault(emptyList())
                }
            }
        }.awaitAll().flatten()
    }

    private companion object {
        const val MEGAPLAY = "https://megaplay.buzz"
    }
}
