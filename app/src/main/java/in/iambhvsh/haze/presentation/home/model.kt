package `in`.iambhvsh.haze.presentation.home

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.images.ArtworkPrefetcher
import `in`.iambhvsh.haze.data.images.TmdbImages
import `in`.iambhvsh.haze.data.remote.model.AnimeDto
import `in`.iambhvsh.haze.data.repository.CustomListRepository
import `in`.iambhvsh.haze.data.repository.HiddenTitlesRepository
import `in`.iambhvsh.haze.data.repository.ProfileRepository
import `in`.iambhvsh.haze.data.repository.TitleArt
import `in`.iambhvsh.haze.data.repository.TitleArtRepository
import `in`.iambhvsh.haze.data.repository.TitleRatingRepository
import `in`.iambhvsh.haze.data.settings.AppSettingsStore
import `in`.iambhvsh.haze.data.settings.HomeRows
import `in`.iambhvsh.haze.domain.model.AnimeCatalog
import `in`.iambhvsh.haze.domain.model.StreamingService
import `in`.iambhvsh.haze.domain.model.WatchProgress
import `in`.iambhvsh.haze.domain.repository.AnimeRepository
import `in`.iambhvsh.haze.domain.repository.WatchLaterRepository
import `in`.iambhvsh.haze.domain.repository.WatchProgressRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: AnimeRepository,
    private val watchProgressRepository: WatchProgressRepository,
    private val hiddenTitlesRepository: HiddenTitlesRepository,
    profileRepository: ProfileRepository,
    private val ratingRepository: TitleRatingRepository,
    private val listRepository: CustomListRepository,
    private val watchLaterRepository: WatchLaterRepository,
    private val artworkPrefetcher: ArtworkPrefetcher,
    private val appSettingsStore: AppSettingsStore,
    private val titleArt: TitleArtRepository,
    @ApplicationContext private val context: Context
) : ViewModel() {

    /** The feed as loaded; [uiState] is this minus the titles the user hid. */
    private val _uiState = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val uiState: StateFlow<HomeUiState> = combine(_uiState, hiddenTitlesRepository.hiddenKeys) { state, hidden ->
        if (state is HomeUiState.Success && hidden.isNotEmpty()) state.without(hidden) else state
    }.stateIn(viewModelScope, SharingStarted.Eagerly, HomeUiState.Loading)

    val continueWatching: StateFlow<List<WatchProgress>> = watchProgressRepository.continueWatching()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** What decides how far a show is to its end, by title; asked again after the feed reloads. */
    private val showFacts = ConcurrentHashMap<String, ShowFacts>()
    private val askedFacts = ConcurrentHashMap.newKeySet<String>()

    /** How much is left of what is being watched, by [key]. Lengths come first, episode counts when TMDB answers. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val leftToWatch: StateFlow<Map<String, LeftToWatch>> =
        combine(continueWatching, watchProgressRepository.allProgress()) { items, all -> items to all.groupBy { it.key } }
            .transformLatest { (items, saved) ->
                fun work() = items.associate { it.key to leftToWatch(it, saved[it.key].orEmpty(), showFacts[it.key]) }
                emit(work())
                val missing = items.filter { !it.isMovie && it.key !in askedFacts }
                if (missing.isEmpty()) return@transformLatest
                missing.chunked(4).forEach { few ->
                    coroutineScope {
                        few.map { item ->
                            async {
                                val details = repository.getShortDetails(item.tmdbId, item.mediaType).getOrNull()
                                ensureActive()
                                if (details != null) {
                                    details.showFacts()?.let { showFacts[item.key] = it }
                                    askedFacts += item.key
                                }
                            }
                        }.awaitAll()
                    }
                }
                emit(work())
            }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    /** Logos and clean posters for the hero, by "type:id", nearest titles first. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val heroArt: StateFlow<Map<String, TitleArt>> = uiState
        .map { state -> (state as? HomeUiState.Success)?.hero.orEmpty().map { Triple(it.homeMediaType, it.id, it.originalLanguage) } }
        .distinctUntilChanged()
        .transformLatest { titles ->
            var found = emptyMap<String, TitleArt>()
            titles.chunked(3).forEach { few ->
                found = found + coroutineScope {
                    few.map { (type, id, language) -> async { "$type:$id" to (titleArt.find(type, id, language) ?: TitleArt()) } }.awaitAll()
                }
                emit(found)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    /** Home's rows in the order chosen in Settings, without the hidden ones (keys from [HomeRows]). */
    val rowOrder: StateFlow<List<String>> = appSettingsStore.settings
        .map { settings -> HomeRows.ordered(settings.homeRowOrder).filterNot { it in settings.hiddenHomeRows } }
        .distinctUntilChanged()
        .stateIn(
            viewModelScope, SharingStarted.Eagerly,
            appSettingsStore.current.let { s -> HomeRows.ordered(s.homeRowOrder).filterNot { it in s.hiddenHomeRows } }
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    private val listKeySets: StateFlow<List<Set<Pair<String, Int>>>> =
        listRepository.summaries().flatMapLatest { summaries ->
            if (summaries.isEmpty()) flowOf(emptyList())
            else combine(summaries.map { listRepository.items(it.id) }) { arrays ->
                arrays.map { items -> items.map { it.mediaType to it.tmdbId }.toSet() }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // Only 2-flow combines: the wider overloads don't resolve on this classpath.
    private val matchInputs: StateFlow<MatchInputs> = combine(
        combine(ratingRepository.entities, listKeySets) { ratings, lists -> ratings to lists },
        combine(
            combine(watchLaterRepository.getWatchLaterList(), watchProgressRepository.allProgress()) { s, p -> s to p },
            hiddenTitlesRepository.hiddenKeys
        ) { savedProgress, hidden -> Triple(savedProgress.first, savedProgress.second, hidden) }
    ) { ratingsLists, sph -> MatchInputs(ratingsLists.first, ratingsLists.second, sph.first, sph.second, sph.third) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MatchInputs(emptyList(), emptyList(), emptyList(), emptyList(), emptySet()))

    /** Taste-matched titles from the loaded catalogs; empty until the first like. */
    val matches: StateFlow<List<MatchUi>> = combine(_uiState, matchInputs, ::matchForState)
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch {
            profileRepository.activeProfile.map { it?.isKids }.distinctUntilChanged().collect { if (it != null) loadData() }
        }
        viewModelScope.launch {
            appSettingsStore.settings.map { it.hiddenHomeRows }.distinctUntilChanged().drop(1)
                .collect { if (_uiState.value is HomeUiState.Success) loadServiceRows(forceRefresh = false) }
        }
    }

    fun hideTitle(anime: AnimeDto) { viewModelScope.launch { hiddenTitlesRepository.hide(anime.homeMediaType, anime.id, anime.name) } }
    fun unhideTitle(anime: AnimeDto) { viewModelScope.launch { hiddenTitlesRepository.unhide(anime.homeMediaType, anime.id) } }
    fun removeFromContinueWatching(item: WatchProgress) { viewModelScope.launch { watchProgressRepository.dismiss(item.mediaType, item.tmdbId) } }

    private var serviceRowsJob: Job? = null

    /** Pull-to-refresh keeps the current feed on screen while the new one loads. */
    fun refresh() {
        val current = _uiState.value
        if (current is HomeUiState.Success) _uiState.value = current.copy(isRefreshing = true)
        loadData(showLoading = current !is HomeUiState.Success, forceRefresh = true)
    }

    fun loadData(showLoading: Boolean = true, forceRefresh: Boolean = false) {
        serviceRowsJob?.cancel()
        askedFacts.clear()
        viewModelScope.launch {
            if (showLoading) _uiState.value = HomeUiState.Loading
            val catalogs = coroutineScope {
                AnimeCatalog.entries.associateWith { async { repository.getCatalog(it, forceRefresh) } }
                    .mapValues { (_, req) -> req.await().getOrDefault(emptyList()) }
            }
            if (catalogs.values.all { it.isEmpty() }) {
                _uiState.value = HomeUiState.Error(context.getString(R.string.st_could_not_catalog))
                return@launch
            }
            val trending = catalogs.getValue(AnimeCatalog.TRENDING)
            val rails = listOf(
                HomeRail("top10", context.getString(R.string.home_top10_week), RailStyle.RANKED, trending.take(10)),
                HomeRail("new-episodes", context.getString(R.string.home_new_episodes_week), RailStyle.LANDSCAPE, catalogs.getValue(AnimeCatalog.NEW_EPISODES).filter { it.backdropPath != null }),
                HomeRail("popular-movies", context.getString(R.string.home_popular_movies), RailStyle.POSTER, catalogs.getValue(AnimeCatalog.POPULAR_MOVIES)),
                HomeRail("popular-series", context.getString(R.string.home_popular_series), RailStyle.POSTER, catalogs.getValue(AnimeCatalog.POPULAR_SERIES)),
                HomeRail("anime", context.getString(R.string.home_trending_anime), RailStyle.POSTER, catalogs.getValue(AnimeCatalog.TRENDING_ANIME)),
                HomeRail("recent-anime-episodes", context.getString(R.string.home_recent_anime_episodes), RailStyle.LANDSCAPE, catalogs.getValue(AnimeCatalog.RECENT_ANIME_EPISODES).filter { it.backdropPath != null }),
                HomeRail("top-rated", context.getString(R.string.home_critically_acclaimed), RailStyle.POSTER, catalogs.getValue(AnimeCatalog.TOP_RATED_MOVIES)),
                HomeRail("anime-movies", context.getString(R.string.home_anime_movies), RailStyle.POSTER, catalogs.getValue(AnimeCatalog.ANIME_MOVIES))
            ).filter { it.items.isNotEmpty() }
            val keptServiceRails = if (showLoading) emptyList() else {
                (_uiState.value as? HomeUiState.Success)?.rails.orEmpty().filter { it.key.startsWith(SERVICE_RAIL_PREFIX) }
            }
            val success = HomeUiState.Success(trending.filter { it.posterPath != null }.take(8), rails + keptServiceRails)
            _uiState.value = success
            prefetchArtwork(success.hero, rails)
            loadServiceRows(forceRefresh)
        }
    }

    private fun loadServiceRows(forceRefresh: Boolean) {
        serviceRowsJob?.cancel()
        serviceRowsJob = viewModelScope.launch {
            val serviceRails = coroutineScope {
                val hidden = appSettingsStore.current.hiddenHomeRows
                StreamingService.entries.filterNot { HomeRows.serviceKey(it) in hidden }.map { service ->
                    async { service to repository.getServiceCatalog(service, forceRefresh).getOrDefault(emptyList()) }
                }.awaitAll()
            }.map { (service, items) ->
                HomeRail(HomeRows.serviceKey(service), context.getString(R.string.home_popular_on_service, service.displayName), RailStyle.POSTER, items)
            }.filter { it.items.isNotEmpty() }
            _uiState.update { state ->
                if (state !is HomeUiState.Success) return@update state
                state.copy(rails = state.rails.filterNot { it.key.startsWith(SERVICE_RAIL_PREFIX) } + serviceRails)
            }
            prefetchArtwork(emptyList(), serviceRails)
        }
    }

    private fun prefetchArtwork(heroItems: List<AnimeDto>, railList: List<HomeRail>) {
        val hero = heroItems.map { TmdbImages.url("w780", it.posterPath) }
        val rails = railList.flatMap { rail ->
            rail.items.take(PREFETCH_PER_RAIL).map { item ->
                when (rail.style) {
                    RailStyle.LANDSCAPE -> TmdbImages.url("w780", item.backdropPath)
                    RailStyle.RANKED, RailStyle.POSTER -> TmdbImages.url("w342", item.posterPath)
                }
            }
        }
        artworkPrefetcher.prefetch(hero + rails)
    }
}
