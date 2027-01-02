package `in`.iambhvsh.haze.data.streaming.providers

import `in`.iambhvsh.haze.data.streaming.BROWSER_USER_AGENT
import `in`.iambhvsh.haze.data.streaming.hosters.HosterExtractors
import `in`.iambhvsh.haze.domain.model.HLS_MIME_TYPE
import `in`.iambhvsh.haze.domain.model.VideoServer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.UnknownHostException

private const val MAX_NATIVE_CANDIDATES = 4

/** iframe/data-src/link targets and quoted URLs in an embed page. */
private val HOSTER_LINK = Regex("""["'](https?://[^"'\s<>]+)["']""")

internal data class NativeLookupResult(
    val servers: List<VideoServer> = emptyList(),
    val isDeadHost: Boolean = false
)

internal suspend fun resolveNativeEmbedStreams(
    spec: WebEmbedSpec,
    embedUrl: String,
    hosters: HosterExtractors,
    client: OkHttpClient
): NativeLookupResult {
    val candidates = if (hosters.supports(embedUrl)) {
        listOf(embedUrl)
    } else {
        val fetchResult = withContext(Dispatchers.IO) {
            try {
                client.newCall(
                    Request.Builder().url(embedUrl)
                        .header("User-Agent", BROWSER_USER_AGENT)
                        .header("Referer", originHeaders(embedUrl).getValue("Referer"))
                        .build()
                ).execute().use { response ->
                    when {
                        response.code == 404 || response.code == 410 -> NativeLookupResult(isDeadHost = true) to null
                        response.isSuccessful -> null to response.body.string()
                        else -> null to null
                    }
                }
            } catch (_: UnknownHostException) {
                NativeLookupResult(isDeadHost = true) to null
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Throwable) {
                null to null
            }
        }
        fetchResult.first?.let { return it }
        val html = fetchResult.second ?: return NativeLookupResult()
        HOSTER_LINK.findAll(html).map { it.groupValues[1] }
            .filter { hosters.supports(it) }
            .distinct()
            .take(MAX_NATIVE_CANDIDATES)
            .toList()
    }
    val servers = coroutineScope {
        candidates.map { url -> async { hosters.extract(url, embedUrl) } }.awaitAll().flatten()
    }.distinctBy { it.url }.map { stream ->
        VideoServer(
            id = "${spec.id}-${stream.url.hashCode()}",
            providerId = spec.id,
            providerName = spec.providerName,
            name = "${spec.name} · ${stream.host}",
            url = stream.url,
            quality = stream.quality,
            headers = stream.headers,
            mimeType = if (stream.isHls) HLS_MIME_TYPE else null
        )
    }
    return NativeLookupResult(servers = servers)
}
