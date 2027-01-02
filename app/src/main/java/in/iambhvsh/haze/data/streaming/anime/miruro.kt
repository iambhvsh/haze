package `in`.iambhvsh.haze.data.streaming.anime

import `in`.iambhvsh.haze.data.streaming.BROWSER_USER_AGENT
import `in`.iambhvsh.haze.domain.model.SkipSegment
import `in`.iambhvsh.haze.domain.model.SkipType
import `in`.iambhvsh.haze.domain.model.StreamAudio
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

internal data class MiruroEpisodeLink(
    val providerKey: String,
    val audio: StreamAudio,
    val channel: String,
    val watchPath: String
)

internal data class MiruroStreamEntry(
    val url: String,
    val type: String,
    val server: String,
    val referer: String?,
    val priority: Int
) {
    val isHls: Boolean
        get() = type.equals("hls", ignoreCase = true) ||
            url.substringBefore('?').endsWith(".m3u8", ignoreCase = true)

    val isEmbed: Boolean
        get() = type.equals("embed", ignoreCase = true)
}

internal data class MiruroSubtitleEntry(
    val url: String,
    val label: String,
    val language: String?
)

internal data class MiruroWatchPayload(
    val streams: List<MiruroStreamEntry>,
    val subtitles: List<MiruroSubtitleEntry>,
    val skipSegments: List<SkipSegment>,
    val vaultReferer: String?
)

private val MIRURO_PROVIDER_ORDER = listOf("sun", "hop", "bee")
private val DISGUISED_SUBTITLE_EXTENSIONS = setOf("jpeg", "jpg", "png", "gif", "webp")
private const val DEFAULT_VAULT_REFERER = "https://ultracloud.cc/"

internal fun parseMiruroEpisodeLinks(
    raw: String,
    episode: Int,
    json: Json
): List<MiruroEpisodeLink> {
    val root = runCatching { json.parseToJsonElement(raw) as? JsonObject }.getOrNull() ?: return emptyList()
    val providers = root["providers"] as? JsonObject ?: return emptyList()
    val orderedKeys = (MIRURO_PROVIDER_ORDER.filter { it in providers.keys } +
        providers.keys.filterNot { it in MIRURO_PROVIDER_ORDER })

    return buildList {
        for (providerKey in orderedKeys) {
            val episodesObj = (providers[providerKey] as? JsonObject)?.get("episodes") as? JsonObject ?: continue
            for ((audio, channel) in listOf(StreamAudio.SUB to "sub", StreamAudio.DUB to "dub")) {
                val list = episodesObj[channel] as? JsonArray ?: continue
                val match = list.filterIsInstance<JsonObject>().firstOrNull { entry ->
                    entry.intValue("number") == episode ||
                        entry.doubleValue("number") == episode.toDouble()
                } ?: continue
                val watchPath = match.textValue("id")?.takeIf { it.isNotBlank() } ?: continue
                add(MiruroEpisodeLink(providerKey, audio, channel, watchPath))
            }
        }
    }
}

internal fun parseMiruroWatchPayload(raw: String, json: Json): MiruroWatchPayload? {
    val root = runCatching { json.parseToJsonElement(raw) as? JsonObject }.getOrNull() ?: return null
    val streams = (root["streams"] as? JsonArray).orEmpty().mapNotNull { element ->
        val obj = element as? JsonObject ?: return@mapNotNull null
        if (obj.boolValue("isActive") == false) return@mapNotNull null
        val url = obj.textValue("url")?.trim()?.takeIf { it.startsWith("https://") } ?: return@mapNotNull null
        val type = obj.textValue("type")?.trim().orEmpty()
        val server = obj.textValue("server")?.trim().orEmpty().ifEmpty { "Server" }
        val referer = obj.textValue("referer")?.trim()?.takeIf { it.startsWith("https://") }
        val priority = obj.intValue("priority") ?: 99
        MiruroStreamEntry(url, type, server, referer, priority)
    }.sortedBy { it.priority }

    if (streams.isEmpty()) return null

    val vaultReferer = streams.firstNotNullOfOrNull { entry ->
        entry.referer?.takeIf { it.contains("ultracloud", ignoreCase = true) }
    }

    val subtitles = (root["subtitles"] as? JsonArray).orEmpty().mapNotNull { element ->
        val obj = element as? JsonObject ?: return@mapNotNull null
        val url = obj.textValue("file")?.trim()?.takeIf { it.startsWith("https://") } ?: return@mapNotNull null
        val label = obj.textValue("label")?.trim().orEmpty().ifEmpty { "Subtitles" }
        val rawLang = obj.textValue("language")?.trim()?.takeIf { it.isNotEmpty() }
        val normalizedLang = when {
            rawLang.equals("ch", ignoreCase = true) -> "zh"
            rawLang.equals("in", ignoreCase = true) -> "id"
            !rawLang.isNullOrBlank() -> rawLang.lowercase()
            else -> languageCode(label)
        }
        MiruroSubtitleEntry(url, label, normalizedLang)
    }

    val skipSegments = listOfNotNull(
        parseMiruroSkipSegment(root["intro"] as? JsonObject, SkipType.INTRO),
        parseMiruroSkipSegment(root["outro"] as? JsonObject, SkipType.CREDITS)
    )

    return MiruroWatchPayload(streams, subtitles, skipSegments, vaultReferer)
}

internal fun miruroSubtitleHeaders(
    subtitleUrl: String,
    streamReferer: String?,
    vaultReferer: String?
): Map<String, String> {
    val ext = subtitleUrl.substringBefore('?').substringBefore('#').substringAfterLast('.', "").lowercase()
    val effectiveReferer = when {
        ext in DISGUISED_SUBTITLE_EXTENSIONS -> vaultReferer ?: DEFAULT_VAULT_REFERER
        else -> streamReferer ?: vaultReferer
    }
    return buildMiruroOriginHeaders(effectiveReferer)
}

internal fun buildMiruroOriginHeaders(referer: String?): Map<String, String> = buildMap {
    put("User-Agent", BROWSER_USER_AGENT)
    val clean = referer?.takeIf { it.startsWith("https://") } ?: return@buildMap
    put("Referer", if (clean.endsWith("/")) clean else "$clean/")
    clean.toHttpUrlOrNull()?.let { url ->
        put("Origin", "${url.scheme}://${url.host}")
    }
}

internal fun miruroDisplayName(
    providerKey: String,
    server: String,
    index: Int,
    audio: StreamAudio
): String {
    val label = when (providerKey.lowercase()) {
        "sun" -> if (index == 0) "Icarus" else "Icarus Backup"
        "hop" -> if (index == 0) "KickAssAnime" else "KickAssAnime Backup"
        "bee" -> server.ifBlank { "Megaplay" }
        else -> server.ifBlank { providerKey.replaceFirstChar { it.uppercaseChar() } }
    }
    return "$label · ${audio.label}"
}

private fun parseMiruroSkipSegment(obj: JsonObject?, type: SkipType): SkipSegment? {
    obj ?: return null
    val start = obj.doubleValue("start") ?: return null
    val end = obj.doubleValue("end") ?: return null
    return SkipSegment(type, (start * 1000).toLong(), (end * 1000).toLong())
        .takeIf { it.endMs > it.startMs }
}

private fun JsonObject.textValue(key: String): String? =
    (get(key) as? JsonPrimitive)?.contentOrNull

private fun JsonObject.intValue(key: String): Int? =
    (get(key) as? JsonPrimitive)?.intOrNull

private fun JsonObject.doubleValue(key: String): Double? =
    (get(key) as? JsonPrimitive)?.doubleOrNull

private fun JsonObject.boolValue(key: String): Boolean? =
    (get(key) as? JsonPrimitive)?.booleanOrNull
