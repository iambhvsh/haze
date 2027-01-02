package `in`.iambhvsh.haze.domain.matching

import java.text.Normalizer
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object SpellingGuess {
    const val SURE = 0.78
    const val ALIKE = 0.65

    fun searches(query: String): List<String> {
        val words = words(query)
        val longest = words.maxByOrNull { it.length }?.takeIf { it.length >= 3 } ?: return emptyList()
        val others = words.filter { it != longest && it.length >= 3 && it !in COMMON }.sortedByDescending { it.length }.take(2)
        val candidates = buildList {
            addAll(others)
            if (words.size > 1) add(longest)
            add(longest.take(max(3, (longest.length * 0.7).roundToInt())))
            add(longest.take(max(3, longest.length / 2)))
        }
        return candidates.distinct().take(MOST_SEARCHES)
    }

    /** 0 to 1 similarity score between [query] and the closest contiguous word span in [title]. */
    fun likeness(query: String, title: String): Double {
        val typed = words(query).joinToString("")
        val words = words(title).take(MOST_WORDS)
        if (typed.isEmpty()) return 0.0
        var best = 0.0
        for (from in words.indices) {
            for (to in from + 1..words.size) {
                val part = words.subList(from, to).joinToString("")
                val alike = 1 - distance(typed, part).toDouble() / max(typed.length, part.length)
                // The whole title is a better answer than a piece out of a longer one.
                best = max(best, alike - (if (from > 0) 0.04 else 0.0) - (if (to < words.size) 0.02 else 0.0))
            }
        }
        return best
    }

    private fun words(text: String): List<String> =
        Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD)
            .replace(MARKS, "")
            .replace(JOINERS, "")
            .split(NOT_A_WORD)
            .filter { it.isNotEmpty() }

    /** Letters to change, add, drop or swap with their neighbour to get from [a] to [b]. */
    private fun distance(a: String, b: String): Int {
        var beforeLast = IntArray(b.length + 1)
        var last = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            val row = IntArray(b.length + 1)
            row[0] = i
            for (j in 1..b.length) {
                row[j] = min(min(last[j], row[j - 1]) + 1, last[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1)
                if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) row[j] = min(row[j], beforeLast[j - 2] + 1)
            }
            beforeLast = last
            last = row
        }
        return last[b.length]
    }

    private val MARKS = Regex("\\p{Mn}+")
    private val JOINERS = Regex("['’.]")
    private val NOT_A_WORD = Regex("[^\\p{L}\\p{N}]+")
    private val COMMON = setOf("the", "and", "for", "from", "with")
    private const val MOST_SEARCHES = 4
    private const val MOST_WORDS = 8
}
