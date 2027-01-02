package `in`.iambhvsh.haze.data.settings

import android.content.SharedPreferences
import `in`.iambhvsh.haze.data.playback.VolumeBooster
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppSettingsStore @Inject constructor(
    private val prefs: SharedPreferences
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()
    val current: AppSettings get() = _settings.value

    private val _activeProfileId = MutableStateFlow(prefs.getLong(SettingsKeys.ACTIVE_PROFILE, SettingsKeys.DEFAULT_PROFILE_ID))
    val activeProfileId: StateFlow<Long> = _activeProfileId.asStateFlow()

    fun setActiveProfile(id: Long) {
        _activeProfileId.value = id
        prefs.edit().putLong(SettingsKeys.ACTIVE_PROFILE, id).apply()
    }

    fun update(transform: (AppSettings) -> AppSettings) {
        val updated = transform(_settings.value)
        _settings.value = updated
        prefs.edit()
            .putString(SettingsKeys.THEME, updated.themeMode.name)
            .putBoolean(SettingsKeys.DYNAMIC_COLOR, updated.dynamicColor)
            .putString(SettingsKeys.ACCENT_COLOR, updated.accentColor.name)
            .putBoolean(SettingsKeys.AMOLED_BLACK, updated.amoledBlack)
            .putBoolean(SettingsKeys.IGNORE_SAFE_AREAS, updated.ignoreSafeAreas)
            .putString(SettingsKeys.NAV_BAR_STYLE, updated.navBarStyle.name)
            .putString(SettingsKeys.DNS, updated.dnsProvider.name)
            .putBoolean(SettingsKeys.WIFI_ONLY, updated.wifiOnlyDownloads)
            .putInt(SettingsKeys.SEEK_STEP, updated.seekStepSeconds)
            .putFloat(SettingsKeys.DEFAULT_SPEED, updated.defaultSpeed)
            .putBoolean(SettingsKeys.AUTO_PLAY_NEXT, updated.autoPlayNext)
            .putBoolean(SettingsKeys.SHOW_SKIP_BUTTON, updated.showSkipButton)
            .putInt(SettingsKeys.DOWNLOAD_HEIGHT, updated.downloadMaxHeight)
            .putInt(SettingsKeys.STREAM_HEIGHT, updated.streamMaxHeight)
            .putString(SettingsKeys.PIP_LEFT, updated.pipLeftAction.name)
            .putString(SettingsKeys.PIP_RIGHT, updated.pipRightAction.name)
            .putString(SettingsKeys.SUBTITLE_LANGUAGES, updated.subtitleDownloadLanguages.joinToString(","))
            .putBoolean(SettingsKeys.SUBTITLE_FROM_SITES, updated.subtitleDownloadFromSites)
            .putString(SettingsKeys.SOURCE_SEARCH_MODE, updated.sourceSearchMode.name)
            .putString(SettingsKeys.APP_LANGUAGE, updated.appLanguage)
            .putBoolean(SettingsKeys.EPISODE_NOTIFICATIONS, updated.episodeNotifications)
            .putBoolean(SettingsKeys.SMART_DOWNLOADS, updated.smartDownloads)
            .putInt(SettingsKeys.SMART_AHEAD, updated.smartKeepAhead)
            .putBoolean(SettingsKeys.BACKGROUND_PLAYBACK, updated.keepPlayingInBackground)
            .putBoolean(SettingsKeys.WARN_METERED, updated.warnBeforeMeteredStream)
            .putInt(SettingsKeys.METERED_HEIGHT, updated.meteredMaxHeight)
            .putBoolean(SettingsKeys.SMOOTH_MOTION_ENABLED, updated.smoothMotionEnabled)
            .putInt(SettingsKeys.SMOOTH_MOTION_MAX_FPS, updated.smoothMotionMaxFps)
            .putBoolean(SettingsKeys.TV_REDUCE_ANIMATIONS, updated.tvReduceAnimations)
            .putInt(SettingsKeys.VOLUME_BOOST, updated.volumeBoostPercent)
            .putString(SettingsKeys.CACHE_SIZE, updated.cacheSize.name)
            .putBoolean(SettingsKeys.PRELOAD_ARTWORK, updated.preloadArtwork)
            .putString(SettingsKeys.VIDEO_GESTURES, json.encodeToString(updated.videoGestures))
            .putBoolean(SettingsKeys.HAPTICS, updated.hapticsEnabled)
            .putBoolean(SettingsKeys.PAUSE_HISTORY, updated.pauseWatchHistory)
            .putString(SettingsKeys.START_SCREEN, updated.startScreen.name)
            .putString(SettingsKeys.HOME_ROW_ORDER, updated.homeRowOrder.joinToString(","))
            .putString(SettingsKeys.HIDDEN_HOME_ROWS, updated.hiddenHomeRows.joinToString(","))
            .putBoolean(SettingsKeys.CHARGING_ONLY, updated.chargingOnlyDownloads)
            .putString(SettingsKeys.AUTO_DELETE_WATCHED, updated.autoDeleteWatched.name)
            .apply()
    }

    private fun load(): AppSettings {
        val d = AppSettings()
        return AppSettings(
            themeMode = enumOrDefault(prefs.getString(SettingsKeys.THEME, null), d.themeMode),
            dynamicColor = prefs.getBoolean(SettingsKeys.DYNAMIC_COLOR, d.dynamicColor),
            accentColor = enumOrDefault(prefs.getString(SettingsKeys.ACCENT_COLOR, null), d.accentColor),
            amoledBlack = prefs.getBoolean(SettingsKeys.AMOLED_BLACK, d.amoledBlack),
            ignoreSafeAreas = prefs.getBoolean(SettingsKeys.IGNORE_SAFE_AREAS, d.ignoreSafeAreas),
            navBarStyle = enumOrDefault(prefs.getString(SettingsKeys.NAV_BAR_STYLE, null), d.navBarStyle),
            dnsProvider = enumOrDefault(prefs.getString(SettingsKeys.DNS, null), d.dnsProvider),
            wifiOnlyDownloads = prefs.getBoolean(SettingsKeys.WIFI_ONLY, d.wifiOnlyDownloads),
            seekStepSeconds = prefs.getInt(SettingsKeys.SEEK_STEP, d.seekStepSeconds).takeIf { it in AppSettings.SEEK_STEPS } ?: d.seekStepSeconds,
            defaultSpeed = prefs.getFloat(SettingsKeys.DEFAULT_SPEED, d.defaultSpeed).takeIf { it in AppSettings.DEFAULT_SPEEDS } ?: d.defaultSpeed,
            autoPlayNext = prefs.getBoolean(SettingsKeys.AUTO_PLAY_NEXT, d.autoPlayNext),
            showSkipButton = prefs.getBoolean(SettingsKeys.SHOW_SKIP_BUTTON, d.showSkipButton),
            downloadMaxHeight = prefs.getInt(SettingsKeys.DOWNLOAD_HEIGHT, d.downloadMaxHeight).takeIf { it in AppSettings.DOWNLOAD_HEIGHTS } ?: d.downloadMaxHeight,
            streamMaxHeight = prefs.getInt(SettingsKeys.STREAM_HEIGHT, d.streamMaxHeight).takeIf { it in AppSettings.STREAM_CAPS } ?: d.streamMaxHeight,
            pipLeftAction = enumOrDefault(prefs.getString(SettingsKeys.PIP_LEFT, null), d.pipLeftAction),
            pipRightAction = enumOrDefault(prefs.getString(SettingsKeys.PIP_RIGHT, null), d.pipRightAction),
            subtitleDownloadLanguages = prefs.getString(SettingsKeys.SUBTITLE_LANGUAGES, null)?.let(SettingsKeys::parseCsv) ?: d.subtitleDownloadLanguages,
            subtitleDownloadFromSites = prefs.getBoolean(SettingsKeys.SUBTITLE_FROM_SITES, d.subtitleDownloadFromSites),
            sourceSearchMode = enumOrDefault(prefs.getString(SettingsKeys.SOURCE_SEARCH_MODE, null), d.sourceSearchMode),
            appLanguage = prefs.getString(SettingsKeys.APP_LANGUAGE, null),
            episodeNotifications = prefs.getBoolean(SettingsKeys.EPISODE_NOTIFICATIONS, d.episodeNotifications),
            smartDownloads = prefs.getBoolean(SettingsKeys.SMART_DOWNLOADS, d.smartDownloads),
            smartKeepAhead = prefs.getInt(SettingsKeys.SMART_AHEAD, d.smartKeepAhead).takeIf { it in AppSettings.SMART_AHEAD_OPTIONS } ?: d.smartKeepAhead,
            keepPlayingInBackground = prefs.getBoolean(SettingsKeys.BACKGROUND_PLAYBACK, d.keepPlayingInBackground),
            warnBeforeMeteredStream = prefs.getBoolean(SettingsKeys.WARN_METERED, d.warnBeforeMeteredStream),
            meteredMaxHeight = prefs.getInt(SettingsKeys.METERED_HEIGHT, d.meteredMaxHeight).takeIf { it in AppSettings.METERED_CAPS } ?: d.meteredMaxHeight,
            smoothMotionEnabled = prefs.getBoolean(SettingsKeys.SMOOTH_MOTION_ENABLED, d.smoothMotionEnabled),
            smoothMotionMaxFps = prefs.getInt(SettingsKeys.SMOOTH_MOTION_MAX_FPS, d.smoothMotionMaxFps).takeIf { it in AppSettings.SMOOTH_MOTION_FPS_OPTIONS } ?: d.smoothMotionMaxFps,
            tvReduceAnimations = prefs.getBoolean(SettingsKeys.TV_REDUCE_ANIMATIONS, d.tvReduceAnimations),
            volumeBoostPercent = prefs.getInt(SettingsKeys.VOLUME_BOOST, d.volumeBoostPercent).coerceIn(VolumeBooster.MIN_PERCENT, VolumeBooster.MAX_PERCENT),
            cacheSize = enumOrDefault(prefs.getString(SettingsKeys.CACHE_SIZE, null), d.cacheSize),
            preloadArtwork = prefs.getBoolean(SettingsKeys.PRELOAD_ARTWORK, d.preloadArtwork),
            videoGestures = jsonOrDefault(prefs.getString(SettingsKeys.VIDEO_GESTURES, null), d.videoGestures),
            hapticsEnabled = prefs.getBoolean(SettingsKeys.HAPTICS, d.hapticsEnabled),
            pauseWatchHistory = prefs.getBoolean(SettingsKeys.PAUSE_HISTORY, d.pauseWatchHistory),
            startScreen = enumOrDefault(prefs.getString(SettingsKeys.START_SCREEN, null), d.startScreen),
            homeRowOrder = prefs.getString(SettingsKeys.HOME_ROW_ORDER, null)?.let(SettingsKeys::parseCsv) ?: d.homeRowOrder,
            hiddenHomeRows = prefs.getString(SettingsKeys.HIDDEN_HOME_ROWS, null)?.let(SettingsKeys::parseCsv)?.toSet() ?: d.hiddenHomeRows,
            chargingOnlyDownloads = prefs.getBoolean(SettingsKeys.CHARGING_ONLY, d.chargingOnlyDownloads),
            autoDeleteWatched = enumOrDefault(prefs.getString(SettingsKeys.AUTO_DELETE_WATCHED, null), d.autoDeleteWatched)
        )
    }

    private inline fun <reified T> jsonOrDefault(stored: String?, default: T): T =
        stored?.let { runCatching { json.decodeFromString<T>(it) }.getOrNull() } ?: default

    private inline fun <reified T : Enum<T>> enumOrDefault(name: String?, default: T): T =
        name?.let { value -> enumValues<T>().firstOrNull { it.name == value } } ?: default

    fun setCacheSize(size: CacheSize) = update { it.copy(cacheSize = size) }
    fun setPreloadArtwork(enabled: Boolean) = update { it.copy(preloadArtwork = enabled) }
    fun setAppLanguage(tag: String?) = update { it.copy(appLanguage = tag) }
    fun setEpisodeNotifications(enabled: Boolean) = update { it.copy(episodeNotifications = enabled) }
    fun setSmartDownloads(enabled: Boolean) = update { it.copy(smartDownloads = enabled) }
    fun setSmartKeepAhead(count: Int) = update { it.copy(smartKeepAhead = count.takeIf { value -> value in AppSettings.SMART_AHEAD_OPTIONS } ?: AppSettings().smartKeepAhead) }
    fun setKeepPlayingInBackground(enabled: Boolean) = update { it.copy(keepPlayingInBackground = enabled) }
    fun setWarnBeforeMeteredStream(enabled: Boolean) = update { it.copy(warnBeforeMeteredStream = enabled) }
    fun setMeteredMaxHeight(height: Int) = update { it.copy(meteredMaxHeight = height.takeIf { value -> value in AppSettings.METERED_CAPS } ?: 0) }
    fun setStreamMaxHeight(height: Int) = update { it.copy(streamMaxHeight = height.takeIf { value -> value in AppSettings.STREAM_CAPS } ?: 1080) }
    fun setSmoothMotionEnabled(enabled: Boolean) = update { it.copy(smoothMotionEnabled = enabled) }
    fun setSmoothMotionMaxFps(fps: Int) = update { it.copy(smoothMotionMaxFps = fps.takeIf { value -> value in AppSettings.SMOOTH_MOTION_FPS_OPTIONS } ?: 120) }
    fun setTvReduceAnimations(enabled: Boolean) = update { it.copy(tvReduceAnimations = enabled) }
    fun setVolumeBoostPercent(percent: Int) = update { it.copy(volumeBoostPercent = percent.coerceIn(VolumeBooster.MIN_PERCENT, VolumeBooster.MAX_PERCENT)) }
    fun setVideoGestures(settings: VideoGestureCustomization) = update { it.copy(videoGestures = settings) }

    private val _hasKidsLock = MutableStateFlow(prefs.getString(SettingsKeys.KIDS_LOCK_HASH, null) != null)
    val hasKidsLock: StateFlow<Boolean> = _hasKidsLock.asStateFlow()

    fun setKidsLock(pin: String) {
        require(ProfilePin.isValidPin(pin))
        val salt = ProfilePin.generateSalt()
        prefs.edit().putString(SettingsKeys.KIDS_LOCK_SALT, salt).putString(SettingsKeys.KIDS_LOCK_HASH, ProfilePin.hash(pin, salt)).apply()
        _hasKidsLock.value = true
    }

    fun clearKidsLock() {
        prefs.edit().remove(SettingsKeys.KIDS_LOCK_HASH).remove(SettingsKeys.KIDS_LOCK_SALT).apply()
        _hasKidsLock.value = false
    }

    fun verifyKidsLock(pin: String): Boolean {
        val hash = prefs.getString(SettingsKeys.KIDS_LOCK_HASH, null) ?: return true
        val salt = prefs.getString(SettingsKeys.KIDS_LOCK_SALT, null) ?: return false
        return ProfilePin.verify(pin, hash, salt)
    }

    fun pinAttempts(profileId: Long): Int = prefs.getInt("pin_attempts_$profileId", 0)
    fun setPinAttempts(profileId: Long, attempts: Int) = prefs.edit().putInt("pin_attempts_$profileId", attempts).apply()
    fun pinLockoutUntil(profileId: Long): Long = prefs.getLong("pin_lockout_$profileId", 0L)
    fun setPinLockout(profileId: Long, untilMs: Long) = prefs.edit().putLong("pin_lockout_$profileId", untilMs).apply()
    fun clearPinLockout(profileId: Long) = prefs.edit().remove("pin_attempts_$profileId").remove("pin_lockout_$profileId").apply()
}
