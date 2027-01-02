package `in`.iambhvsh.haze.presentation.details

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import `in`.iambhvsh.haze.data.images.ArtworkPrefetcher
import `in`.iambhvsh.haze.data.local.dao.CustomListSummary
import `in`.iambhvsh.haze.data.local.entity.DownloadEntity
import `in`.iambhvsh.haze.data.local.entity.WatchLaterEntity
import `in`.iambhvsh.haze.data.remote.model.AiringEpisodeDto
import `in`.iambhvsh.haze.data.remote.model.AnimeDetailsDto
import `in`.iambhvsh.haze.data.remote.model.EpisodeDto
import `in`.iambhvsh.haze.data.repository.CustomListRepository
import `in`.iambhvsh.haze.data.repository.ReminderRepository
import `in`.iambhvsh.haze.data.repository.TitleArt
import `in`.iambhvsh.haze.data.repository.TitleArtRepository
import `in`.iambhvsh.haze.data.repository.TitleRatingRepository
import `in`.iambhvsh.haze.data.settings.AppSettingsStore
import `in`.iambhvsh.haze.domain.model.VideoServer
import `in`.iambhvsh.haze.domain.model.WatchProgress
import `in`.iambhvsh.haze.domain.repository.AnimeRepository
import `in`.iambhvsh.haze.domain.repository.DownloadRepository
import `in`.iambhvsh.haze.domain.repository.StreamingRepository
import `in`.iambhvsh.haze.domain.repository.WatchLaterRepository
import `in`.iambhvsh.haze.domain.repository.WatchProgressRepository
import `in`.iambhvsh.haze.presentation.player.session.PlaybackSession
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DetailsViewModel @Inject constructor(
    internal val repository: AnimeRepository,
    private val watchLaterRepository: WatchLaterRepository,
    internal val downloadRepository: DownloadRepository,
    internal val streamingRepository: StreamingRepository,
    internal val watchProgressRepository: WatchProgressRepository,
    internal val listRepository: CustomListRepository,
    internal val reminderRepository: ReminderRepository,
    internal val ratingRepository: TitleRatingRepository,
    internal val settings: AppSettingsStore,
    internal val artworkPrefetcher: ArtworkPrefetcher,
    private val playbackSession: PlaybackSession,
    private val titleArtRepository: TitleArtRepository,
    @ApplicationContext internal val context: Context,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    val animeId: Int = checkNotNull(savedStateHandle["animeId"])
    internal val mediaType: String = checkNotNull(savedStateHandle["mediaType"])

    internal val mutableUiState = MutableStateFlow<DetailsUiState>(DetailsUiState.Loading)
    val uiState: StateFlow<DetailsUiState> = mutableUiState.asStateFlow()

    val titleArt: StateFlow<TitleArt?> = flow { emit(titleArtRepository.find(mediaType, animeId) ?: TitleArt()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val isWatchLater: StateFlow<Boolean> = watchLaterRepository.isWatchLater(animeId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val remindable: StateFlow<Boolean> = uiState
        .map { (it as? DetailsUiState.Success)?.details?.let { d -> isUnreleased(d) } ?: false }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    @OptIn(ExperimentalCoroutinesApi::class)
    val reminderSet: StateFlow<Boolean> = settings.activeProfileId
        .flatMapLatest { id -> reminderRepository.isReminder(id, mediaType, animeId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    internal val titleProgress = watchProgressRepository.progressForTitle(mediaType, animeId)

    val episodeProgress: StateFlow<Map<Pair<Int, Int>, WatchProgress>> = titleProgress
        .map { rows -> rows.associateBy { it.season to it.episode } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val resumeTarget: StateFlow<WatchProgress?> = titleProgress
        .map { rows -> rows.firstOrNull()?.takeUnless { it.completed } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val latestEpisode: StateFlow<AiringEpisodeDto?> = mutableUiState
        .map { state ->
            (state as? DetailsUiState.Success)?.details?.lastEpisodeToAir
                ?.takeIf { it.seasonNumber > 0 && it.episodeNumber > 0 }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _episodeJump = MutableStateFlow<Pair<Int, Int>?>(null)
    val episodeJump: StateFlow<Pair<Int, Int>?> = _episodeJump.asStateFlow()

    /** Counted from TMDB season sizes so it doesn't need every season's episode list. */
    val titleWatched: StateFlow<Boolean> = combine(titleProgress, mutableUiState) { rows, state ->
        val details = (state as? DetailsUiState.Success)?.details ?: return@combine false
        if (mediaType == "movie") return@combine rows.any { it.completed }
        val aired = details.airedEpisodeCount()
        aired > 0 && rows.count { it.completed && it.season > 0 } >= aired
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    internal val mutableTitleWatchedBusy = MutableStateFlow(false)
    val titleWatchedBusy: StateFlow<Boolean> = mutableTitleWatchedBusy.asStateFlow()

    internal val mutableMessages = MutableSharedFlow<String>(extraBufferCapacity = 2)
    val messages: SharedFlow<String> = mutableMessages.asSharedFlow()

    val lists: StateFlow<List<CustomListSummary>> = listRepository.summaries()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val memberOf: StateFlow<Set<Long>> = listRepository.listIdsFor(mediaType, animeId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val rating: StateFlow<Int?> = ratingRepository.ratingFor(mediaType, animeId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val episodeDownloads: StateFlow<Map<Pair<Int, Int>, DownloadEntity>> =
        downloadRepository.getDownloadsForTitle(animeId, mediaType)
            .map { rows -> rows.associateBy { it.season to it.episode } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    internal val mutableDownloadOptions = MutableStateFlow<DownloadOptionsUiState?>(null)
    val downloadOptions: StateFlow<DownloadOptionsUiState?> = mutableDownloadOptions.asStateFlow()
    internal var downloadOptionsJob: Job? = null

    init {
        loadDetails()
    }

    fun toggleReminder() = toggleTitleReminder()

    fun jumpToLatest() {
        val latest = latestEpisode.value ?: return
        _episodeJump.value = latest.seasonNumber to latest.episodeNumber
        val shown = (mutableUiState.value as? DetailsUiState.Success)?.selectedSeasonDetails?.seasonNumber
        if (shown != latest.seasonNumber) loadSeason(latest.seasonNumber)
    }

    fun consumeEpisodeJump() {
        _episodeJump.value = null
    }

    fun loadDetails() = loadTitleDetails()

    fun toggleWatchLater() {
        val currentState = mutableUiState.value
        if (currentState is DetailsUiState.Success) {
            viewModelScope.launch {
                val details = currentState.details
                val item = WatchLaterEntity(details.id, details.name, details.posterPath, mediaType, details.voteAverage)
                if (isWatchLater.value) watchLaterRepository.removeFromWatchLaterById(details.id)
                else watchLaterRepository.addToWatchLater(item)
            }
        }
    }

    fun loadSeason(seasonNumber: Int) = loadSeasonDetails(seasonNumber)

    /** Stops the mini player talking over a trailer. What plays on a TV is left alone. */
    fun pauseForTrailer() {
        if (playbackSession.nowPlaying.value == null || playbackSession.castStatus.value.isCasting) return
        playbackSession.activePlayer.pause()
    }

    fun setWatched(episode: EpisodeDto, watched: Boolean) = markEpisodeWatched(episode, watched)
    fun setSeasonWatched(episodes: List<EpisodeDto>, watched: Boolean) = episodes.forEach { setWatched(it, watched) }
    fun setTitleWatched(watched: Boolean) = markTitleWatched(watched)
    fun setInList(listId: Long, add: Boolean) = updateListMembership(listId, add)
    fun rate(value: Int) = toggleTitleRating(value)
    fun createListWithTitle(name: String) = createListAndAdd(name)
    fun downloadEpisodes(episodes: List<EpisodeDto>) = enqueueEpisodes(episodes)
    fun openDownloadOptions(episodes: List<EpisodeDto>) = openOptions(episodes)
    fun closeDownloadOptions() { downloadOptionsJob?.cancel(); mutableDownloadOptions.value = null }
    fun retryDownloadOptions() { mutableDownloadOptions.value?.episodes?.let(::openDownloadOptions) }
    fun downloadFromServer(server: VideoServer) = startDownloadFromServer(server)

    private fun isUnreleased(details: AnimeDetailsDto): Boolean =
        if (mediaType == "movie") isFuture(details.date)
        else isFuture(details.firstAirDate) || details.status in setOf("Planned", "In Production", "Pilot")
}
