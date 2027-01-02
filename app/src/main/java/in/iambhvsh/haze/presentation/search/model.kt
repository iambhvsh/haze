package `in`.iambhvsh.haze.presentation.search

import android.content.Context
import android.content.SharedPreferences
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.remote.model.AnimeDto
import `in`.iambhvsh.haze.data.settings.AppSettingsStore
import `in`.iambhvsh.haze.domain.model.AnimeCatalog
import `in`.iambhvsh.haze.domain.model.BrowseGenre
import `in`.iambhvsh.haze.domain.model.GenreShelf
import `in`.iambhvsh.haze.domain.model.shelves
import `in`.iambhvsh.haze.domain.repository.AnimeRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SearchViewModel @Inject constructor(
    internal val repository: AnimeRepository,
    internal val sharedPreferences: SharedPreferences,
    internal val json: Json,
    internal val settings: AppSettingsStore,
    @ApplicationContext private val context: Context
) : ViewModel() {

    internal val mutableUiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = mutableUiState.asStateFlow()

    /** One unique title per genre tile, fetched in batches while observed. */
    val genreArt: StateFlow<Map<BrowseGenre, AnimeDto>> = flow {
        val found = LinkedHashMap<BrowseGenre, AnimeDto>()
        BrowseGenre.entries.chunked(4).forEach { few ->
            val lists = coroutineScope {
                few.map { genre -> async { genre to repository.discoverByGenre(genre, 1).getOrNull().orEmpty() } }.awaitAll()
            }
            lists.forEach { (genre, titles) ->
                titles.firstOrNull { title ->
                    title.backdropPath != null && title.posterPath != null && found.values.none { it.id == title.id }
                }?.let {
                    found[genre] = it
                    genreCovers[genre] = it.id
                }
            }
            emit(found.toMap())
        }
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyMap())

    val shelves: StateFlow<Map<GenreShelf, List<AnimeDto>>> = mutableUiState.map { it.genre }.distinctUntilChanged().flatMapLatest { genre ->
        channelFlow {
            send(emptyMap())
            val found = mutableMapOf<GenreShelf, List<AnimeDto>>()
            val lock = Mutex()
            genre?.shelves.orEmpty().forEach { shelf ->
                launch {
                    val titles = repository.discoverShelf(shelf).getOrDefault(emptyList()).distinctBy { "${it.mediaType}:${it.id}" }
                    lock.withLock {
                        // Two or three titles are no shelf.
                        found[shelf] = titles.takeIf { it.size >= MIN_SHELF }.orEmpty()
                        send(found.toMap())
                    }
                }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyMap())

    val guess: StateFlow<SearchGuess?> = mutableUiState
        .map { state -> state.answered?.takeIf { it == state.query.trim() && state.genre == null && state.results.isEmpty() && !state.isLoading && state.error == null } }
        .distinctUntilChanged()
        .flatMapLatest { query ->
            if (query == null) flowOf(null) else flow<SearchGuess?> {
                emit(null)
                emit(guessSpelling(query))
            }
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, null)

    internal var searchJob: Job? = null
    internal var page = 1
    /** Extra pages fetched when filters hide most results; capped to avoid unbounded paging. */
    internal var autoLoadedPages = 0

    init {
        mutableUiState.update { it.copy(recent = loadRecent()) }
        viewModelScope.launch {
            repository.getCatalog(AnimeCatalog.TRENDING).onSuccess { list ->
                mutableUiState.update { it.copy(trending = list.take(8)) }
            }
        }
        // Each profile has its own, so nobody sees what another opened.
        viewModelScope.launch {
            settings.activeProfileId.collect { profile -> mutableUiState.update { it.copy(opened = loadOpened(profile)) } }
        }
    }

    fun onQueryChange(value: String) {
        mutableUiState.update { it.copy(query = value, genre = null) }
        searchJob?.cancel()
        if (value.trim().length < MIN_QUERY_LENGTH) {
            mutableUiState.update { it.copy(results = emptyList(), isLoading = false, error = null, endReached = false) }
            return
        }
        searchJob = viewModelScope.launch {
            delay(TYPING_DEBOUNCE_MS.milliseconds)
            loadPage(1)
        }
    }

    fun submit(value: String = mutableUiState.value.query) {
        val query = value.trim()
        if (query.isEmpty()) return
        mutableUiState.update { it.copy(query = query, genre = null) }
        rememberQuery(query)
        searchJob?.cancel()
        searchJob = viewModelScope.launch { loadPage(1) }
    }

    fun selectGenre(genre: BrowseGenre) {
        mutableUiState.update {
            it.copy(query = "", genre = genre, cover = null, filter = if (genre.isAnime) SearchFilter.ALL else it.filter)
        }
        searchJob?.cancel()
        searchJob = viewModelScope.launch { loadPage(1) }
    }

    fun clear() {
        searchJob?.cancel()
        mutableUiState.update {
            it.copy(query = "", genre = null, results = emptyList(), isLoading = false, error = null, endReached = false)
        }
    }

    fun onFilterSelected(filter: SearchFilter) {
        if (mutableUiState.value.filter == filter) return
        mutableUiState.update { it.copy(filter = filter) }
        // Movie/series filters narrow the TMDB request itself; anime is applied on the device.
        if (!mutableUiState.value.isBrowsing && mutableUiState.value.genre == null) retry()
    }

    fun onSortSelected(sort: SortOption) {
        if (mutableUiState.value.sort == sort) return
        mutableUiState.update { it.copy(sort = sort) }
        if (!mutableUiState.value.isBrowsing) retry()
    }

    fun onFiltersChange(filters: ResultFilters) {
        if (mutableUiState.value.filters == filters) return
        mutableUiState.update { it.copy(filters = filters) }
        autoLoadedPages = 0
        fillFilteredResults()
    }

    fun resetFilters() = onFiltersChange(ResultFilters())

    fun retry() {
        searchJob?.cancel()
        searchJob = viewModelScope.launch { loadPage(1) }
    }

    fun loadMore() {
        val state = mutableUiState.value
        if (state.isLoading || state.isLoadingMore || state.endReached || state.isBrowsing) return
        searchJob = viewModelScope.launch { loadPage(page + 1) }
    }

    internal fun searchFailedMessage(): String = context.getString(R.string.search_failed_short)

    fun acceptGuess(title: String) {
        mutableUiState.update { it.copy(filter = SearchFilter.ALL) }
        submit(title)
    }

    fun rememberOpened(title: AnimeDto) = rememberOpened(
        OpenedTitle(title.id, if (title.isMovie) "movie" else "tv", title.name, title.posterPath, title.backdropPath, mutableUiState.value.query.trim())
    )

    fun rememberOpened(title: OpenedTitle) = saveOpened(
        (listOf(title) + mutableUiState.value.opened.filterNot { it.id == title.id && it.mediaType == title.mediaType }).take(MAX_RECENT)
    )

    fun removeOpened(title: OpenedTitle) {
        saveOpened(mutableUiState.value.opened - title)
        mutableUiState.value.recent.firstOrNull { it.equals(title.query, ignoreCase = true) }?.let(::removeRecent)
    }

    fun removeRecent(query: String) {
        val updated = mutableUiState.value.recent - query
        mutableUiState.update { it.copy(recent = updated) }
        persistRecent(updated)
    }

    fun clearRecent() {
        saveOpened(emptyList())
        mutableUiState.update { it.copy(recent = emptyList()) }
        sharedPreferences.edit().remove(RECENT_KEY).apply()
    }

    internal companion object {
        const val MIN_SHELF = 4
        val genreCovers = ConcurrentHashMap<BrowseGenre, Int>()
        const val MIN_QUERY_LENGTH = 2
        const val TYPING_DEBOUNCE_MS = 400L
        const val MIN_FILTERED_RESULTS = 12
        const val MAX_AUTO_PAGES = 5
    }
}
