package `in`.iambhvsh.haze.data.cast

import java.net.URLDecoder
import java.net.URLEncoder
import java.util.Locale

/** Stateless query encoding for the HLS video height cap and audio rendition picked on the phone. */
data class HlsSelection(
    val height: Int = 0,
    val maxHeight: Int = 0,
    val audioLanguage: String? = null,
    val audioName: String? = null
) {
    val isEmpty: Boolean
        get() = height <= 0 && maxHeight <= 0 && audioLanguage.isNullOrBlank() && audioName.isNullOrBlank()

    fun toQuery(): String = listOfNotNull(
        height.takeIf { it > 0 }?.let { "h=$it" },
        maxHeight.takeIf { it > 0 }?.let { "max=$it" },
        audioLanguage?.takeIf { it.isNotBlank() }?.let { "al=${encode(it)}" },
        audioName?.takeIf { it.isNotBlank() }?.let { "an=${encode(it)}" }
    ).joinToString("&")

    companion object {
        fun fromQuery(query: String?): HlsSelection? {
            if (query.isNullOrBlank()) return null
            val values = query.split('&').mapNotNull { pair ->
                val equals = pair.indexOf('=')
                if (equals <= 0) null else pair.substring(0, equals) to decode(pair.substring(equals + 1))
            }.toMap()
            return HlsSelection(
                height = values["h"]?.toIntOrNull() ?: 0,
                maxHeight = values["max"]?.toIntOrNull() ?: 0,
                audioLanguage = values["al"],
                audioName = values["an"]
            ).takeUnless { it.isEmpty }
        }

        private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")

        private fun decode(value: String): String =
            runCatching { URLDecoder.decode(value, "UTF-8") }.getOrDefault(value)
    }
}

data class HlsAudioRendition(val groupId: String?, val name: String?, val language: String?)

/**
 * Narrows an HLS master playlist to the renditions in [HlsSelection] for receivers like the
 * Default Media Receiver that choose tracks themselves. Unmatched groups are left intact.
 */
object HlsRenditionSelector {

    private data class Variant(val infoLine: Int, val uriLine: Int, val height: Int)

    fun isMaster(text: String): Boolean = text.contains("#EXT-X-STREAM-INF")

    fun heights(text: String): List<Int> =
        variants(text.lines()).map { it.height }.filter { it > 0 }.distinct().sortedDescending()

    fun audioRenditions(text: String): List<HlsAudioRendition> =
        audioLines(text.lines()).map { it.second }.distinctBy { it.name to it.language?.let(::iso3) }

    fun pickAudio(renditions: List<HlsAudioRendition>, selection: HlsSelection): HlsAudioRendition? {
        val name = selection.audioName?.takeIf { it.isNotBlank() }
        val language = selection.audioLanguage?.takeIf { it.isNotBlank() }
        if (name == null && language == null) return null
        fun nameMatches(rendition: HlsAudioRendition) = name != null && rendition.name.equals(name, ignoreCase = true)
        fun languageMatches(rendition: HlsAudioRendition) = language != null && sameLanguage(rendition.language, language)
        return renditions.firstOrNull { nameMatches(it) && languageMatches(it) }
            ?: renditions.firstOrNull { nameMatches(it) }
            ?: renditions.firstOrNull { languageMatches(it) }
    }

    fun resolveHeight(heights: List<Int>, selection: HlsSelection): Int {
        if (selection.height <= 0 || heights.isEmpty()) return 0
        return heights.filter { it <= selection.height }.maxOrNull() ?: heights.min()
    }

    fun select(text: String, selection: HlsSelection): String {
        if (selection.isEmpty || !isMaster(text)) return text
        val lines = text.lines()
        val dropped = mutableSetOf<Int>()
        val edited = mutableMapOf<Int, String>()

        // Video: the variants of the chosen height, or every variant under the cap.
        val variants = variants(lines)
        val sized = variants.filter { it.height > 0 }
        if (sized.isNotEmpty()) {
            val keep: List<Variant> = when {
                selection.height > 0 -> {
                    val target = resolveHeight(sized.map { it.height }, selection)
                    sized.filter { it.height == target }
                }
                selection.maxHeight > 0 -> {
                    val lowest = sized.minOf { it.height }
                    sized.filter { it.height <= selection.maxHeight }.ifEmpty { sized.filter { it.height == lowest } } +
                        variants.filter { it.height <= 0 }
                }
                else -> variants
            }
            (variants - keep.toSet()).forEach { variant ->
                dropped += variant.infoLine
                dropped += variant.uriLine
            }
        }

        // Audio: in each group with a match, only the chosen rendition, as the default.
        audioLines(lines).groupBy { it.second.groupId }.forEach { (_, group) ->
            val chosen = pickAudio(group.map { it.second }, selection) ?: return@forEach
            val chosenLine = group.first { it.second == chosen }.first
            group.forEach { (index, _) -> if (index != chosenLine) dropped += index }
            edited[chosenLine] = markDefault(lines[chosenLine])
        }

        return lines.withIndex()
            .filter { it.index !in dropped }
            .joinToString("\n") { edited[it.index] ?: it.value }
    }

    private fun variants(lines: List<String>): List<Variant> {
        val result = mutableListOf<Variant>()
        var index = 0
        while (index < lines.size) {
            val line = lines[index].trim()
            if (line.startsWith("#EXT-X-STREAM-INF")) {
                val uri = (index + 1 until lines.size).firstOrNull { next ->
                    val candidate = lines[next].trim()
                    candidate.isNotEmpty() && !candidate.startsWith("#")
                }
                if (uri != null) {
                    val attributes = attributes(line)
                    val height = attributes["RESOLUTION"]?.substringAfter('x', "")?.toIntOrNull() ?: 0
                    result += Variant(index, uri, height)
                    index = uri
                }
            }
            index++
        }
        return result
    }

    private fun audioLines(lines: List<String>): List<Pair<Int, HlsAudioRendition>> =
        lines.withIndex().mapNotNull { (index, raw) ->
            val line = raw.trim()
            if (!line.startsWith("#EXT-X-MEDIA:")) return@mapNotNull null
            val attributes = attributes(line)
            if (attributes["TYPE"] != "AUDIO") return@mapNotNull null
            index to HlsAudioRendition(attributes["GROUP-ID"], attributes["NAME"], attributes["LANGUAGE"])
        }

    private fun attributes(line: String): Map<String, String> =
        ATTRIBUTE.findAll(line.substringAfter(':')).associate { match ->
            match.groupValues[1] to match.groupValues[2].removeSurrounding("\"")
        }

    private fun markDefault(line: String): String {
        var result = line
        for (name in listOf("DEFAULT", "AUTOSELECT")) {
            val existing = Regex("(?<=[:,])$name=(YES|NO)")
            result = if (existing.containsMatchIn(result)) {
                existing.replace(result, "$name=YES")
            } else {
                "$result,$name=YES"
            }
        }
        return result
    }

    private fun sameLanguage(a: String?, b: String?): Boolean {
        if (a.isNullOrBlank() || b.isNullOrBlank()) return false
        return iso3(a) == iso3(b)
    }

    private fun iso3(code: String): String =
        runCatching { Locale.forLanguageTag(code.replace('_', '-')).isO3Language }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
            ?: code.lowercase()

    private val ATTRIBUTE = Regex("([A-Z0-9-]+)=(\"[^\"]*\"|[^,]*)")
}
