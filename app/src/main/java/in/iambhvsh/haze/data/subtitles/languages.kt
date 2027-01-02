package `in`.iambhvsh.haze.data.subtitles

import `in`.iambhvsh.haze.data.remote.model.SubtitleDto
import `in`.iambhvsh.haze.domain.model.StreamSubtitle
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.Locale

internal val COMMON_SUBTITLE_LANGUAGES = listOf(
    "en", "es", "fr", "de", "it", "pt", "pb", "nl", "sv", "no", "da", "fi", "is", "pl", "cs", "sk",
    "sl", "hr", "sr", "bs", "bg", "mk", "ro", "hu", "el", "tr", "ru", "uk", "et", "lv", "lt", "sq",
    "ar", "he", "fa", "ur", "hi", "bn", "ta", "te", "ml", "kn", "mr", "si", "ne", "zh", "ja", "ko",
    "th", "vi", "id", "ms", "tl", "my", "km", "ka", "hy", "eu", "ca", "gl"
)

internal val HEARING_IMPAIRED_TAGS = setOf("sdh", "hi", "cc")

private val BIBLIOGRAPHIC_TO_ISO2 = mapOf(
    "ger" to "de", "fre" to "fr", "chi" to "zh", "cze" to "cs", "dut" to "nl", "gre" to "el",
    "per" to "fa", "rum" to "ro", "alb" to "sq", "arm" to "hy", "baq" to "eu", "bur" to "my",
    "geo" to "ka", "ice" to "is", "mac" to "mk", "may" to "ms", "slo" to "sk", "wel" to "cy"
)

internal fun subtitleTokens(name: String): List<String> =
    name.lowercase(Locale.ROOT).split(Regex("[^\\p{L}0-9]+")).filter { it.isNotEmpty() }

internal fun subtitleExtensionFor(text: String): String {
    val head = text.trimStart().take(200)
    return when {
        head.startsWith("WEBVTT") -> "vtt"
        "[Script Info]" in head || "[Events]" in text -> "ass"
        else -> "srt"
    }
}

internal fun InputStream.readNBytesCompat(limit: Int): ByteArray {
    val out = ByteArrayOutputStream()
    val buffer = ByteArray(8 * 1024)
    while (out.size() < limit) {
        val read = read(buffer, 0, minOf(buffer.size, limit - out.size()))
        if (read < 0) break
        out.write(buffer, 0, read)
    }
    return out.toByteArray()
}

internal fun buildStreamSubtitleCandidates(
    providerName: String?,
    subtitles: List<StreamSubtitle>,
    serverHeaders: Map<String, String>
): List<StreamSubtitleCandidate> = subtitles.map { subtitle ->
    val language = normalizeSubtitleLanguage(subtitle.language) ?: normalizeSubtitleLanguage(subtitle.label)
    StreamSubtitleCandidate(
        subtitle = SubtitleDto(
            // Stable across lookups, so a saved one is recognised the next time.
            id = "stream_" + Integer.toHexString(subtitle.url.hashCode()),
            url = subtitle.url,
            display = subtitle.label.ifBlank { language?.let { subtitleLanguageName(it) } ?: "Subtitles" },
            language = language,
            isHearingImpaired = Regex("\\b(sdh|cc|hi)\\b", RegexOption.IGNORE_CASE).containsMatchIn(subtitle.label),
            source = providerName,
            release = providerName?.let { "From $it" }
        ),
        headers = serverHeaders + subtitle.headers
    )
}

internal fun normalizeSubtitleLanguage(raw: String?): String? {
    val value = raw?.trim()?.lowercase(Locale.ROOT)?.takeIf { it.isNotEmpty() } ?: return null
    val iso2 = Locale.getISOLanguages().toSet()
    val code = value.substringBefore('-').substringBefore('_')
    if (code.length == 2 && code in iso2) return code
    if (code.length == 3) {
        BIBLIOGRAPHIC_TO_ISO2[code]?.let { return it }
        Locale.getISOLanguages().firstOrNull { Locale.forLanguageTag(it).isO3Language == code }?.let { return it }
    }
    val firstWord = value.split(Regex("[^\\p{L}]+")).firstOrNull { it.isNotEmpty() } ?: return null
    return Locale.getISOLanguages().firstOrNull {
        Locale.forLanguageTag(it).getDisplayLanguage(Locale.ENGLISH).equals(firstWord, ignoreCase = true)
    }
}

internal fun subtitleLanguageName(code: String): String {
    // OpenSubtitles' own codes, not ISO 639-1.
    when (code) {
        "pb" -> return "Portuguese (Brazil)"
        "zt" -> return "Chinese (Traditional)"
        "ze" -> return "Chinese and English"
    }
    // Display language follows the app language (AppLocale sets the JVM default).
    val name = Locale.forLanguageTag(code).getDisplayLanguage(Locale.getDefault())
    return if (name.isBlank() || name.equals(code, ignoreCase = true)) code.uppercase(Locale.ROOT) else name
}

/** "hi" usually means hearing-impaired rather than Hindi, so prefer any other match. */
internal fun guessSubtitleLanguage(fileName: String): String? {
    val iso2 = Locale.getISOLanguages().toSet()
    val byIso3 = Locale.getISOLanguages().associateBy { Locale.forLanguageTag(it).isO3Language }
    val byName = Locale.getISOLanguages().associateBy {
        Locale.forLanguageTag(it).getDisplayLanguage(Locale.ENGLISH).lowercase(Locale.ROOT)
    }
    val tokens = subtitleTokens(fileName)
    val matches = tokens.mapIndexedNotNull { index, token ->
        // Short codes only near the end, where they mark the language rather than a title word ("It").
        val isTail = index >= tokens.size - 3
        when {
            token.length == 2 && isTail && token in iso2 -> token
            token.length == 3 && isTail && token in BIBLIOGRAPHIC_TO_ISO2 -> BIBLIOGRAPHIC_TO_ISO2[token]
            token.length == 3 && isTail && token in byIso3 -> byIso3[token]
            token.length > 3 -> byName[token]
            else -> null
        }
    }
    return matches.lastOrNull { it != "hi" } ?: matches.lastOrNull()
}
