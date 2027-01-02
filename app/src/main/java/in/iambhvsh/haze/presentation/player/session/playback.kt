package `in`.iambhvsh.haze.presentation.player.session

import android.util.Log
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ProcessLifecycleOwner
import `in`.iambhvsh.haze.data.streaming.DeadStreamLinks
import `in`.iambhvsh.haze.data.streaming.ServerChoice
import `in`.iambhvsh.haze.data.streaming.ProbeVerdict
import `in`.iambhvsh.haze.data.streaming.StreamProbe
import `in`.iambhvsh.haze.domain.model.MediaIdentity
import `in`.iambhvsh.haze.domain.model.VideoServer
import `in`.iambhvsh.haze.domain.repository.StreamingRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.milliseconds

/** Tracks a background source search after the player screen closes before playback starts. */
data class PendingPlayback(
    val item: NowPlaying,
    val checked: Int = 0,
    val total: Int = 0,
    val failed: Boolean = false
)

/**
 * Continues source resolution on the app scope after the player screen closes before playback
 * starts, handing control back via [cancel] if the screen reopens.
 */
@Singleton
class PlaybackHandoff @Inject constructor(
    private val session: PlaybackSession,
    private val streamingRepository: StreamingRepository,
    private val probe: StreamProbe,
    private val deadLinks: DeadStreamLinks
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var job: Job? = null

    // Main thread only; next episode opens a screen before the previous closes.
    private var openScreens = 0

    fun screenOpened() { openScreens++ }

    fun screenClosed(): Boolean {
        openScreens = (openScreens - 1).coerceAtLeast(0)
        return openScreens == 0
    }

    private val _pending = MutableStateFlow<PendingPlayback?>(null)
    val pending: StateFlow<PendingPlayback?> = _pending.asStateFlow()

    /** Continues [identity]'s search without a screen, trying [loading] first if present. */
    fun takeOver(
        item: NowPlaying,
        identity: MediaIdentity,
        known: List<VideoServer>,
        failed: Set<String>,
        loading: VideoServer?
    ) {
        job?.cancel()
        _pending.value = if (loading == null) PendingPlayback(item) else null
        job = scope.launch {
            val tried = failed.toMutableSet()
            val candidates = MutableStateFlow(known)
            val searchDone = MutableStateFlow(false)
            // Re-run because the screen's search died with its ViewModel; hits cache if already done.
            val search = launch {
                streamingRepository.resolveServers(identity, includeFallbacks = false, preferLastWorking = true)
                    .catch { error -> Log.w(TAG, "Background source search failed", error) }
                    .collect { progress ->
                        candidates.value = (candidates.value + progress.servers).distinctBy { it.id }
                        _pending.value?.let { pending ->
                            _pending.value = pending.copy(checked = progress.completedProviders, total = progress.totalProviders)
                        }
                    }
                searchDone.value = true
            }

            var attempts = 0
            var current = loading
            while (attempts < MAX_ATTEMPTS) {
                if (current == null) {
                    current = nextCandidate(candidates, searchDone, tried, wanted = loading) ?: break
                    tried += current.id
                    // A dead link is skipped before it costs a player open.
                    if (probe.verdict(current) == ProbeVerdict.DEAD) {
                        deadLinks.markDead(current.url)
                        current = null
                        continue
                    }
                    // Avoid starting playback behind the launcher when background playback is off.
                    if (!session.keepPlayingInBackground) awaitForeground()
                    if (!session.playFromSearch(item, current)) {
                        current = null
                        continue
                    }
                    _pending.value = null
                }
                attempts++
                when (awaitOutcome(item.key)) {
                    Outcome.PLAYING -> {
                        streamingRepository.rememberServer(identity, current)
                        streamingRepository.rememberWorkingSource(identity, current)
                        search.cancel()
                        return@launch
                    }
                    Outcome.REPLACED -> {
                        search.cancel()
                        _pending.value = null
                        return@launch
                    }
                    Outcome.FAILED -> {
                        deadLinks.markDead(current.url)
                        tried += current.id
                        streamingRepository.forgetResolvedServers(identity)
                        current = null
                    }
                }
            }
            search.cancel()
            session.stop(keepSleepTimer = true)
            _pending.value = PendingPlayback(item, failed = true)
        }
    }

    private suspend fun awaitForeground() {
        val lifecycle = ProcessLifecycleOwner.get().lifecycle
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) return
        lifecycle.currentStateFlow.first { it.isAtLeast(Lifecycle.State.STARTED) }
    }

    fun cancel() {
        job?.cancel()
        job = null
        _pending.value = null
    }

    private suspend fun nextCandidate(
        candidates: MutableStateFlow<List<VideoServer>>,
        searchDone: MutableStateFlow<Boolean>,
        tried: Set<String>,
        wanted: VideoServer?
    ): VideoServer? {
        fun pick() = candidates.value.filterNot { it.id in tried }
            .let { left ->
                if (wanted != null) ServerChoice.standIn(wanted, left) { deadLinks.isDead(it.url) }
                else left.minByOrNull { deadLinks.isDead(it.url) }
            }
        while (true) {
            pick()?.let { return it }
            if (searchDone.value) return pick()
            val seen = candidates.value.size
            race(
                { candidates.first { it.size != seen } },
                { searchDone.first { it } }
            )
        }
    }

    private suspend fun awaitOutcome(key: String): Outcome =
        withTimeoutOrNull(START_TIMEOUT_MS.milliseconds) {
            race(
                { session.isPlaying.first { it }; Outcome.PLAYING },
                { session.playbackFailures.first { it == key }; Outcome.FAILED },
                { session.nowPlaying.map { it?.key }.filter { it != key }.first(); Outcome.REPLACED }
            )
        } ?: Outcome.FAILED

    private suspend fun <T> race(vararg blocks: suspend () -> T): T = coroutineScope {
        val racers = blocks.map { block -> async { block() } }
        select { racers.forEach { racer -> racer.onAwait { it } } }.also { racers.forEach { it.cancel() } }
    }

    private enum class Outcome { PLAYING, FAILED, REPLACED }

    private companion object {
        const val TAG = "PlaybackHandoff"
        const val MAX_ATTEMPTS = 4
        const val START_TIMEOUT_MS = 45_000L
    }
}
