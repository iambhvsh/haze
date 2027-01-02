package `in`.iambhvsh.haze.data.streaming.hosters

import android.util.Base64
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

internal val OKRU_QUALITIES = listOf("mobile", "lowest", "low", "sd", "hd", "full")
private val VOE_JUNK = listOf("@$", "^^", "~@", "%?", "*~", "!!", "#&")

internal fun voeDecode(encoded: String, json: Json): String? = runCatching {
    val rot13 = encoded.map { char ->
        when (char) {
            in 'a'..'z' -> 'a' + (char - 'a' + 13) % 26
            in 'A'..'Z' -> 'A' + (char - 'A' + 13) % 26
            else -> char
        }
    }.joinToString("")
    val cleaned = VOE_JUNK.fold(rot13) { text, junk -> text.replace(junk, "") }
    val step1 = String(Base64.decode(cleaned, Base64.DEFAULT))
    val shifted = step1.map { (it.code - 3).toChar() }.joinToString("").reversed()
    val config = json.parseToJsonElement(String(Base64.decode(shifted, Base64.DEFAULT))).jsonObject
    (config["source"] ?: config["direct_access_url"])?.jsonPrimitive?.contentOrNull
}.getOrNull()

internal fun packedScript(html: String): String? =
    Regex("""eval\(function\(p,a,c,k,e,[dr]\).*?\.split\('\|'\)[^<]*""", RegexOption.DOT_MATCHES_ALL)
        .find(html)?.value

internal fun absoluteHosterUrl(file: String, pageUrl: String): String =
    if (file.startsWith("http")) file else pageUrl.toHttpUrlOrNull()?.resolve(file)?.toString() ?: file

internal fun JsonElement?.textOrNull(): String? = (this as? JsonPrimitive)?.contentOrNull

internal fun unescapeHtml(value: String) = value
    .replace("&quot;", "\"").replace("&#34;", "\"").replace("&apos;", "'").replace("&#39;", "'")
    .replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&")

internal fun okruQuality(name: String?) = when (name) {
    "full" -> "1080p"
    "hd" -> "720p"
    "sd" -> "480p"
    "low" -> "360p"
    else -> "240p"
}
