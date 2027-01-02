package `in`.iambhvsh.haze.presentation.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.media3.common.util.UnstableApi
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.remote.model.AnimeDetailsDto
import `in`.iambhvsh.haze.data.remote.model.EpisodeDto
import `in`.iambhvsh.haze.data.remote.model.SubtitleDto
import `in`.iambhvsh.haze.data.settings.AppSettings
import `in`.iambhvsh.haze.domain.model.SkipSegment
import `in`.iambhvsh.haze.domain.model.VideoServer
import `in`.iambhvsh.haze.domain.model.WatchProgress
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import `in`.iambhvsh.haze.presentation.player.components.CastPlaybackView
import `in`.iambhvsh.haze.presentation.player.components.ExoPlayerView
import `in`.iambhvsh.haze.presentation.player.components.SourcesPageActions
import `in`.iambhvsh.haze.presentation.player.session.CastError
import `in`.iambhvsh.haze.presentation.player.session.CastStatus
import `in`.iambhvsh.haze.presentation.player.session.CastStreamOptions
import `in`.iambhvsh.haze.presentation.player.session.CastSubtitles
import `in`.iambhvsh.haze.presentation.player.session.SleepTimer
import `in`.iambhvsh.haze.presentation.player.session.StreamConnection

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
internal fun PlayerVideoContent(
    videoUrl: String?,
    mediaType: String,
    season: Int,
    episode: Int,
    localMediaId: Long?,
    downloadId: String?,
    downloadMimeType: String?,
    isLocalOrDownloaded: Boolean,
    isResolvingLocalUri: Boolean,
    isCasting: Boolean,
    tvControls: Boolean,
    isFullscreen: Boolean,
    isRotationLocked: Boolean,
    isInPictureInPicture: Boolean,
    nativeHdr: Boolean,
    playerGeneration: Int,
    playerTitle: String,
    playerSubtitle: String,
    mediaDetails: AnimeDetailsDto?,
    currentEpisode: EpisodeDto?,
    seasonEpisodes: List<EpisodeDto>,
    episodeProgress: Map<Pair<Int, Int>, WatchProgress>,
    serversState: ServersState,
    activeServer: VideoServer?,
    lighterServer: VideoServer?,
    allSubtitles: List<SubtitleDto>,
    preferredSubtitleLanguage: String?,
    preferredAudioLanguage: String?,
    skipSegments: List<SkipSegment>,
    showUpNext: Boolean,
    hasNextEpisode: Boolean,
    resumePositionMs: Long,
    resumedFromMs: Long?,
    sessionPlaybackSpeed: Float,
    sleepTimer: SleepTimer?,
    connection: StreamConnection,
    appSettings: AppSettings,
    captionSettings: `in`.iambhvsh.haze.data.settings.CaptionStyleSettings,
    castStatus: CastStatus,
    castError: CastError?,
    castLoading: Boolean,
    castSubtitles: CastSubtitles,
    castStreamOptions: CastStreamOptions,
    sourceActions: SourcesPageActions,
    viewModel: PlayerViewModel,
    enterFullscreen: () -> Unit,
    exitFullscreen: () -> Unit,
    toggleRotationLock: () -> Unit,
    onBackClick: () -> Unit,
    onEpisodeClick: (season: Int, episode: Int) -> Unit,
    onNextClick: (() -> Unit)?,
    onShowServerPicker: () -> Unit,
    onShowCastSheet: () -> Unit,
    onShowUpNext: (Boolean) -> Unit,
    onPositionChanged: (Long) -> Unit,
    onPlaybackSpeedChanged: (Float) -> Unit,
    onIsPlayingChanged: (Boolean) -> Unit,
    onPlayFromStart: () -> Unit,
    enterPictureInPicture: (() -> Unit)?
) {
    val videoFade = ExpressiveMotion.finiteEffectsSpec()
    AnimatedContent(
        targetState = videoUrl != null,
        transitionSpec = { fadeIn(videoFade) togetherWith fadeOut(videoFade) },
        label = "PlayerState"
    ) { hasUrl ->
        val currentUrl = videoUrl
        if (hasUrl && currentUrl != null && isCasting) {
            CastPlaybackView(
                castPlayer = viewModel.castPlayer ?: return@AnimatedContent,
                deviceName = castStatus.deviceName.orEmpty(),
                artworkUrl = (currentEpisode?.stillPath ?: mediaDetails?.backdropPath)?.let { "https://image.tmdb.org/t/p/w1280$it" },
                isLoading = castLoading,
                error = castError,
                subtitles = castSubtitles,
                streamOptions = castStreamOptions,
                seekStepSeconds = appSettings.seekStepSeconds,
                onSelectSubtitle = viewModel::selectCastSubtitle,
                onSelectQuality = viewModel::selectCastQuality,
                onSelectAudio = viewModel::selectCastAudio,
                onRetry = viewModel::retryCast,
                onChooseSource = onShowServerPicker.takeIf { !isLocalOrDownloaded },
                onNextClick = onNextClick,
                onBackClick = onBackClick,
                onCastClick = onShowCastSheet.takeIf { !tvControls },
                onPlaybackEnded = {
                    val stoppedBySleepTimer = viewModel.consumeEndedBySleepTimer()
                    onShowUpNext(hasNextEpisode && appSettings.autoPlayNext && !stoppedBySleepTimer)
                },
                onPlaybackReady = viewModel::onPlaybackReady,
                modifier = Modifier.fillMaxSize()
            )
        } else if (hasUrl && currentUrl != null) {
            val localPlayer = remember(viewModel, playerGeneration) { viewModel.player }
            key(currentUrl) {
                ExoPlayerView(
                    videoUrl = currentUrl,
                    title = playerTitle,
                    subtitle = playerSubtitle,
                    requestHeaders = activeServer?.headers.orEmpty(),
                    exoPlayer = localPlayer,
                    smoothMotion = viewModel.smoothMotion,
                    applyRequestHeaders = viewModel::applyRequestHeaders,
                    isFullscreen = isFullscreen,
                    onFullscreenToggle = { if (isFullscreen) exitFullscreen() else enterFullscreen() },
                    onBackClick = { if (isFullscreen) exitFullscreen() else onBackClick() },
                    modifier = Modifier.fillMaxSize(),
                    remoteSubtitles = allSubtitles,
                    sourceLabel = when {
                        localMediaId != null -> stringResource(R.string.local_file)
                        downloadId != null -> stringResource(R.string.dl_offline_copy)
                        else -> activeServer?.name
                    },
                    sourceSummary = when {
                        localMediaId != null || downloadId != null -> stringResource(R.string.dl_stored_device)
                        else -> activeServer?.sourceDetails(LocalContext.current)
                    },
                    serversState = serversState,
                    canChangeSource = !isLocalOrDownloaded,
                    initialPositionMs = resumePositionMs,
                    onPositionChanged = onPositionChanged,
                    onPlaybackEnded = {
                        val stoppedBySleepTimer = viewModel.consumeEndedBySleepTimer()
                        onShowUpNext(hasNextEpisode && appSettings.autoPlayNext && !stoppedBySleepTimer)
                    },
                    isRotationLocked = isRotationLocked,
                    onRotationLockToggle = toggleRotationLock,
                    sleepTimer = sleepTimer,
                    onSleepTimerChange = viewModel::setSleepTimer,
                    seekStepSeconds = appSettings.seekStepSeconds,
                    preferredSubtitleLanguage = preferredSubtitleLanguage,
                    onSubtitleLanguageChosen = viewModel::setPreferredSubtitleLanguage,
                    skipSegments = activeServer?.skipSegments?.takeIf { it.isNotEmpty() } ?: skipSegments,
                    showSkipButton = appSettings.showSkipButton,
                    upNextVisible = showUpNext && hasNextEpisode,
                    episodes = if (mediaType == "movie") emptyList() else seasonEpisodes,
                    currentEpisodeNumber = episode,
                    episodeProgress = episodeProgress,
                    onEpisodeSelected = { picked -> onEpisodeClick(picked.seasonNumber, picked.episodeNumber) },
                    onIsPlayingChanged = onIsPlayingChanged,
                    isInPictureInPicture = isInPictureInPicture,
                    nativeHdr = nativeHdr,
                    initialPlaybackSpeed = sessionPlaybackSpeed,
                    onPlaybackSpeedChanged = onPlaybackSpeedChanged,
                    sourceActions = sourceActions,
                    onNextClick = onNextClick,
                    captionSettings = captionSettings,
                    originalLanguage = mediaDetails?.originalLanguage,
                    preferredAudioLanguage = preferredAudioLanguage,
                    onAudioLanguageChosen = viewModel::setPreferredAudioLanguage,
                    onCaptionSettingsChange = viewModel::updateCaptionSettings,
                    onPlaybackError = { error ->
                        if (!isLocalOrDownloaded) {
                            viewModel.onPlaybackError(error)
                            if (viewModel.activeServer.value == null) onShowServerPicker()
                        }
                    },
                    onPlaybackReady = viewModel::onPlaybackReady,
                    connection = connection,
                    lighterSourceQuality = lighterServer?.quality?.label,
                    onUseLighterSource = { lighterServer?.let { viewModel.selectServer(it.id) } },
                    onCastClick = onShowCastSheet.takeIf { castStatus.supported && !tvControls },
                    onPictureInPictureClick = enterPictureInPicture,
                    loadSubtitleText = viewModel::loadSubtitleText,
                    keepPlayingInBackground = appSettings.keepPlayingInBackground,
                    volumeBoostPercent = appSettings.volumeBoostPercent,
                    onVolumeBoostChange = viewModel::setVolumeBoostPercent,
                    videoGestures = appSettings.videoGestures,
                    resumedFromMs = resumedFromMs,
                    onPlayFromStart = onPlayFromStart,
                    dpadControls = tvControls,
                    artworkUri = (currentEpisode?.stillPath ?: mediaDetails?.backdropPath)?.let { "https://image.tmdb.org/t/p/w1280$it" },
                    mimeType = if (isLocalOrDownloaded) downloadMimeType else activeServer?.mimeType
                )
            }
        } else if (tvControls) {
            TvLoadingOverlay(
                mediaType = mediaType,
                localMediaId = localMediaId,
                season = season,
                episode = episode,
                playerTitle = playerTitle,
                mediaDetails = mediaDetails,
                currentEpisode = currentEpisode,
                isResolvingLocalUri = isResolvingLocalUri,
                serversState = serversState,
                activeServer = activeServer,
                onChooseSource = onShowServerPicker,
                onRetry = viewModel::retryResolution
            )
        } else {
            PlayerLoadingOverlay(
                backdropPath = mediaDetails?.backdropPath,
                playerTitle = playerTitle,
                playerSubtitle = playerSubtitle,
                serversState = serversState,
                activeServer = activeServer,
                isFullscreen = isFullscreen,
                onRetry = viewModel::retryResolution,
                onChooseSource = onShowServerPicker,
                onBackClick = onBackClick
            )
        }
    }
}
