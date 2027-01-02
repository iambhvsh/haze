package `in`.iambhvsh.haze.data.streaming.anime

import `in`.iambhvsh.haze.data.remote.HazeCloud
import `in`.iambhvsh.haze.data.streaming.BROWSER_USER_AGENT
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException

internal const val ANIZIP_BASE_URL = HazeCloud.ANIZIP_URL
internal const val ANILIST_GRAPHQL_URL = "https://graphql.anilist.co"
internal val ANIME_SERIES_FORMATS = setOf("TV", "TV_SHORT", "ONA")
private const val ANILIST_MEDIA_QUERY =
    $$"query($id:Int){Media(id:$id,type:ANIME){id idMal episodes format " +
        "title{romaji english} relations{edges{relationType node{id type format}}}}}"

internal fun fetchAnizipText(client: OkHttpClient, url: String): String? =
    client.newCall(
        Request.Builder().url(url).header("User-Agent", BROWSER_USER_AGENT).build()
    ).execute().use { response ->
        when {
            response.isSuccessful -> response.body.string()
            response.code == 404 -> null
            else -> throw IOException("${response.request.url.host} returned HTTP ${response.code}")
        }
    }

internal fun fetchAnilistMedia(client: OkHttpClient, json: Json, id: Int): JsonObject? {
    val payload = buildJsonObject {
        put("query", ANILIST_MEDIA_QUERY)
        putJsonObject("variables") { put("id", id) }
    }.toString()
    val request = Request.Builder()
        .url(ANILIST_GRAPHQL_URL)
        .header("Accept", "application/json")
        .header("User-Agent", BROWSER_USER_AGENT)
        .post(payload.toRequestBody("application/json".toMediaType()))
        .build()
    val body = client.newCall(request).execute().use { response ->
        if (response.code == 404) return null
        if (!response.isSuccessful) throw IOException("AniList returned HTTP ${response.code}")
        response.body.string()
    }
    return json.parseToJsonElement(body).jsonObject["data"]?.jsonObject?.get("Media") as? JsonObject
}

/** ani.zip `episodes`: numeric keys are AniList episodes; `S1`-style keys are specials. */
internal fun parseAnizipEpisodes(json: Json, body: String): List<AnimeEpisodeMapper.EpisodeMapping> {
    val episodes = json.parseToJsonElement(body).jsonObject["episodes"] as? JsonObject ?: return emptyList()
    return episodes.mapNotNull { (key, value) ->
        val number = key.toIntOrNull() ?: return@mapNotNull null
        val episode = value as? JsonObject ?: return@mapNotNull null
        AnimeEpisodeMapper.EpisodeMapping(
            anilistEpisode = number,
            season = episode["seasonNumber"]?.jsonPrimitive?.intOrNull,
            number = episode["episodeNumber"]?.jsonPrimitive?.intOrNull,
            absoluteEpisode = episode["absoluteEpisodeNumber"]?.jsonPrimitive?.intOrNull,
            airDate = (episode["airDate"] ?: episode["airdate"])?.jsonPrimitive?.contentOrNull?.take(10)
        )
    }
}

internal fun parseAnilistEntry(
    anilistId: Int,
    media: JsonObject,
    episodes: List<AnimeEpisodeMapper.EpisodeMapping>
): AnimeEpisodeMapper.Entry {
    val titles = media["title"]?.jsonObject
    return AnimeEpisodeMapper.Entry(
        anilistId = anilistId,
        malId = media["idMal"]?.jsonPrimitive?.intOrNull,
        titles = listOfNotNull(
            titles?.get("romaji")?.jsonPrimitive?.contentOrNull,
            titles?.get("english")?.jsonPrimitive?.contentOrNull
        ).distinct(),
        episodeCount = media["episodes"]?.jsonPrimitive?.intOrNull,
        sequelId = media["relations"]?.jsonObject?.get("edges")?.jsonArray
            ?.map { it.jsonObject }
            ?.firstOrNull { edge ->
                val node = edge["node"]?.jsonObject
                edge["relationType"]?.jsonPrimitive?.contentOrNull == "SEQUEL" &&
                    node?.get("type")?.jsonPrimitive?.contentOrNull == "ANIME" &&
                    node["format"]?.jsonPrimitive?.contentOrNull in ANIME_SERIES_FORMATS
            }
            ?.get("node")?.jsonObject?.get("id")?.jsonPrimitive?.intOrNull,
        episodes = episodes
    )
}
