package `in`.iambhvsh.haze.presentation.settings

import android.content.Context
import android.util.Log
import android.net.Uri
import androidx.annotation.OptIn
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.offline.DownloadManager
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.backup.LibraryBackup
import `in`.iambhvsh.haze.data.cache.AppCaches
import `in`.iambhvsh.haze.data.diagnostics.Diagnostics
import `in`.iambhvsh.haze.data.downloads.DownloadStorage
import `in`.iambhvsh.haze.data.downloads.SmartDownloads
import `in`.iambhvsh.haze.data.notifications.EpisodeAlarm
import `in`.iambhvsh.haze.data.playback.StreamDataGuard
import `in`.iambhvsh.haze.data.repository.HiddenTitlesRepository
import `in`.iambhvsh.haze.data.repository.ProfileRepository
import `in`.iambhvsh.haze.data.settings.*
import `in`.iambhvsh.haze.di.downloadRequirements
import `in`.iambhvsh.haze.domain.model.Profile
import `in`.iambhvsh.haze.domain.repository.ExtensionRepository
import `in`.iambhvsh.haze.domain.repository.WatchProgressRepository
import `in`.iambhvsh.haze.presentation.player.session.PlaybackSession
import io.github.ivorisnoob.smoothmotion.media3.SmoothMotion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@OptIn(UnstableApi::class)
@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val extensionRepository: ExtensionRepository,
    private val appSettingsStore: AppSettingsStore,
    private val downloadManager: DownloadManager,
    private val playbackSession: PlaybackSession,
    private val watchProgressRepository: WatchProgressRepository,
    private val hiddenTitlesRepository: HiddenTitlesRepository,
    private val libraryBackup: LibraryBackup,
    private val diagnostics: Diagnostics,
    private val smartDownloads: SmartDownloads,
    private val appCaches: AppCaches,
    val streamDataGuard: StreamDataGuard,
    private val playerPreferences: PlayerPreferences,
    private val downloadStorage: DownloadStorage,
    profileRepository: ProfileRepository
) : ViewModel() {

    /** Whose settings these are; null while that is loading. */
    val profile: StateFlow<Profile?> = profileRepository.activeProfile
    val captionStyle: StateFlow<CaptionStyleSettings> = playerPreferences.captionStyle
    val subtitleLanguage: StateFlow<String?> = playerPreferences.subtitleLanguage
    val audioLanguage: StateFlow<String?> = playerPreferences.audioLanguage
    val hasKidsLock: StateFlow<Boolean> = appSettingsStore.hasKidsLock
    val appSettings: StateFlow<AppSettings> = appSettingsStore.settings
    val isSmoothMotionSupported: Boolean = SmoothMotion.isSupported(context)

    data class StorageState(
        val volumes: List<DownloadStorage.Volume>,
        val currentRoot: String,
        val downloadsBytes: Long,
        val chosenMissing: Boolean
    )

    private val _storage = MutableStateFlow<StorageState?>(null)
    val storage: StateFlow<StorageState?> = _storage.asStateFlow()
    private val _storageMove = MutableStateFlow<Float?>(null)
    val storageMove: StateFlow<Float?> = _storageMove.asStateFlow()
    private val _cacheBytes = MutableStateFlow<Long?>(null)
    val cacheBytes: StateFlow<Long?> = _cacheBytes.asStateFlow()
    private val _crashCount = MutableStateFlow(0)
    val crashCount: StateFlow<Int> = _crashCount.asStateFlow()
    private val _isWorking = MutableStateFlow(false)
    val isWorking: StateFlow<Boolean> = _isWorking.asStateFlow()
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val state: StateFlow<SettingsUiState> = extensionRepository.catalog
        .map { catalog ->
            SettingsUiState(
                installedCount = catalog.installed.size,
                enabledCount = catalog.enabled.size,
                availableCount = catalog.extensions.size,
                updateCount = catalog.updatable.size,
                repoCount = catalog.repos.size,
                isSyncing = catalog.isSyncing
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    val hiddenTitleCount: StateFlow<Int> = hiddenTitlesRepository.count
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    init {
        refreshCacheSize()
        viewModelScope.launch { _crashCount.value = withContext(Dispatchers.IO) { diagnostics.crashCount } }
    }

    fun setCaptionStyle(style: CaptionStyleSettings) = playerPreferences.setCaptionStyle(style)
    fun setSubtitleLanguage(language: String?) = playerPreferences.setSubtitleLanguage(language)
    fun setAudioLanguage(language: String?) = playerPreferences.setAudioLanguage(language)
    fun setKidsLock(pin: String) {
        appSettingsStore.setKidsLock(pin)
        _messages.tryEmit(context.getString(R.string.st_kids_lock_set))
    }
    fun clearKidsLock() {
        appSettingsStore.clearKidsLock()
        _messages.tryEmit(context.getString(R.string.st_kids_lock_removed))
    }
    fun refreshStorage() { viewModelScope.launch { _storage.value = loadStorageState(downloadStorage) } }
    fun moveDownloads(volume: DownloadStorage.Volume) {
        if (_storageMove.value != null) return
        _storageMove.value = 0f
        viewModelScope.launch {
            downloadManager.pauseDownloads()
            val succeeded = try {
                downloadStorage.moveTo(volume) { copied, total -> _storageMove.value = if (total > 0) copied.toFloat() / total else 1f }
                true
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                false
            }
            if (succeeded) AppRestart.restart(context)
            else {
                downloadManager.resumeDownloads()
                _storageMove.value = null
                _messages.tryEmit(context.getString(R.string.st_storage_move_failed))
                refreshStorage()
            }
        }
    }

    fun exportBackup(uri: Uri) = runFileJob(context.getString(R.string.st_could_not_save_backup)) {
        openOutputStream(context, uri).use { libraryBackup.export(it) }
        context.getString(R.string.st_backed_up)
    }
    fun restoreBackup(uri: Uri) = runFileJob(context.getString(R.string.st_could_not_restore)) {
        val summary = openInputStream(context, uri).use { libraryBackup.restore(it) }
        withContext(Dispatchers.Main) { downloadManager.requirements = downloadRequirements(appSettingsStore.current) }
        formatRestoreSummary(context, summary)
    }
    fun exportDiagnostics(uri: Uri) = runFileJob(context.getString(R.string.st_diag_failed)) {
        openOutputStream(context, uri).use { diagnostics.export(it) }
        context.getString(R.string.st_diag_saved)
    }
    fun clearCrashReports() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { diagnostics.clearCrashes() }
            _crashCount.value = 0
            _messages.tryEmit(context.getString(R.string.st_crash_cleared))
        }
    }

    private fun runFileJob(failure: String, block: suspend () -> String) {
        if (_isWorking.value) return
        viewModelScope.launch {
            _isWorking.value = true
            val message = try {
                withContext(Dispatchers.IO) { block() }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                fileJobErrorMessage(context, error, failure)
            }
            _isWorking.value = false
            _messages.tryEmit(message)
        }
    }

    fun refresh() {
        viewModelScope.launch {
            try {
                extensionRepository.refresh(force = true)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Log.w("SettingsViewModel", "Failed to refresh extensions: ${error.message}")
            }
        }
    }
    fun setStartScreen(screen: StartScreen) = appSettingsStore.update { it.copy(startScreen = screen) }
    fun setHomeRowShown(key: String, shown: Boolean) = appSettingsStore.update {
        it.copy(hiddenHomeRows = if (shown) it.hiddenHomeRows - key else it.hiddenHomeRows + key)
    }
    fun moveHomeRow(key: String, delta: Int) = appSettingsStore.update { it.copy(homeRowOrder = HomeRows.move(it.homeRowOrder, key, delta)) }
    fun resetHomeRows() = appSettingsStore.update { it.copy(homeRowOrder = emptyList(), hiddenHomeRows = emptySet()) }
    fun setHaptics(enabled: Boolean) = appSettingsStore.update { it.copy(hapticsEnabled = enabled) }
    fun setPauseWatchHistory(paused: Boolean) = appSettingsStore.update { it.copy(pauseWatchHistory = paused) }
    fun setAutoDeleteWatched(mode: AutoDeleteWatched) = appSettingsStore.update { it.copy(autoDeleteWatched = mode) }
    fun setSourceSearchMode(mode: SourceSearchMode) = appSettingsStore.update { it.copy(sourceSearchMode = mode) }
    fun setVolumeBoostPercent(percent: Int) = appSettingsStore.setVolumeBoostPercent(percent)
    fun setThemeMode(mode: ThemeMode) = appSettingsStore.update { it.copy(themeMode = mode) }
    fun setTheme(mode: ThemeMode, amoled: Boolean) = appSettingsStore.update { it.copy(themeMode = mode, amoledBlack = amoled) }
    fun setAppLanguage(tag: String?) = appSettingsStore.setAppLanguage(tag)
    fun setEpisodeNotifications(enabled: Boolean) {
        appSettingsStore.setEpisodeNotifications(enabled)
        if (enabled) EpisodeAlarm.schedule(context) else EpisodeAlarm.cancel(context)
    }
    fun setDynamicColor(enabled: Boolean) = appSettingsStore.update { it.copy(dynamicColor = enabled) }
    fun setAccentColor(color: AccentColor) = appSettingsStore.update { it.copy(accentColor = color) }
    fun setAmoledBlack(enabled: Boolean) = appSettingsStore.update { it.copy(amoledBlack = enabled) }
    fun setIgnoreSafeAreas(enabled: Boolean) = appSettingsStore.update { it.copy(ignoreSafeAreas = enabled) }
    fun setFloatingNavBar(floating: Boolean) = appSettingsStore.update { it.copy(navBarStyle = if (floating) NavBarStyle.FLOATING else NavBarStyle.DOCKED) }
    fun setDnsProvider(provider: DnsProvider) = appSettingsStore.update { it.copy(dnsProvider = provider) }
    fun setSeekStep(seconds: Int) = appSettingsStore.update { it.copy(seekStepSeconds = seconds) }
    fun setDefaultSpeed(speed: Float) = appSettingsStore.update { it.copy(defaultSpeed = speed) }
    fun setAutoPlayNext(enabled: Boolean) = appSettingsStore.update { it.copy(autoPlayNext = enabled) }
    fun setShowSkipButton(enabled: Boolean) = appSettingsStore.update { it.copy(showSkipButton = enabled) }
    fun setDownloadMaxHeight(height: Int) = appSettingsStore.update { it.copy(downloadMaxHeight = height) }
    fun setStreamMaxHeight(height: Int) = appSettingsStore.setStreamMaxHeight(height)
    fun setPipLeftAction(action: PipAction) = appSettingsStore.update { it.copy(pipLeftAction = action) }
    fun setPipRightAction(action: PipAction) = appSettingsStore.update { it.copy(pipRightAction = action) }
    fun setSubtitleDownloadLanguages(languages: List<String>) = appSettingsStore.update { it.copy(subtitleDownloadLanguages = languages.distinct()) }
    fun setSubtitleDownloadFromSites(enabled: Boolean) = appSettingsStore.update { it.copy(subtitleDownloadFromSites = enabled) }
    fun setWifiOnlyDownloads(wifiOnly: Boolean) {
        appSettingsStore.update { it.copy(wifiOnlyDownloads = wifiOnly) }
        downloadManager.requirements = downloadRequirements(appSettingsStore.current)
    }
    fun setChargingOnlyDownloads(chargingOnly: Boolean) {
        appSettingsStore.update { it.copy(chargingOnlyDownloads = chargingOnly) }
        downloadManager.requirements = downloadRequirements(appSettingsStore.current)
    }
    fun setSmartDownloads(enabled: Boolean) {
        appSettingsStore.setSmartDownloads(enabled)
        if (enabled) smartDownloads.reconcileNow()
    }
    fun setSmartKeepAhead(count: Int) = appSettingsStore.setSmartKeepAhead(count)
    fun setKeepPlayingInBackground(enabled: Boolean) = appSettingsStore.setKeepPlayingInBackground(enabled)
    fun setSmoothMotionEnabled(enabled: Boolean) = appSettingsStore.setSmoothMotionEnabled(enabled)
    fun setSmoothMotionMaxFps(fps: Int) = appSettingsStore.setSmoothMotionMaxFps(fps)
    fun setTvReduceAnimations(enabled: Boolean) = appSettingsStore.setTvReduceAnimations(enabled)
    suspend fun pictureForLooks(): String? =
        watchProgressRepository.allProgress().first().sortedByDescending { it.updatedAt }.firstNotNullOfOrNull { it.stillPath ?: it.backdropPath }
    fun setVideoGestures(gestures: VideoGestureCustomization) = appSettingsStore.setVideoGestures(gestures)
    fun setWarnBeforeMeteredStream(enabled: Boolean) = appSettingsStore.setWarnBeforeMeteredStream(enabled)
    fun setMeteredMaxHeight(height: Int) = appSettingsStore.setMeteredMaxHeight(height)
    fun setCacheSize(size: CacheSize) = appSettingsStore.setCacheSize(size)
    fun setPreloadArtwork(enabled: Boolean) = appSettingsStore.setPreloadArtwork(enabled)
    fun clearCache() {
        viewModelScope.launch {
            appCaches.clearAll()
            refreshCacheSize()
            _messages.tryEmit(context.getString(R.string.st_cache_cleared_all))
        }
    }
    fun clearWatchHistory() {
        viewModelScope.launch {
            watchProgressRepository.clearAll()
            _messages.tryEmit(context.getString(R.string.st_history_cleared))
        }
    }
    fun unhideAllTitles() {
        viewModelScope.launch {
            hiddenTitlesRepository.unhideAll()
            _messages.tryEmit(context.getString(R.string.home_hidden_titles_back))
        }
    }
    private fun refreshCacheSize() { viewModelScope.launch { _cacheBytes.value = appCaches.sizeBytes() } }
}
