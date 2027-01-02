package `in`.iambhvsh.haze.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import `in`.iambhvsh.haze.data.remote.model.AnimeDto
import `in`.iambhvsh.haze.data.repository.HiddenTitlesRepository
import `in`.iambhvsh.haze.domain.model.WatchProgress
import `in`.iambhvsh.haze.domain.repository.AnimeRepository
import `in`.iambhvsh.haze.domain.repository.WatchProgressRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds

/** A title and its length: the film's, or one episode's. Null until that has been looked up. */
data class TimedPick(val item: AnimeDto, val minutes: Int?) {
    /** Until its length is known, a title is taken to last as long as the time it was [found] for. */
    fun fits(time: Int, found: Int): Boolean = (minutes ?: found) <= time
}

data class TimedPicks(
    val time: Int = 0,
    val anime: Boolean = false,
    val loading: Boolean = true,
    val failed: Boolean = false,
    /** True once lengths have also resolved. */
    val settled: Boolean = false,
    val picks: List<TimedPick> = emptyList()
)

/** Finds titles fitting the available time; fetches lengths afterward so results appear immediately. */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TimeToSpareViewModel @Inject constructor(
    private val repository: AnimeRepository,
    private val progress: WatchProgressRepository,
    private val hidden: HiddenTitlesRepository
) : ViewModel() {
    private data class Ask(val time: Int, val anime: Boolean, val attempt: Int)

    private val ask = MutableStateFlow<Ask?>(null)

    private val lengths = HashMap<String, Int>()
    private val kept = HashMap<Boolean, TimedPicks>()
    private var lastKind: Boolean? = null

    val picks: StateFlow<TimedPicks> = ask.filterNotNull()
        .flatMapLatest { find(it.time, it.anime) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TimedPicks())

    private val _startedAnime = MutableStateFlow(emptySet<String>())
    val startedAnime: StateFlow<Set<String>> = _startedAnime.asStateFlow()
    private val askedStarted = HashSet<String>()

    fun look(minutes: Int, anime: Boolean) {
        val now = ask.value
        if (now?.time != minutes || now.anime != anime) ask.value = Ask(minutes, anime, 0)
    }

    /** Finds out which of [started] are anime. Ends once all have been asked; one that failed is asked again next time. */
    suspend fun findStartedAnime(started: List<WatchProgress>) = coroutineScope {
        val gate = Semaphore(PARALLEL_LOOKUPS)
        started.filter { it.key !in askedStarted }.forEach { item ->
            launch {
                val details = gate.withPermit { repository.getShortDetails(item.tmdbId, item.mediaType) }.getOrNull()
                ensureActive()
                if (details != null) {
                    askedStarted += item.key
                    if (details.isAnime) _startedAnime.update { it + item.key }
                }
            }
        }
    }

    fun retry() {
        ask.value = ask.value?.let { it.copy(attempt = it.attempt + 1) }
    }

    /** Everything here runs on the main thread, one step at a time; only the requests are elsewhere. */
    private fun find(time: Int, anime: Boolean): Flow<TimedPicks> = channelFlow {
        val sameKind = lastKind == anime
        lastKind = anime
        val last = kept[anime]
        // Going back to the other choice shows what was there.
        if (!sameKind && last != null && last.time == time && last.settled && !last.failed) {
            send(last)
            return@channelFlow
        }
        val before = last?.let { prev -> prev.picks.filter { it.fits(time, prev.time) } }.orEmpty()
        val found = arrayOfNulls<List<AnimeDto>>(KINDS.size)
        var waiting = KINDS.size
        var failed = false
        var settled = false
        suspend fun show() {
            val picks = KINDS.flatMapIndexed { index, kind ->
                // What still fits stays on screen until its own shelf has been answered.
                found[index]?.map { TimedPick(it, lengths[it.titleKey]) }?.filter { it.fits(time, time) }
                    ?: before.filter { it.item.kind == kind }
            }
            val now = TimedPicks(time, anime, loading = waiting > 0, failed = failed, settled = settled, picks = picks)
            kept[anime] = now
            send(now)
        }

        show()
        // The dial passes many values on its way to the one meant.
        if (sameKind) delay(SETTLE_MS.milliseconds)
        // Seen films, and shows already begun, which have their own place on the screen.
        val known = progress.allProgress().first().mapTo(HashSet()) { "${it.mediaType}:${it.tmdbId}" }
        val skipped = hidden.hiddenKeys.first()
        val gate = Semaphore(PARALLEL_LOOKUPS)
        coroutineScope { KINDS.forEachIndexed { index, kind ->
            launch {
                val answer = repository.discoverByLength(kind, if (kind == "movie") movieLengths(time, anime) else episodeLengths(time, anime), anime).getOrNull()
                // A cancelled look-up comes back empty as well.
                ensureActive()
                val titles = answer.orEmpty()
                    .filter { it.isOut() && it.titleKey !in known && HiddenTitlesRepository.key(it.kind, it.id) !in skipped }
                    .take(PICKS_EACH)
                if (answer == null) failed = true
                found[index] = titles
                waiting--
                show()
                titles.filter { it.titleKey !in lengths }.forEach { title ->
                    launch {
                        val minutes = gate.withPermit { repository.getShortDetails(title.id, title.kind) }.getOrNull()?.lengthInMinutes()
                        ensureActive()
                        if (minutes != null) {
                            lengths[title.titleKey] = minutes
                            show()
                        }
                    }
                }
            }
        } }
        settled = true
        show()
    }

    private companion object {
        val KINDS = listOf("movie", "tv")
        const val SETTLE_MS = 300L
        const val PICKS_EACH = 12
        const val PARALLEL_LOOKUPS = 6

        /** A film that fills the time, not one that leaves most of it over. Hardly any anime film lasts over two hours. */
        fun movieLengths(time: Int, anime: Boolean) = (time - 35).coerceIn(5, if (anime) 85 else time)..time

        /** An anime episode lasts about 24 minutes, however much time there is. */
        fun episodeLengths(time: Int, anime: Boolean) = (time - 20).coerceIn(5, if (anime) 20 else 40)..time.coerceAtMost(70)
    }
}
