package `in`.iambhvsh.haze.data.streaming

import android.content.SharedPreferences
import `in`.iambhvsh.haze.domain.model.MediaIdentity
import `in`.iambhvsh.haze.domain.model.VideoServer
import java.util.concurrent.ConcurrentHashMap

internal class SourceBreaker(
    private val preferences: SharedPreferences
) {
    private val consecutiveFailures = ConcurrentHashMap<String, Int>()
    private val breakerOpenedAt = ConcurrentHashMap<String, Long>()

    fun recordSuccess(providerId: String) {
        consecutiveFailures.remove(providerId)
        breakerOpenedAt.remove(providerId)
    }

    fun recordFailure(providerId: String) {
        val failures = consecutiveFailures.merge(providerId, 1) { old, added -> old + added } ?: 1
        if (failures >= CIRCUIT_BREAKER_THRESHOLD) breakerOpenedAt[providerId] = System.currentTimeMillis()
    }

    fun isOpen(providerId: String): Boolean {
        if ((consecutiveFailures[providerId] ?: 0) < CIRCUIT_BREAKER_THRESHOLD) return false
        val openedAt = breakerOpenedAt[providerId] ?: return false
        return System.currentTimeMillis() - openedAt < BREAKER_COOLDOWN_MS
    }

    fun rememberServer(identity: MediaIdentity, server: VideoServer) {
        preferences.edit().putString(preferenceKey(identity), server.id).apply()
    }

    fun getRememberedServerId(identity: MediaIdentity): String? =
        preferences.getString(preferenceKey(identity), null)

    fun preferenceKey(identity: MediaIdentity): String = "last_stream_server:${identity.cacheKey}"

    @Synchronized
    fun rememberWorkingSource(identity: MediaIdentity, server: VideoServer) {
        if (server.providerId.isBlank()) return
        val key = workingSourceKey(identity)
        val order = preferences.getString(WORKING_SOURCE_ORDER_KEY, null)
            ?.split('\n')
            ?.filter { it.isNotBlank() && it != key }
            .orEmpty() + key
        val editor = preferences.edit()
            .putString(key, server.providerId)
            .putString(WORKING_SOURCE_ORDER_KEY, order.takeLast(MAX_REMEMBERED_TITLES).joinToString("\n"))
            .remove(LEGACY_WORKING_SOURCE_KEY)
            .remove("$LEGACY_WORKING_SOURCE_KEY:movie")
            .remove("$LEGACY_WORKING_SOURCE_KEY:tv")
        order.dropLast(MAX_REMEMBERED_TITLES).forEach { forgotten -> editor.remove(forgotten) }
        editor.apply()
    }

    fun lastWorkingSourceId(identity: MediaIdentity): String? =
        preferences.getString(workingSourceKey(identity), null)

    private fun workingSourceKey(identity: MediaIdentity): String =
        "$WORKING_SOURCE_KEY:${identity.tmdbType}:${identity.tmdbId}"

    private companion object {
        const val WORKING_SOURCE_KEY = "title_working_source"
        const val LEGACY_WORKING_SOURCE_KEY = "last_working_source"
        const val WORKING_SOURCE_ORDER_KEY = "title_working_source_order"
        const val MAX_REMEMBERED_TITLES = 100
        const val CIRCUIT_BREAKER_THRESHOLD = 5
        const val BREAKER_COOLDOWN_MS = 2 * 60_000L
    }
}
