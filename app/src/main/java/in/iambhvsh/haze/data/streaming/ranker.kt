package `in`.iambhvsh.haze.data.streaming

import `in`.iambhvsh.haze.domain.model.StreamQuality
import `in`.iambhvsh.haze.domain.model.VideoServer
import java.util.Locale

internal object ServerRanker {
    fun mergeAndRank(
        existing: List<VideoServer>,
        incoming: List<VideoServer>,
        providerPriorities: Map<String, Int>,
        preferredServerId: String?,
        providerFirst: Boolean = false,
        qualityCapHeight: Int = Int.MAX_VALUE,
        preferredAudioLanguage: String? = null
    ): List<VideoServer> {
        val merged = linkedMapOf<String, VideoServer>()
        (existing + incoming).forEach { candidate ->
            val key = candidate.url.substringBefore('#')
            val current = merged[key]
            if (current == null || compare(candidate, current, providerPriorities, providerFirst, qualityCapHeight, preferredAudioLanguage) < 0) {
                merged[key] = candidate
            }
        }

        return merged.values.sortedWith { left, right ->
            when {
                left.id == preferredServerId && right.id != preferredServerId -> -1
                right.id == preferredServerId && left.id != preferredServerId -> 1
                else -> compare(left, right, providerPriorities, providerFirst, qualityCapHeight, preferredAudioLanguage)
            }
        }
            // Source lists key rows by id; deduplicate so repeated provider ids don't crash.
            .distinctBy { it.id }
    }

    /**
     * Checks if [servers] meets [qualityCapHeight] (or 1080p+ when uncapped, since 4K is rare).
     * Ignores UNKNOWN/HD labels.
     */
    fun reachesQualityCap(servers: List<VideoServer>, qualityCapHeight: Int): Boolean {
        val known = servers.filter { it.quality != StreamQuality.UNKNOWN && it.quality != StreamQuality.HD }
        if (qualityCapHeight <= 0) return known.any { it.quality.rank >= StreamQuality.Q1080.rank }
        val capRank = StreamQuality.maxRankForHeight(qualityCapHeight).coerceAtMost(StreamQuality.Q2160.rank)
        return known.any { it.quality.rank == capRank }
    }

    private fun matchesLanguage(audioLanguage: String?, target: String?): Boolean {
        if (audioLanguage.isNullOrBlank() || target.isNullOrBlank()) return false
        val a = audioLanguage.trim().lowercase(Locale.ROOT)
        val t = target.trim().lowercase(Locale.ROOT)
        if (a == t || a.startsWith(t) || t.startsWith(a)) return true
        val targetDisplay = Locale.forLanguageTag(t).getDisplayLanguage(Locale.ENGLISH).lowercase(Locale.ROOT)
        return targetDisplay.isNotBlank() && targetDisplay != t && a.contains(targetDisplay)
    }

    private fun compare(
        left: VideoServer,
        right: VideoServer,
        providerPriorities: Map<String, Int>,
        providerFirst: Boolean,
        qualityCapHeight: Int,
        preferredAudioLanguage: String?
    ): Int {
        val provider = (providerPriorities[left.providerId] ?: Int.MAX_VALUE)
            .compareTo(providerPriorities[right.providerId] ?: Int.MAX_VALUE)
        if (providerFirst && provider != 0) return provider
        // Prefer servers that fit the quality cap.
        val cap = qualityCapHeight.takeIf { it > 0 } ?: Int.MAX_VALUE
        val leftFits = left.quality.fitsHeightCap(cap)
        val rightFits = right.quality.fitsHeightCap(cap)
        if (leftFits != rightFits) return if (leftFits) -1 else 1
        val quality = right.quality.rank.compareTo(left.quality.rank)
        if (quality != 0) return quality
        if (!preferredAudioLanguage.isNullOrBlank()) {
            val leftLang = matchesLanguage(left.audioLanguage, preferredAudioLanguage)
            val rightLang = matchesLanguage(right.audioLanguage, preferredAudioLanguage)
            if (leftLang != rightLang) return if (leftLang) -1 else 1
        }
        val audio = right.audio.rank.compareTo(left.audio.rank)
        if (audio != 0) return audio
        if (provider != 0) return provider
        return left.name.compareTo(right.name, ignoreCase = true)
    }
}
