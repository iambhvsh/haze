package `in`.iambhvsh.haze.data.streaming.providers

import android.net.Uri
import `in`.iambhvsh.haze.data.streaming.BROWSER_USER_AGENT
import `in`.iambhvsh.haze.data.subtitles.isStoryboardSubtitleTrack
import `in`.iambhvsh.haze.domain.model.StreamAudio
import `in`.iambhvsh.haze.domain.model.StreamQuality
import `in`.iambhvsh.haze.domain.model.StreamSubtitle
import `in`.iambhvsh.haze.domain.model.VideoServer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

internal val PASSTHROUGH_HEADERS = listOf("Referer", "Origin", "User-Agent")
private val BLOCKED_HOST_MARKERS = listOf("googleads", "doubleclick", "telemetry", "/ads/", "vast")
private val MANIFEST_PATH = Regex("""/manifest(?![.\w-])""")

internal data class SniffedStream(
    val url: String,
    val quality: String?,
    val headers: Map<String, String>
)

internal data class MetadataCandidate(
    val url: String,
    val quality: String?,
    val label: String?
)

internal fun parseEmbedMetadata(json: Json, payload: String): List<MetadataCandidate> {
    val root = runCatching { json.parseToJsonElement(payload) }.getOrNull() ?: return emptyList()
    val candidates = mutableListOf<MetadataCandidate>()

    fun walk(element: JsonElement, inheritedQuality: String? = null) {
        when (element) {
            is JsonObject -> {
                val quality = element.string("quality") ?: element.string("label") ?: inheritedQuality
                listOf("url", "file", "src").forEach { key ->
                    element.string(key)?.let { url ->
                        if (url.isPlayableStream() || url.isSubtitle()) {
                            candidates += MetadataCandidate(url, quality, element.string("label"))
                        }
                    }
                }
                element.values.forEach { walk(it, quality) }
            }
            is JsonArray -> element.forEach { walk(it, inheritedQuality) }
            else -> Unit
        }
    }

    walk(root)
    return candidates.distinctBy { it.url }
}

private fun JsonObject.string(key: String): String? =
    (get(key) as? JsonPrimitive)?.contentOrNull

internal fun Collection<SniffedStream>.toVideoServers(
    spec: WebEmbedSpec,
    subtitles: List<StreamSubtitle>
): List<VideoServer> = map { stream ->
    VideoServer(
        id = "${spec.id}-${stream.url.hashCode()}",
        providerId = spec.id,
        providerName = spec.providerName,
        name = spec.name,
        url = stream.url,
        quality = StreamQuality.parse(stream.quality),
        audio = StreamAudio.parse(stream.quality),
        headers = stream.headers,
        subtitles = subtitles,
        isDownloadable = !stream.url.substringBefore('?').endsWith(".mpd", ignoreCase = true)
    )
}

internal fun originHeaders(embedUrl: String): Map<String, String> {
    val uri = Uri.parse(embedUrl)
    val origin = "${uri.scheme}://${uri.host}"
    return mapOf(
        "User-Agent" to BROWSER_USER_AGENT,
        "Referer" to "$origin/",
        "Origin" to origin
    )
}

internal fun String.sharesRootWith(other: String): Boolean {
    fun root(host: String) = host.split('.').takeLast(2).joinToString(".")
    return root(this).equals(root(other), ignoreCase = true)
}

internal fun String.isPlayableStream(): Boolean {
    val normalized = lowercase().substringBefore('#')
    if (BLOCKED_HOST_MARKERS.any(normalized::contains)) return false
    val path = normalized.substringBefore('?')
    return path.endsWith(".m3u8") ||
        path.endsWith(".mp4") ||
        path.endsWith(".mpd") ||
        // Extensionless manifests only: "manifest.json" and players' own "manifest.vfm" are not streams.
        MANIFEST_PATH.containsMatchIn(path)
}

internal fun String.isSubtitle(): Boolean {
    val normalized = lowercase().substringBefore('?')
    if (isStoryboardSubtitleTrack(normalized)) return false
    return normalized.endsWith(".vtt") || normalized.endsWith(".srt") || "subtitle" in normalized
}

internal fun inferQuality(url: String): String? =
    Regex("(?:^|\\D)(2160|1440|1080|720|480|360)(?:p|\\D|$)", RegexOption.IGNORE_CASE)
        .find(url)
        ?.groupValues
        ?.getOrNull(1)
        ?.plus("p")
