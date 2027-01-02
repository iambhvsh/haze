package `in`.iambhvsh.haze.data.streaming

import android.os.SystemClock
import `in`.iambhvsh.haze.domain.model.MediaIdentity
import `in`.iambhvsh.haze.domain.model.ServerResolution
import javax.inject.Inject
import javax.inject.Singleton

/** Short-lived in-memory cache of resolved streams; invalidated on playback failure via [forget]. */
@Singleton
class ResolvedStreamCache internal constructor(private val clock: () -> Long) {

    @Inject
    constructor() : this({ SystemClock.elapsedRealtime() })

    private data class Entry(val sources: String, val resolution: ServerResolution, val storedAt: Long)

    private val entries = object : LinkedHashMap<String, Entry>(MAX_ENTRIES, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Entry>?): Boolean =
            size > MAX_ENTRIES
    }

    @Synchronized
    fun get(identity: MediaIdentity, sources: String): ServerResolution? {
        val key = identity.cacheKey
        val entry = entries[key] ?: return null
        if (entry.sources != sources || clock() - entry.storedAt !in 0L until TTL_MS) {
            entries.remove(key)
            return null
        }
        return entry.resolution
    }

    @Synchronized
    fun put(identity: MediaIdentity, sources: String, resolution: ServerResolution) {
        if (!resolution.isComplete || resolution.servers.isEmpty()) return
        entries[identity.cacheKey] = Entry(sources, resolution, clock())
    }

    @Synchronized
    fun forget(identity: MediaIdentity) {
        entries.remove(identity.cacheKey)
    }

    @Synchronized
    fun clear() = entries.clear()

    internal companion object {
        const val TTL_MS = 10 * 60_000L
        const val MAX_ENTRIES = 24
    }
}
