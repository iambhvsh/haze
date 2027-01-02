package `in`.iambhvsh.haze.data.streaming.anime

import `in`.iambhvsh.haze.data.streaming.BROWSER_USER_AGENT
import `in`.iambhvsh.haze.data.streaming.providers.WebEmbedResolver
import `in`.iambhvsh.haze.domain.model.HLS_MIME_TYPE
import `in`.iambhvsh.haze.domain.model.StreamAudio
import `in`.iambhvsh.haze.domain.model.StreamQuality
import `in`.iambhvsh.haze.domain.model.StreamSubtitle
import `in`.iambhvsh.haze.domain.model.VideoServer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import java.net.URLEncoder

private val ANIPM_FALLBACK_BASES = listOf(
    "https://anipm.pk",
    "https://ani.vg",
    "https://ani.pm"
)

private const val ANIPM_SNIFF_TIMEOUT_MS = 12_000L

internal class AnipmSettlarResolver(
    private val client: OkHttpClient,
    private val json: Json,
    private val webEmbed: WebEmbedResolver,
    private val providerId: String,
    private val providerName: String,
    private val displayPrefix: String
) {
    suspend fun resolveChannels(
        preferredBase: String,
        configuredBase: String,
        onWorkingBase: (String) -> Unit,
        ref: AnimeEpisodeRef
    ): List<VideoServer> = coroutineScope {
        listOf(StreamAudio.SUB to "sub", StreamAudio.DUB to "dub").map { (audio, channel) ->
            async {
                try {
                    resolveChannel(preferredBase, configuredBase, onWorkingBase, ref, audio, channel)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                }
            }
        }.awaitAll().filterNotNull()
    }

    private suspend fun resolveChannel(
        preferredBase: String,
        configuredBase: String,
        onWorkingBase: (String) -> Unit,
        ref: AnimeEpisodeRef,
        audio: StreamAudio,
        channel: String
    ): VideoServer? {
        val (workingBase, bootstrap) = bootstrap(preferredBase, configuredBase, onWorkingBase, ref, channel) ?: return null
        bootstrap.direct?.let { found ->
            return VideoServer(
                id = "$providerId-${ref.anilistId}-${ref.episode}-$channel",
                providerId = providerId,
                providerName = providerName,
                name = "$displayPrefix · ${audio.label}",
                url = found.url,
                quality = found.quality,
                audio = audio,
                headers = found.headers,
                subtitles = found.subtitles,
                audioLanguage = if (audio == StreamAudio.DUB) "English" else "Japanese",
                mimeType = HLS_MIME_TYPE
            )
        }
        val embedUrl = session(workingBase, bootstrap.selection, ref, channel) ?: return null
        resolveDirectEmbedSession(embedUrl, ref, audio, channel)?.let { return it }
        return sniffAnipmEmbedServer(webEmbed, providerId, providerName, displayPrefix, "$workingBase/", ref, audio, channel, embedUrl)
    }

    private fun resolveDirectEmbedSession(embedUrl: String, ref: AnimeEpisodeRef, audio: StreamAudio, channel: String): VideoServer? {
        val (embedOrigin, token) = extractSettlarToken(embedUrl) ?: return null
        val sessionUrl = "$embedOrigin/api/embed/session?t=${URLEncoder.encode(token, "UTF-8")}"
        val raw = runCatching {
            client.fetch(
                sessionUrl,
                mapOf("Accept" to "application/json", "Referer" to embedUrl, "Origin" to embedOrigin, "User-Agent" to BROWSER_USER_AGENT)
            )
        }.getOrNull() ?: return null
        val payload = parseSettlarEmbedSession(raw, json) ?: return null
        val playbackHeaders = mapOf("Referer" to "$embedOrigin/", "Origin" to embedOrigin, "User-Agent" to BROWSER_USER_AGENT)
        val isHls = payload.kind.equals("hls", ignoreCase = true) || payload.source.substringBefore('?').endsWith(".m3u8", ignoreCase = true)
        val quality = if (isHls) {
            val playlist = runCatching { client.fetch(payload.source, playbackHeaders) }.getOrNull() ?: return null
            if (!playlist.trimStart('\uFEFF', ' ', '\t', '\r', '\n').startsWith("#EXTM3U")) return null
            bestPlaylistQuality(playlist)
        } else StreamQuality.HD
        val subtitles = payload.subtitles.map { sub -> StreamSubtitle(url = sub.url, label = sub.label, language = sub.language, headers = playbackHeaders) }
        return VideoServer(
            id = "$providerId-${ref.anilistId}-${ref.episode}-$channel",
            providerId = providerId,
            providerName = providerName,
            name = "$displayPrefix · ${audio.label}",
            url = payload.source,
            quality = quality,
            audio = audio,
            headers = playbackHeaders,
            subtitles = subtitles,
            audioLanguage = if (audio == StreamAudio.DUB) "English" else "Japanese",
            mimeType = if (isHls) HLS_MIME_TYPE else null
        )
    }

    private fun bootstrap(preferredBase: String, configuredBase: String, onWorkingBase: (String) -> Unit, ref: AnimeEpisodeRef, channel: String): Pair<String, Bootstrap>? {
        for (candidateBase in anipmCandidateBases(preferredBase, configuredBase)) {
            val url = "$candidateBase/api/anime/playback-bootstrap/anilist/${ref.anilistId}?ep=${ref.episode}&lang=$channel&core=0&backup=1"
            val raw = runCatching { client.fetch(url, anipmJsonHeaders(candidateBase)) }.getOrNull() ?: continue
            val root = runCatching { json.parseToJsonElement(raw) as? JsonObject }.getOrNull() ?: continue
            onWorkingBase(candidateBase)
            val availability = (root["availability"] as? JsonObject)?.get(channel)?.jsonPrimitive?.booleanOrNull
            if (availability == false) return null
            val selection = root["settlarSelection"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: return null
            return candidateBase to Bootstrap(selection = selection, direct = backup(candidateBase, root["backupEmbed"] as? JsonObject))
        }
        return null
    }

    private fun backup(originBase: String, node: JsonObject?): Found? {
        if (node?.get("available")?.jsonPrimitive?.booleanOrNull != true) return null
        val master = node["master"]?.jsonPrimitive?.contentOrNull?.takeIf { it.startsWith("https://") } ?: return null
        val headers = mapOf("Referer" to "$originBase/", "Origin" to originBase)
        val playlist = runCatching { client.fetch(master, headers) }.getOrNull() ?: return null
        if (!playlist.trimStart('\uFEFF', ' ', '\t', '\r', '\n').startsWith("#EXTM3U")) return null
        return Found(master, bestPlaylistQuality(playlist), headers)
    }

    private fun session(originBase: String, selection: String, ref: AnimeEpisodeRef, channel: String): String? = runCatching {
        val query = "selection=${URLEncoder.encode(selection, "UTF-8")}&provider=anipm&ep=${ref.episode}&channel=$channel&telemetry=0"
        val root = json.parseToJsonElement(client.fetch("$originBase/api/anime/settlar/session?$query", anipmJsonHeaders(originBase))).jsonObject
        root["embedUrl"]?.jsonPrimitive?.contentOrNull?.takeIf { it.startsWith("https://") }
    }.getOrNull()

    private data class Bootstrap(val selection: String, val direct: Found?)
    private data class Found(val url: String, val quality: StreamQuality, val headers: Map<String, String>, val subtitles: List<StreamSubtitle> = emptyList())
}

internal data class SettlarSubtitlePayload(val url: String, val label: String, val language: String?)
internal data class SettlarSessionPayload(val source: String, val kind: String, val subtitles: List<SettlarSubtitlePayload>)

private fun anipmJsonHeaders(originBase: String) = mapOf("Accept" to "application/json", "Referer" to "$originBase/", "User-Agent" to BROWSER_USER_AGENT)

internal fun extractSettlarToken(embedUrl: String): Pair<String, String>? {
    val parsed = embedUrl.toHttpUrlOrNull() ?: return null
    if (parsed.scheme != "https") return null
    val token = parsed.queryParameter("t")?.takeIf { it.isNotBlank() } ?: return null
    val portSuffix = if (parsed.port != 443) ":${parsed.port}" else ""
    return "https://${parsed.host}$portSuffix" to token
}

internal fun parseSettlarEmbedSession(raw: String, json: Json = Json): SettlarSessionPayload? = runCatching {
    val root = json.parseToJsonElement(raw) as? JsonObject ?: return@runCatching null
    val source = root["source"]?.jsonPrimitive?.contentOrNull?.takeIf { it.startsWith("https://") } ?: return@runCatching null
    val kind = root["kind"]?.jsonPrimitive?.contentOrNull.orEmpty()
    val subtitles = (root["subtitles"] as? JsonArray).orEmpty().mapIndexedNotNull { index, item ->
        val obj = item as? JsonObject ?: return@mapIndexedNotNull null
        val subUrl = obj["url"]?.jsonPrimitive?.contentOrNull?.takeIf { it.startsWith("https://") }
            ?: obj["vttUrl"]?.jsonPrimitive?.contentOrNull?.takeIf { it.startsWith("https://") }
            ?: obj["assUrl"]?.jsonPrimitive?.contentOrNull?.takeIf { it.startsWith("https://") }
            ?: return@mapIndexedNotNull null
        val lang = obj["srclang"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
        val label = obj["label"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: lang?.uppercase() ?: "Subtitle ${index + 1}"
        SettlarSubtitlePayload(url = subUrl, label = label, language = lang)
    }
    SettlarSessionPayload(source = source, kind = kind, subtitles = subtitles)
}.getOrNull()

internal fun anipmCandidateBases(preferred: String, configured: String): List<String> =
    buildList { add(preferred); add(configured); addAll(ANIPM_FALLBACK_BASES) }.map { it.trimEnd('/') }.filter { it.startsWith("https://") }.distinct()

private suspend fun sniffAnipmEmbedServer(
    webEmbed: WebEmbedResolver,
    providerId: String,
    providerName: String,
    displayPrefix: String,
    referer: String,
    ref: AnimeEpisodeRef,
    audio: StreamAudio,
    channel: String,
    embedUrl: String
): VideoServer? {
    val sniffed = webEmbed.sniffDirect(
        id = "$providerId-$channel",
        name = providerName,
        providerName = providerName,
        embedUrl = embedUrl,
        referer = referer,
        timeoutMs = ANIPM_SNIFF_TIMEOUT_MS
    )
    val stream = sniffed.firstOrNull { it.isHls } ?: sniffed.firstOrNull() ?: return null
    val isHls = stream.isHls || stream.url.substringBefore('?').endsWith(".m3u8", ignoreCase = true) || stream.url.contains("/v1/object/", ignoreCase = true)
    return VideoServer(
        id = "$providerId-${ref.anilistId}-${ref.episode}-$channel",
        providerId = providerId,
        providerName = providerName,
        name = "$displayPrefix · ${audio.label}",
        url = stream.url,
        quality = stream.quality,
        audio = audio,
        headers = stream.headers,
        subtitles = stream.subtitles,
        audioLanguage = if (audio == StreamAudio.DUB) "English" else "Japanese",
        mimeType = if (isHls) HLS_MIME_TYPE else null
    )
}
