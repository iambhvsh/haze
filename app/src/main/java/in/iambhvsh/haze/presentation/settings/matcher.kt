package `in`.iambhvsh.haze.presentation.settings

import java.text.Normalizer

/** Pure-Kotlin settings search; folds 1:1 to lowercase ASCII so match ranges map back cleanly. */
internal object SettingsSearch {

    data class Candidate(
        val key: String,
        val title: String,
        val summary: String?,
        val section: String,
        val terms: List<String> = emptyList()
    )

    data class Match(val key: String, val rank: Int)

    fun tokens(query: String): List<String> =
        fold(query).split(WHITESPACE).filter { it.isNotEmpty() }.distinct()

    /** Ranks: title prefix, word start, all words in title, elsewhere; ties keep original order. */
    fun search(candidates: List<Candidate>, query: String): List<Match> {
        val words = tokens(query)
        if (words.isEmpty()) return emptyList()
        val whole = words.joinToString(" ")
        return candidates.mapIndexedNotNull { order, candidate ->
            val title = fold(candidate.title)
            val everything = buildString {
                append(title)
                candidate.summary?.let { append('\n').append(fold(it)) }
                append('\n').append(fold(candidate.section))
                candidate.terms.forEach { append('\n').append(fold(it)) }
            }
            if (!words.all { everything.contains(it) }) return@mapIndexedNotNull null
            val rank = when {
                title.startsWith(whole) -> 0
                startsWord(title, whole) -> 1
                words.all { title.contains(it) } -> 2
                else -> 3
            }
            Triple(candidate.key, rank, order)
        }
            .sortedWith(compareBy({ it.second }, { it.third }))
            .map { (key, rank, _) -> Match(key, rank) }
    }

    fun highlights(text: String, query: String): List<IntRange> {
        val words = tokens(query)
        if (words.isEmpty() || text.isEmpty()) return emptyList()
        val folded = fold(text)
        val ranges = words.flatMap { word ->
            generateSequence(folded.indexOf(word).takeIf { it >= 0 }) { previous ->
                folded.indexOf(word, previous + 1).takeIf { it >= 0 }
            }.map { start -> start until start + word.length }.toList()
        }.sortedBy { it.first }
        val merged = mutableListOf<IntRange>()
        for (range in ranges) {
            val last = merged.lastOrNull()
            if (last != null && range.first <= last.last + 1) {
                merged[merged.lastIndex] = last.first..maxOf(last.last, range.last)
            } else {
                merged += range
            }
        }
        return merged
    }

    fun fold(text: String): String = buildString(text.length) {
        for (char in text) append(foldChar(char))
    }

    private fun foldChar(char: Char): Char {
        if (char.code < 0x80) return char.lowercaseChar()
        // NFD splits an accented letter into its base letter and the accent; keep the base.
        val base = Normalizer.normalize(char.toString(), Normalizer.Form.NFD).firstOrNull() ?: char
        return base.lowercaseChar()
    }

    private fun startsWord(text: String, prefix: String): Boolean {
        var index = text.indexOf(prefix)
        while (index >= 0) {
            if (index == 0 || !text[index - 1].isLetterOrDigit()) return true
            index = text.indexOf(prefix, index + 1)
        }
        return false
    }

    private val WHITESPACE = Regex("\\s+")
}
