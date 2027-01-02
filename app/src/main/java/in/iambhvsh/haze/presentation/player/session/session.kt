package `in`.iambhvsh.haze.presentation.player.session

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.cast.RemoteCastPlayer
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.cache.Cache
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.mediarouter.media.MediaRouteSelector
import com.google.android.gms.cast.framework.CastContext
import dagger.hilt.android.qualifiers.ApplicationContext
import `in`.iambhvsh.haze.data.cast.CastMediaProxy
import `in`.iambhvsh.haze.data.cast.HlsSelection
import `in`.iambhvsh.haze.data.playback.DeviceDecoders
import `in`.iambhvsh.haze.data.playback.StreamDataGuard
import `in`.iambhvsh.haze.data.playback.VolumeBooster
import `in`.iambhvsh.haze.data.remote.model.SubtitleDto
import `in`.iambhvsh.haze.data.settings.AppSettingsStore
import `in`.iambhvsh.haze.data.streaming.DownloadRequestHeaderStore
import `in`.iambhvsh.haze.data.streaming.StreamCache
import `in`.iambhvsh.haze.domain.model.VideoServer
import `in`.iambhvsh.haze.domain.repository.WatchProgressRepository
import io.github.ivorisnoob.smoothmotion.media3.SmoothMotion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * App-wide playback session shared by the player screen, mini player, Cast receiver, and
 * [MediaSession] notification service. Watch progress is saved here across all surfaces.
 */
@OptIn(UnstableApi::class)
@Singleton
class PlaybackSession @Inject constructor(
    @ApplicationContext internal val context: Context,
    internal val cache: Cache,
    internal val watchProgressRepository: WatchProgressRepository,
    internal val castProxy: CastMediaProxy,
    internal val streamCache: StreamCache,
    internal val downloadHeaders: DownloadRequestHeaderStore,
    internal val deviceDecoders: DeviceDecoders,
    internal val streamDataGuard: StreamDataGuard,
    internal val appSettingsStore: AppSettingsStore
) {
    internal val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    internal var streamHasPlayed = false
    internal var reconnectAttempts = 0
    internal var reconnectJob: Job? = null
    internal val _connection = MutableStateFlow(StreamConnection.FINE)
    val connection: StateFlow<StreamConnection> = _connection.asStateFlow()

    @Volatile
    internal var requestHeaders: StreamRequestHeaders = StreamRequestHeaders.NONE

    internal val _nowPlaying = MutableStateFlow<NowPlaying?>(null)
    val nowPlaying: StateFlow<NowPlaying?> = _nowPlaying.asStateFlow()

    internal val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    internal val _playbackFailures = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val playbackFailures: SharedFlow<String> = _playbackFailures

    internal val _sleepTimer = MutableStateFlow<SleepTimer?>(null)
    val sleepTimer: StateFlow<SleepTimer?> = _sleepTimer.asStateFlow()
    internal var sleepJob: Job? = null
    internal var endedBySleepTimer = false

    internal var lastSavedPositionMs = -1L
    internal var completionRecordedFor: String? = null

    internal var localPlayer: ExoPlayer? = null
    internal var localPlayerCreated = false
    internal var shaderStageInstalled = false
    internal val supportsInterpolation by lazy { SmoothMotion.isSupported(context) }
    internal val _nativeHdr = MutableStateFlow(false)
    val nativeHdr = _nativeHdr.asStateFlow()

    internal val _playerGeneration = MutableStateFlow(0)
    val playerGeneration: StateFlow<Int> = _playerGeneration.asStateFlow()

    var smoothMotion: SmoothMotion? = null
        private set

    internal fun setSmoothMotion(value: SmoothMotion?) {
        smoothMotion = value
    }

    internal val volumeBooster = VolumeBooster()

    internal var castContext: CastContext? = null
    internal var castInitAttempted = false

    var castPlayer: RemoteCastPlayer? = null
        private set

    internal fun setCastPlayer(value: RemoteCastPlayer?) {
        castPlayer = value
    }

    internal var castConnected = false
    internal val _castStatus = MutableStateFlow(CastStatus())
    val castStatus: StateFlow<CastStatus> = _castStatus.asStateFlow()

    internal val _castError = MutableStateFlow<CastError?>(null)
    val castError: StateFlow<CastError?> = _castError.asStateFlow()

    internal val _castLoading = MutableStateFlow(false)
    val castLoading: StateFlow<Boolean> = _castLoading.asStateFlow()

    internal val _castSubtitles = MutableStateFlow(CastSubtitles())
    val castSubtitles: StateFlow<CastSubtitles> = _castSubtitles.asStateFlow()

    internal val _castStreamOptions = MutableStateFlow(CastStreamOptions())
    val castStreamOptions: StateFlow<CastStreamOptions> = _castStreamOptions.asStateFlow()

    internal var castSelection = HlsSelection()
    internal var castRequestedKey: String? = null
    internal var castRequestedUri: String? = null
    internal var castLoadJob: Job? = null
    internal var castTextStyleApplied = false
    internal var castLoadedTracks: Map<String, Long> = emptyMap()
    internal var subtitleCandidates: List<SubtitleDto> = emptyList()
    internal var preferredSubtitleLanguage: String? = null
    internal var lastCastPositionMs = 0L
    internal var lastCastDurationMs = 0L
    internal val castListener: Player.Listener = createCastListener()

    internal var mediaSessionInstance: MediaSession? = null
    internal var notificationServiceStarted = false

    init {
        startObservers()
    }

    val player: ExoPlayer
        get() = localPlayer ?: buildPlayer().also { built ->
            localPlayer = built
            localPlayerCreated = true
            mediaSessionInstance?.player = built
        }

    val mediaSession: MediaSession
        get() = getOrCreateMediaSession()

    val keepPlayingInBackground: Boolean
        get() = appSettingsStore.current.keepPlayingInBackground

    val activePlayer: Player
        get() = castPlayer?.takeIf { castConnected } ?: player

    val castRouteSelector: MediaRouteSelector?
        get() = runCatching { castContext?.mergedSelector }.getOrNull()

    val isRecoveringFromNetworkDrop: Boolean
        get() = reconnectJob?.isActive == true

    fun startPlaybackService() = startPlaybackServiceImpl()

    fun notificationServiceStopped() {
        notificationServiceStarted = false
    }

    fun applyNetworkConstraints() = applyNetworkConstraintsImpl()

    fun heightCap(): Int = heightCapImpl()

    fun setSessionHeightCap(height: Int) = setSessionHeightCapImpl(height)

    fun currentPositionMs(): Long = currentPositionMsImpl()

    fun setRequestHeaders(headers: Map<String, String>, streamUrl: String? = null) {
        requestHeaders = StreamRequestHeaders.of(headers, streamUrl)
    }

    fun playFromSearch(item: NowPlaying, server: VideoServer): Boolean = playFromSearchImpl(item, server)

    fun update(nowPlaying: NowPlaying) = updateImpl(nowPlaying)

    fun togglePlayback() = togglePlaybackImpl()

    fun setSleepTimer(timer: SleepTimer?) = setSleepTimerImpl(timer)

    fun consumeEndedBySleepTimer(): Boolean {
        val ended = endedBySleepTimer
        endedBySleepTimer = false
        return ended
    }

    fun stop(keepSleepTimer: Boolean = false) = stopImpl(keepSleepTimer)

    fun initCast() = initCastImpl()

    fun stopCasting() = stopCastingImpl()

    fun adjustCastVolume(up: Boolean): Boolean = adjustCastVolumeImpl(up)

    fun setSubtitleCandidates(candidates: List<SubtitleDto>, preferredLanguage: String?) =
        setSubtitleCandidatesImpl(candidates, preferredLanguage)

    fun selectCastSubtitle(id: String?) = selectCastSubtitleImpl(id)

    fun retryCast() = retryCastImpl()

    fun selectCastQuality(height: Int) = selectCastQualityImpl(height)

    fun selectCastAudio(id: String) = selectCastAudioImpl(id)

    internal fun cancelReconnect() {
        reconnectJob?.cancel()
        _connection.value = StreamConnection.FINE
    }
}
