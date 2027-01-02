package `in`.iambhvsh.haze.data.streaming.providers

import `in`.iambhvsh.haze.data.streaming.BROWSER_USER_AGENT
import `in`.iambhvsh.haze.domain.model.MediaIdentity
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.Locale

/** Stremio add-on HTTP client. Blocking; call on an I/O dispatcher. */
internal class StremioAddonClient(
    private val baseUrl: String,
    private val displayName: String,
    private val client: OkHttpClient,
    private val json: Json
) {
    private val base: HttpUrl? = baseUrl.toHttpUrlOrNull()

    @Volatile
    private var knownManifest: StremioManifest? = null

    /** Falls back to [StremioManifest.UNKNOWN] without caching if the manifest fetch fails. */
    fun manifest(): StremioManifest {
        knownManifest?.let { return it }
        val root = runCatching { get("manifest.json") }.getOrNull() ?: return StremioManifest.UNKNOWN
        return StremioManifest(root).also { knownManifest = it }
    }

    fun ask(resource: String, type: String, videoId: String): JsonObject? = get(resource, type, "$videoId.json")

    fun hosts(url: String): Boolean = base != null && url.toHttpUrlOrNull()?.host == base.host

    private fun get(vararg path: String): JsonObject? {
        val url = base?.newBuilder()?.apply { path.forEach(::addPathSegment) }?.build()
            ?: throw IOException("Bad add-on address")
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", BROWSER_USER_AGENT)
            .header("Accept", "application/json")
            .build()
        val body = client.newCall(request).execute().use { response ->
            when {
                response.isSuccessful -> response.body.string()
                // Many add-ons answer 404 for titles they don't have.
                response.code == 404 -> null
                else -> throw IOException("$displayName returned HTTP ${response.code}")
            }
        }
        return body?.let { json.parseToJsonElement(it) as? JsonObject }
    }
}

internal class StremioManifest(root: JsonObject) {
    private val resources: Map<String, JsonObject?> = (root["resources"] as? JsonArray).orEmpty()
        .mapNotNull { resource ->
            // Either its name, or an object that narrows types and id prefixes for itself.
            when (resource) {
                is JsonPrimitive -> resource.contentOrNull?.let { it to null }
                is JsonObject -> resource.text("name")?.let { it to resource }
                else -> null
            }
        }
        .toMap()
    private val types = root["types"]
    private val idPrefixes = root["idPrefixes"]

    fun serves(resource: String, type: String): Boolean {
        if (resources.isNotEmpty() && resource !in resources) return false
        val served = (resources[resource]?.get("types") ?: types).strings()
        return served.isEmpty() || type in served
    }

    /** An add-on that names no prefixes defaults to IMDb ids, matching Stremio. */
    fun videoIds(resource: String, identity: MediaIdentity): List<String> {
        val prefixes = (resources[resource]?.get("idPrefixes") ?: idPrefixes).strings()
        val suffix = if (identity.tmdbType == "movie") "" else ":${identity.season}:${identity.episode}"
        val imdb = identity.imdbId?.takeIf { it.startsWith("tt") }
        val takesImdb = prefixes.isEmpty() || prefixes.any { it.startsWith("tt") || it == "imdb" }
        val takesTmdb = prefixes.any { it.startsWith("tmdb") }
        return buildList {
            if (imdb != null && takesImdb) add(imdb + suffix)
            if (takesTmdb) add("tmdb:${identity.tmdbId}$suffix")
        }
    }

    companion object {
        val UNKNOWN = StremioManifest(JsonObject(emptyMap()))
    }
}

internal val MediaIdentity.stremioType: String get() = if (tmdbType == "movie") "movie" else "series"

/** Unescapes HTML entities returned by some add-ons. */
internal fun JsonObject.text(key: String): String? =
    (get(key) as? JsonPrimitive)?.contentOrNull?.let { raw ->
        if ('&' !in raw) raw
        else raw.replace("&apos;", "'").replace("&#39;", "'").replace("&quot;", "\"")
            .replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&")
    }

internal fun JsonObject.address(key: String): String? = (get(key) as? JsonPrimitive)?.contentOrNull?.trim()

private fun JsonElement?.strings(): List<String> =
    (this as? JsonArray).orEmpty().mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.trim() }.filter { it.isNotEmpty() }

/** Filters `behaviorHints.proxyHeaders.request` to safe, non-transfer headers. */
internal fun stremioRequestHeaders(asked: JsonObject?): Map<String, String> {
    val headers = sortedMapOf<String, String>(String.CASE_INSENSITIVE_ORDER)
    asked?.forEach { (name, element) ->
        val value = (element as? JsonPrimitive)?.takeIf { it.isString }?.content?.trim() ?: return@forEach
        val isPlain = HEADER_NAME.matches(name) && value.isNotEmpty() && value.length <= MAX_HEADER_LENGTH && value.all { it in ' '..'~' }
        if (isPlain && name.lowercase(Locale.ROOT) !in TRANSFER_HEADERS && headers.size < MAX_HEADERS) headers[name] = value
    }
    if ("User-Agent" !in headers) headers["User-Agent"] = BROWSER_USER_AGENT
    return LinkedHashMap(headers)
}

private val HEADER_NAME = Regex("[A-Za-z0-9_-]{1,64}")
private const val MAX_HEADERS = 16
private const val MAX_HEADER_LENGTH = 2048
private val TRANSFER_HEADERS = setOf(
    "host", "connection", "content-length", "content-type", "transfer-encoding", "range", "if-range",
    "accept-encoding", "upgrade", "te", "trailer", "expect", "keep-alive"
)
