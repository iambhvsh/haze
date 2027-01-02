package `in`.iambhvsh.haze.presentation.player

import android.content.Context
import android.content.SharedPreferences
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.mediarouter.media.MediaRouteSelector
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import `in`.iambhvsh.haze.data.images.ArtworkPrefetcher
import `in`.iambhvsh.haze.data.local.dao.CustomListSummary
import `in`.iambhvsh.haze.data.local.entity.DownloadEntity
import `in`.iambhvsh.haze.data.local.entity.LocalMediaEntity
import `in`.iambhvsh.haze.data.playback.StreamDataGuard
import `in`.iambhvsh.haze.data.remote.TmdbApi
import `in`.iambhvsh.haze.data.remote.model.AnimeDetailsDto
import `in`.iambhvsh.haze.data.remote.model.EpisodeDto
import `in`.iambhvsh.haze.data.remote.model.SubtitleDto
import `in`.iambhvsh.haze.data.repository.CustomListRepository
import `in`.iambhvsh.haze.data.repository.LocalMediaRepository
import `in`.iambhvsh.haze.data.repository.SkipTimesRepository
import `in`.iambhvsh.haze.data.settings.AppSettings
import `in`.iambhvsh.haze.data.settings.AppSettingsStore
import `in`.iambhvsh.haze.data.settings.CaptionStyleSettings
import `in`.iambhvsh.haze.data.settings.PlayerPreferences
import `in`.iambhvsh.haze.data.streaming.DeadStreamLinks
import `in`.iambhvsh.haze.data.streaming.StreamProbe
import `in`.iambhvsh.haze.data.subtitles.SavedSubtitleRepository
import `in`.iambhvsh.haze.data.subtitles.SubtitleFetcher
import `in`.iambhvsh.haze.domain.model.MediaIdentity
import `in`.iambhvsh.haze.domain.model.SkipSegment
import `in`.iambhvsh.haze.domain.model.VideoServer
import `in`.iambhvsh.haze.domain.model.WatchProgress
import `in`.iambhvsh.haze.domain.repository.*
import `in`.iambhvsh.haze.presentation.player.session.*
import io.github.ivorisnoob.smoothmotion.media3.SmoothMotion
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import javax.inject.Inject

@HiltViewModel
class PlayerViewModel @Inject constructor(
    internal val tmdbApi: TmdbApi,
    internal val subtitleRepository: SubtitleRepository,
    internal val animeRepository: AnimeRepository,
    internal val streamingRepository: StreamingRepository,
    internal val downloadRepository: DownloadRepository,
    internal val watchProgressRepository: WatchProgressRepository,
    internal val watchLaterRepository: WatchLaterRepository,
    internal val listRepository: CustomListRepository,
    private val sharedPreferences: SharedPreferences,
    private val playerPreferences: PlayerPreferences,
    private val json: Json,
    internal val playbackSession: PlaybackSession,
    private val appSettingsStore: AppSettingsStore,
    internal val skipTimesRepository: SkipTimesRepository,
    private val subtitleFetcher: SubtitleFetcher,
    internal val savedSubtitleRepository: SavedSubtitleRepository,
    internal val artworkPrefetcher: ArtworkPrefetcher,
    @ApplicationContext internal val context: Context,
    private val streamDataGuard: StreamDataGuard,
    internal val localMediaRepository: LocalMediaRepository,
    internal val streamProbe: StreamProbe,
    internal val deadLinks: DeadStreamLinks,
    internal val handoff: PlaybackHandoff
) : ViewModel() {
    suspend fun loadSubtitleText(url: String, headers: Map<String, String>, language: String?): String =
        subtitleFetcher.fetchText(url, headers, language)

    internal val _skipSegments = MutableStateFlow<List<SkipSegment>>(emptyList())
    val skipSegments: StateFlow<List<SkipSegment>> = _skipSegments.asStateFlow()

    val appSettings: StateFlow<AppSettings> = appSettingsStore.settings
    val player: ExoPlayer get() = playbackSession.player
    val nativeHdr = playbackSession.nativeHdr
    val playerGeneration: StateFlow<Int> = playbackSession.playerGeneration
    val connection: StateFlow<StreamConnection> = playbackSession.connection
    val smoothMotion: SmoothMotion? get() = playbackSession.smoothMotion

    fun setSmoothMotionEnabled(enabled: Boolean) = appSettingsStore.setSmoothMotionEnabled(enabled)
    fun setSmoothMotionMaxFps(maxFps: Int) = appSettingsStore.setSmoothMotionMaxFps(maxFps)
    fun setVolumeBoostPercent(percent: Int) = appSettingsStore.setVolumeBoostPercent(percent)
    fun applyRequestHeaders(headers: Map<String, String>, streamUrl: String) =
        playbackSession.setRequestHeaders(headers, streamUrl)

    val sleepTimer: StateFlow<SleepTimer?> = playbackSession.sleepTimer
    fun shouldWarnBeforeStreaming(): Boolean = streamDataGuard.shouldWarn()
    fun markDataWarningAnswered() = streamDataGuard.markAsked()
    fun capVideoHeight(height: Int) = playbackSession.setSessionHeightCap(height)
    fun setWarnBeforeMeteredStream(enabled: Boolean) = appSettingsStore.setWarnBeforeMeteredStream(enabled)
    fun setSleepTimer(timer: SleepTimer?) = playbackSession.setSleepTimer(timer)
    fun consumeEndedBySleepTimer(): Boolean = playbackSession.consumeEndedBySleepTimer()

    val castStatus: StateFlow<CastStatus> = playbackSession.castStatus
    val castError: StateFlow<CastError?> = playbackSession.castError
    val castLoading: StateFlow<Boolean> = playbackSession.castLoading
    val castSubtitles: StateFlow<CastSubtitles> = playbackSession.castSubtitles
    val castStreamOptions: StateFlow<CastStreamOptions> = playbackSession.castStreamOptions
    val castPlayer: Player? get() = playbackSession.castPlayer
    val castRouteSelector: MediaRouteSelector? get() = playbackSession.castRouteSelector

    fun stopCasting() = playbackSession.stopCasting()
    fun retryCast() = playbackSession.retryCast()
    fun setCastSubtitleCandidates(subtitles: List<SubtitleDto>, preferredLanguage: String?) =
        playbackSession.setSubtitleCandidates(subtitles, preferredLanguage)

    fun selectCastSubtitle(option: CastSubtitleOption?) = selectCastSubtitleImpl(option)

    fun selectCastQuality(height: Int) = playbackSession.selectCastQuality(height)

    fun selectCastAudio(option: CastAudioOption) = selectCastAudioImpl(option)

    internal val _mediaUri = MutableStateFlow<Pair<String, String?>?>(null)
    fun onMediaLoaded(mediaUri: String, downloadId: String?) {
        _mediaUri.value = mediaUri to downloadId
    }

    internal var adoptedServer: VideoServer? = null
    internal var userChosenServerId: String? = null
    internal var playbackStarted = false

    val captionSettings: StateFlow<CaptionStyleSettings> = playerPreferences.captionStyle
    val preferredAudioLanguage: StateFlow<String?> = playerPreferences.audioLanguage
    fun setPreferredAudioLanguage(language: String?) = playerPreferences.setAudioLanguage(language)

    val preferredSubtitleLanguage: StateFlow<String?> = playerPreferences.subtitleLanguage
    fun setPreferredSubtitleLanguage(language: String) = playerPreferences.setSubtitleLanguage(language)

    internal val _nextEpisodes = MutableStateFlow<List<EpisodeDto>>(emptyList())
    val nextEpisodes = _nextEpisodes.asStateFlow()

    internal val _seasonEpisodes = MutableStateFlow<List<EpisodeDto>>(emptyList())
    val seasonEpisodes: StateFlow<List<EpisodeDto>> = _seasonEpisodes.asStateFlow()

    internal val _title = MutableStateFlow<Pair<String, Int>?>(null)

    val episodeProgress: StateFlow<Map<Pair<Int, Int>, WatchProgress>> = buildEpisodeProgress()

    val isSaved: StateFlow<Boolean> = buildIsSaved()

    fun toggleSaved() = toggleSavedImpl()

    val lists: StateFlow<List<CustomListSummary>> = listRepository.summaries()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val memberOf: StateFlow<Set<Long>> = buildMemberOf()

    fun setInList(listId: Long, add: Boolean) = setInListImpl(listId, add)
    fun createListWithTitle(name: String) = createListWithTitleImpl(name)

    internal val _isLoadingEpisodes = MutableStateFlow(false)
    val isLoadingEpisodes = _isLoadingEpisodes.asStateFlow()

    internal val _onlineSubtitles = MutableStateFlow<List<SubtitleDto>>(emptyList())
    internal val _savedSubtitles = MutableStateFlow<Pair<List<SubtitleDto>, Set<String>>>(emptyList<SubtitleDto>() to emptySet())

    val remoteSubtitles: StateFlow<List<SubtitleDto>> = buildRemoteSubtitles()

    internal val _mediaDetails = MutableStateFlow<AnimeDetailsDto?>(null)
    val mediaDetails = _mediaDetails.asStateFlow()

    internal val _currentEpisode = MutableStateFlow<EpisodeDto?>(null)
    val currentEpisode = _currentEpisode.asStateFlow()

    internal val _serversState = MutableStateFlow<ServersState>(ServersState.Idle)
    val serversState: StateFlow<ServersState> = _serversState.asStateFlow()

    internal val _activeServer = MutableStateFlow<VideoServer?>(null)
    val activeServer: StateFlow<VideoServer?> = _activeServer.asStateFlow()

    internal val _playerEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val playerEvents = _playerEvents.asSharedFlow()

    internal val _startPositionMs = MutableStateFlow<Long?>(null)
    val startPositionMs: StateFlow<Long?> = _startPositionMs.asStateFlow()

    internal val _nextEpisode = MutableStateFlow<NextEpisodeTarget?>(null)
    val nextEpisode: StateFlow<NextEpisodeTarget?> = _nextEpisode.asStateFlow()

    internal val _mediaType = MutableStateFlow("tv")
    internal var currentSeason = 1
    internal var currentEpisodeNumber = 1
    internal var currentIdentity: MediaIdentity? = null
    internal var loadJob: Job? = null
    internal var resolutionJob: Job? = null
    internal val failedServerIds = linkedSetOf<String>()
    internal var automaticFailovers = 0
    internal var audioToKeep: VideoServer? = null
    internal var probedFirstPickId: String? = null
    internal var backupSourcesSearched = false
    internal var switchedFrom: VideoServer? = null

    val currentDownload: StateFlow<DownloadEntity?> = buildCurrentDownload()

    fun updateCaptionSettings(settings: CaptionStyleSettings) = playerPreferences.setCaptionStyle(settings)
    suspend fun getLocalMedia(id: Long): LocalMediaEntity? = localMediaRepository.getLocalMediaById(id)
    fun loadLocalMedia(id: Long) = loadLocalMediaImpl(id)
    suspend fun getPlaybackUri(downloadId: String): String? = downloadRepository.getPlaybackUri(downloadId)
    suspend fun getPlaybackMimeType(downloadId: String): String? = downloadRepository.getPlaybackMimeType(downloadId)
    fun removeDownload(downloadId: String) {
        viewModelScope.launch { downloadRepository.removeDownload(downloadId) }
    }
    fun downloadVideo(server: VideoServer) = startVideoDownload(server)

    init {
        handoff.screenOpened()
        observeNowPlaying()
    }

    fun loadSeasonDetails(
        mediaType: String,
        tmdbId: Int,
        seasonNumber: Int,
        currentEpisodeNumber: Int,
        resolveStreams: Boolean = true
    ) = loadSeasonDetailsImpl(mediaType, tmdbId, seasonNumber, currentEpisodeNumber, resolveStreams)

    suspend fun warmNextEpisode(mediaType: String, id: Int, season: Int, episode: Int, next: NextEpisodeTarget) =
        warmNextEpisodeImpl(mediaType, id, season, episode, next)

    fun selectServer(serverId: String) = selectServerImpl(serverId)

    fun lighterServer(): VideoServer? = lighterServerImpl()

    fun onPlaybackReady() = onPlaybackReadyImpl()

    fun onPlaybackError(error: PlaybackException? = null) = handlePlaybackError(error)

    fun retryResolution() = retryResolutionImpl()

    override fun onCleared() {
        super.onCleared()
        handoffOnCleared()
    }
}
