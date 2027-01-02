package `in`.iambhvsh.haze.data.backup

import `in`.iambhvsh.haze.data.local.entity.CustomListItemEntity
import `in`.iambhvsh.haze.data.local.entity.HiddenTitleEntity
import `in`.iambhvsh.haze.data.local.entity.WatchLaterEntity
import `in`.iambhvsh.haze.data.local.entity.WatchProgressEntity
import `in`.iambhvsh.haze.data.repository.ProfileRepository
import `in`.iambhvsh.haze.data.settings.AppSettings
import `in`.iambhvsh.haze.data.settings.DnsProvider
import `in`.iambhvsh.haze.data.settings.NavBarStyle
import `in`.iambhvsh.haze.data.settings.PipAction
import `in`.iambhvsh.haze.data.settings.SourceSearchMode
import `in`.iambhvsh.haze.data.settings.ThemeMode
import kotlinx.serialization.Serializable

@Serializable
internal data class BackupFile(
    val app: String = LibraryBackup.APP_ID,
    val version: Int = LibraryBackup.VERSION,
    val exportedAt: Long = 0L,
    val profiles: List<BackupProfile> = emptyList(),
    // Version 1: one library, no profiles.
    val watchLater: List<BackupWatchLater> = emptyList(),
    val progress: List<BackupProgress> = emptyList(),
    val hidden: List<BackupHidden> = emptyList(),
    val lists: List<BackupList> = emptyList(),
    val settings: BackupSettings? = null
)

@Serializable
internal data class BackupProfile(
    val name: String,
    val avatar: String = ProfileRepository.DEFAULT_AVATAR,
    val isKids: Boolean = false,
    val library: BackupLibrary = BackupLibrary()
)

@Serializable
internal data class BackupLibrary(
    val watchLater: List<BackupWatchLater> = emptyList(),
    val progress: List<BackupProgress> = emptyList(),
    val hidden: List<BackupHidden> = emptyList(),
    val lists: List<BackupList> = emptyList()
) {
    fun isEmpty() = watchLater.isEmpty() && progress.isEmpty() && hidden.isEmpty() && lists.isEmpty()
}

@Serializable
internal data class BackupList(
    val name: String,
    val createdAt: Long = 0L,
    val items: List<BackupListItem> = emptyList()
)

@Serializable
internal data class BackupListItem(
    val tmdbId: Int,
    val mediaType: String,
    val title: String,
    val posterPath: String? = null,
    val voteAverage: Double = 0.0,
    val addedAt: Long = 0L
) {
    fun toEntity(listId: Long) = CustomListItemEntity(listId, tmdbId, mediaType, title, posterPath, voteAverage, addedAt)
}

internal fun CustomListItemEntity.toBackup() = BackupListItem(tmdbId, mediaType, title, posterPath, voteAverage, addedAt)

@Serializable
internal data class BackupWatchLater(
    val id: Int,
    val title: String,
    val posterPath: String? = null,
    val mediaType: String,
    val voteAverage: Double = 0.0,
    val dateAdded: Long = 0L
) {
    fun toEntity(profileId: Long) = WatchLaterEntity(id, title, posterPath, mediaType, voteAverage, dateAdded, profileId)
}

internal fun WatchLaterEntity.toBackup() = BackupWatchLater(id, title, posterPath, mediaType, voteAverage, dateAdded)

@Serializable
internal data class BackupProgress(
    val id: String,
    val tmdbId: Int,
    val mediaType: String,
    val season: Int,
    val episode: Int,
    val title: String,
    val episodeTitle: String? = null,
    val posterPath: String? = null,
    val backdropPath: String? = null,
    val stillPath: String? = null,
    val positionMs: Long,
    val durationMs: Long,
    val completed: Boolean,
    val updatedAt: Long
) {
    fun toEntity(profileId: Long) = WatchProgressEntity(
        id, tmdbId, mediaType, season, episode, title, episodeTitle, posterPath, backdropPath,
        stillPath, positionMs, durationMs, completed, updatedAt, profileId
    )
}

internal fun WatchProgressEntity.toBackup() = BackupProgress(
    id, tmdbId, mediaType, season, episode, title, episodeTitle, posterPath, backdropPath,
    stillPath, positionMs, durationMs, completed, updatedAt
)

@Serializable
internal data class BackupHidden(val tmdbId: Int, val mediaType: String, val title: String, val hiddenAt: Long = 0L) {
    fun toEntity(profileId: Long) = HiddenTitleEntity(tmdbId, mediaType, title, hiddenAt, profileId)
}

internal fun HiddenTitleEntity.toBackup() = BackupHidden(tmdbId, mediaType, title, hiddenAt)

/** Settings by name, so a backup survives new options being added or old ones renamed. */
@Serializable
internal data class BackupSettings(
    val themeMode: String? = null,
    val dynamicColor: Boolean? = null,
    val amoledBlack: Boolean? = null,
    val navBarStyle: String? = null,
    val dnsProvider: String? = null,
    val wifiOnlyDownloads: Boolean? = null,
    val seekStepSeconds: Int? = null,
    val defaultSpeed: Float? = null,
    val autoPlayNext: Boolean? = null,
    val showSkipButton: Boolean? = null,
    val downloadMaxHeight: Int? = null,
    val pipLeftAction: String? = null,
    val pipRightAction: String? = null,
    val subtitleDownloadLanguages: List<String>? = null,
    val subtitleDownloadFromSites: Boolean? = null,
    val sourceSearchMode: String? = null,
    val appLanguage: String? = null,
    val episodeNotifications: Boolean? = null,
    val smartDownloads: Boolean? = null,
    val smartKeepAhead: Int? = null
) {
    fun applyTo(current: AppSettings) = current.copy(
        themeMode = ThemeMode.entries.firstOrNull { it.name == themeMode } ?: current.themeMode,
        dynamicColor = dynamicColor ?: current.dynamicColor,
        amoledBlack = amoledBlack ?: current.amoledBlack,
        navBarStyle = NavBarStyle.entries.firstOrNull { it.name == navBarStyle } ?: current.navBarStyle,
        dnsProvider = DnsProvider.entries.firstOrNull { it.name == dnsProvider } ?: current.dnsProvider,
        wifiOnlyDownloads = wifiOnlyDownloads ?: current.wifiOnlyDownloads,
        seekStepSeconds = seekStepSeconds?.takeIf { it in AppSettings.SEEK_STEPS } ?: current.seekStepSeconds,
        defaultSpeed = defaultSpeed?.takeIf { it in AppSettings.DEFAULT_SPEEDS } ?: current.defaultSpeed,
        autoPlayNext = autoPlayNext ?: current.autoPlayNext,
        showSkipButton = showSkipButton ?: current.showSkipButton,
        downloadMaxHeight = downloadMaxHeight?.takeIf { it in AppSettings.DOWNLOAD_HEIGHTS } ?: current.downloadMaxHeight,
        pipLeftAction = PipAction.entries.firstOrNull { it.name == pipLeftAction } ?: current.pipLeftAction,
        pipRightAction = PipAction.entries.firstOrNull { it.name == pipRightAction } ?: current.pipRightAction,
        subtitleDownloadLanguages = subtitleDownloadLanguages?.filter { it.isNotBlank() }?.distinct() ?: current.subtitleDownloadLanguages,
        subtitleDownloadFromSites = subtitleDownloadFromSites ?: current.subtitleDownloadFromSites,
        sourceSearchMode = SourceSearchMode.entries.firstOrNull { it.name == sourceSearchMode } ?: current.sourceSearchMode,
        appLanguage = appLanguage ?: current.appLanguage,
        episodeNotifications = episodeNotifications ?: current.episodeNotifications,
        smartDownloads = smartDownloads ?: current.smartDownloads,
        smartKeepAhead = smartKeepAhead?.takeIf { it in AppSettings.SMART_AHEAD_OPTIONS } ?: current.smartKeepAhead
    )
}

internal fun AppSettings.toBackup() = BackupSettings(
    themeMode = themeMode.name,
    dynamicColor = dynamicColor,
    amoledBlack = amoledBlack,
    navBarStyle = navBarStyle.name,
    dnsProvider = dnsProvider.name,
    wifiOnlyDownloads = wifiOnlyDownloads,
    seekStepSeconds = seekStepSeconds,
    defaultSpeed = defaultSpeed,
    autoPlayNext = autoPlayNext,
    showSkipButton = showSkipButton,
    downloadMaxHeight = downloadMaxHeight,
    pipLeftAction = pipLeftAction.name,
    pipRightAction = pipRightAction.name,
    subtitleDownloadLanguages = subtitleDownloadLanguages,
    subtitleDownloadFromSites = subtitleDownloadFromSites,
    sourceSearchMode = sourceSearchMode.name,
    appLanguage = appLanguage,
    episodeNotifications = episodeNotifications,
    smartDownloads = smartDownloads,
    smartKeepAhead = smartKeepAhead
)
