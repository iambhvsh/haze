package `in`.iambhvsh.haze.data.streaming.anime

import `in`.iambhvsh.haze.data.streaming.BROWSER_USER_AGENT
import `in`.iambhvsh.haze.domain.model.HLS_MIME_TYPE
import `in`.iambhvsh.haze.domain.model.StreamAudio
import `in`.iambhvsh.haze.domain.model.StreamSubtitle
import `in`.iambhvsh.haze.domain.model.VideoServer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/**
 * Miruro-compatible JSON API (e.g. `https://api.hiyori.tv`). Looks up episodes by AniList id and
 * fetches sources per provider (`sun` needs `https://ultracloud.cc/` referer for ASS subtitles,
 * `hop` returns direct HLS + WebVTT, `bee` uses [MegaplayExtractor]).
 */
class MiruroProvider(
    spec: AnimeSiteSpec,
    mapper: AnimeEpisodeMapper,
    private val client: OkHttpClient,
    private val json: Json,
    private val megaplay: MegaplayExtractor
) : AnimeSiteProvider(spec, mapper) {

    private val apiClient by lazy {
        client.newBuilder().callTimeout(API_TIMEOUT_MS, TimeUnit.MILLISECONDS).build()
    }

    private val probeClient by lazy {
        client.newBuilder().callTimeout(PROBE_TIMEOUT_MS, TimeUnit.MILLISECONDS).build()
    }

    override suspend fun streams(ref: AnimeEpisodeRef): List<VideoServer> {
        val episodesRaw = runCatching {
            apiClient.fetch(
                url = "$base/episodes/${ref.anilistId}",
                headers = mapOf("Accept" to "application/json", "User-Agent" to BROWSER_USER_AGENT)
            )
        }.getOrNull() ?: return emptyList()

        val links = parseMiruroEpisodeLinks(episodesRaw, ref.episode, json)
        if (links.isEmpty()) return emptyList()

        return coroutineScope {
            links.map { link ->
                async {
                    try {
                        resolveLink(ref, link)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        emptyList()
                    }
                }
            }.awaitAll().flatten()
        }
    }

    private fun resolveLink(ref: AnimeEpisodeRef, link: MiruroEpisodeLink): List<VideoServer> {
        val watchUrl = "$base/${link.watchPath.trimStart('/')}"
        val watchRaw = runCatching {
            apiClient.fetch(
                url = watchUrl,
                headers = mapOf("Accept" to "application/json", "User-Agent" to BROWSER_USER_AGENT)
            )
        }.getOrNull() ?: return emptyList()

        val payload = parseMiruroWatchPayload(watchRaw, json) ?: return emptyList()
        val results = mutableListOf<VideoServer>()
        val seenUrls = HashSet<String>()
        var hlsAdded = 0

        for (stream in payload.streams) {
            if (!seenUrls.add(stream.url)) continue
            if (stream.isHls) {
                if (hlsAdded >= MAX_HLS_PER_CHANNEL) continue
                val headers = buildMiruroOriginHeaders(stream.referer)
                val playlist = runCatching { probeClient.fetch(stream.url, headers) }.getOrNull() ?: continue
                if (!playlist.trimStart('\uFEFF', ' ', '\t', '\r', '\n').startsWith("#EXTM3U")) continue
                val subtitles = payload.subtitles.map { sub ->
                    StreamSubtitle(
                        url = sub.url,
                        label = sub.label,
                        language = sub.language,
                        headers = miruroSubtitleHeaders(sub.url, stream.referer, payload.vaultReferer)
                    )
                }
                val label = miruroDisplayName(link.providerKey, stream.server, hlsAdded, link.audio)
                results += VideoServer(
                    id = "$id-${link.providerKey}-${link.channel}-${ref.anilistId}-${ref.episode}-$hlsAdded",
                    providerId = id,
                    providerName = spec.name,
                    name = label,
                    url = stream.url,
                    quality = bestPlaylistQuality(playlist),
                    audio = link.audio,
                    headers = headers,
                    subtitles = subtitles,
                    audioLanguage = if (link.audio == StreamAudio.DUB) "English" else "Japanese",
                    mimeType = HLS_MIME_TYPE,
                    skipSegments = payload.skipSegments
                )
                hlsAdded++
            } else if (stream.isEmbed && "megaplay" in stream.url.lowercase()) {
                val embedRef = stream.referer?.takeIf { it.startsWith("https://") } ?: "$base/"
                val label = miruroDisplayName(link.providerKey, stream.server, 0, link.audio)
                val extracted = runCatching {
                    megaplay.extract(stream.url, embedRef, id, spec.name, label, link.audio)
                }.getOrDefault(emptyList())
                if (extracted.isNotEmpty()) {
                    results += extracted.map { it.copy(skipSegments = payload.skipSegments) }
                    break
                }
            }
        }
        return results
    }

    private companion object {
        const val API_TIMEOUT_MS = 12_000L
        const val PROBE_TIMEOUT_MS = 6_000L
        const val MAX_HLS_PER_CHANNEL = 2
    }
}
