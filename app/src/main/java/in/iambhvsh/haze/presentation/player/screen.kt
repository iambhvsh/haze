package `in`.iambhvsh.haze.presentation.player

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.media3.common.util.UnstableApi
import `in`.iambhvsh.haze.presentation.components.ArtworkTheme
import `in`.iambhvsh.haze.presentation.components.LocalIgnoreSafeAreas
import `in`.iambhvsh.haze.presentation.components.TitlePreviews
import `in`.iambhvsh.haze.presentation.player.components.SourcesPageActions

@androidx.annotation.OptIn(UnstableApi::class)
@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PlayerScreen(
    mediaType: String,
    tmdbId: Int,
    season: Int,
    episode: Int,
    downloadId: String? = null,
    localMediaId: Long? = null,
    onBackClick: () -> Unit,
    onEpisodeClick: (season: Int, episode: Int) -> Unit,
    onOpenDetails: (mediaType: String, id: Int) -> Unit = { _, _ -> },
    onOpenTitle: (id: Int, mediaType: String) -> Unit = { _, _ -> },
    /** Android TV: the player gets D-pad controls, media notifications and a leanback start. */
    tvControls: Boolean = false,
    viewModel: PlayerViewModel = hiltViewModel()
) {
    val activity = LocalActivity.current

    val isLoadingEpisodes by viewModel.isLoadingEpisodes.collectAsState()
    val remoteSubtitles by viewModel.remoteSubtitles.collectAsState()
    val mediaDetails by viewModel.mediaDetails.collectAsState()
    val currentEpisode by viewModel.currentEpisode.collectAsState()
    val captionSettings by viewModel.captionSettings.collectAsState()
    val connection by viewModel.connection.collectAsState()
    val nativeHdr by viewModel.nativeHdr.collectAsState()
    val playerGeneration by viewModel.playerGeneration.collectAsState()
    val serversState by viewModel.serversState.collectAsState()
    val activeServer by viewModel.activeServer.collectAsState()
    val currentDownload by viewModel.currentDownload.collectAsState()
    val startPositionMs by viewModel.startPositionMs.collectAsState()
    val nextEpisode by viewModel.nextEpisode.collectAsState()
    val preferredAudioLanguage by viewModel.preferredAudioLanguage.collectAsState()
    val seasonEpisodes by viewModel.seasonEpisodes.collectAsState()
    val episodeProgress by viewModel.episodeProgress.collectAsState()
    val isSaved by viewModel.isSaved.collectAsState()
    val saveLists by viewModel.lists.collectAsState()
    val memberOf by viewModel.memberOf.collectAsState()
    var showListSheet by remember { mutableStateOf(false) }
    val sleepTimer by viewModel.sleepTimer.collectAsState()
    val appSettings by viewModel.appSettings.collectAsState()
    val preferredSubtitleLanguage by viewModel.preferredSubtitleLanguage.collectAsState()
    val skipSegments by viewModel.skipSegments.collectAsState()
    val castStatus by viewModel.castStatus.collectAsState()
    val castError by viewModel.castError.collectAsState()
    val castLoading by viewModel.castLoading.collectAsState()
    val castSubtitles by viewModel.castSubtitles.collectAsState()
    val castStreamOptions by viewModel.castStreamOptions.collectAsState()
    val isCasting = castStatus.isCasting
    var showCastSheet by remember { mutableStateOf(false) }
    val enterPictureInPicture = rememberEnterPictureInPicture()

    val isLocalOrDownloaded = downloadId != null || localMediaId != null
    var localVideoUrl by rememberSaveable { mutableStateOf<String?>(null) }
    var downloadMimeType by rememberSaveable { mutableStateOf<String?>(null) }
    var isResolvingLocalUri by remember { mutableStateOf(isLocalOrDownloaded) }
    var showServerPicker by rememberSaveable { mutableStateOf(false) }
    var resumePositionMs by rememberSaveable(tmdbId, season, episode, downloadId, localMediaId) {
        mutableLongStateOf(0L)
    }
    var resumedFromMs by remember(tmdbId, season, episode, downloadId, localMediaId) {
        mutableStateOf<Long?>(null)
    }
    var sessionPlaybackSpeed by rememberSaveable(tmdbId, season, episode, downloadId, localMediaId) {
        mutableFloatStateOf(viewModel.appSettings.value.defaultSpeed)
    }
    val snackbarHostState = remember { SnackbarHostState() }

    val allSubtitles = remember(remoteSubtitles, activeServer) {
        mergePlayerSubtitles(activeServer, remoteSubtitles)
    }
    LaunchedEffect(allSubtitles, preferredSubtitleLanguage) {
        viewModel.setCastSubtitleCandidates(allSubtitles, preferredSubtitleLanguage)
    }
    val videoUrl = (localVideoUrl ?: activeServer?.url)?.takeIf { startPositionMs != null }
    var showUpNext by remember(tmdbId, season, episode) { mutableStateOf(false) }

    LaunchedEffect(videoUrl) {
        videoUrl?.let { viewModel.onMediaLoaded(it, downloadId) }
    }
    LaunchedEffect(startPositionMs) {
        val saved = startPositionMs ?: return@LaunchedEffect
        if (resumePositionMs == 0L && saved > 0L) {
            resumePositionMs = saved
            if (saved >= RESUME_CHIP_MIN_MS) resumedFromMs = saved
        }
    }

    val carried = remember { PlayerFullscreenMemory.consume() }
    var isFullscreen by rememberSaveable { mutableStateOf(carried.first) }
    var isRotationLocked by rememberSaveable { mutableStateOf(carried.second) }
    val isInPictureInPicture = rememberIsInPictureInPicture()
    val isImmersive = isFullscreen || isInPictureInPicture || tvControls
    var isVideoPlaying by remember { mutableStateOf(false) }

    val navigateToEpisode: (Int, Int) -> Unit = { newSeason, newEpisode ->
        PlayerFullscreenMemory.saveForNextEpisode(isFullscreen, isRotationLocked)
        onEpisodeClick(newSeason, newEpisode)
    }

    PlayerPipEffect(
        enabled = videoUrl != null && !isCasting,
        isPlaying = isVideoPlaying,
        leftAction = appSettings.pipLeftAction,
        rightAction = appSettings.pipRightAction,
        seekStepSeconds = appSettings.seekStepSeconds,
        nextEpisode = nextEpisode,
        activeServer = activeServer,
        skipSegments = skipSegments,
        viewModel = viewModel,
        onEpisodeClick = navigateToEpisode
    )

    PlayerLoadEffect(
        mediaType = mediaType, tmdbId = tmdbId, season = season, episode = episode,
        downloadId = downloadId, localMediaId = localMediaId, viewModel = viewModel,
        onResolvingChanged = { isResolvingLocalUri = it },
        onLocalVideoUrl = { localVideoUrl = it },
        onDownloadMimeType = { downloadMimeType = it }
    )

    val lighterServer = remember(serversState, activeServer, downloadId, localMediaId) {
        if (downloadId == null && localMediaId == null) viewModel.lighterServer() else null
    }

    PlayerEventsEffect(
        snackbarHostState = snackbarHostState,
        viewModel = viewModel,
        onShowServerPicker = { showServerPicker = true }
    )

    val playerTitle = playerHeaderTitle(localMediaId, mediaType, mediaDetails)
    val playerSubtitle = playerHeaderSubtitle(localMediaId, mediaType, season, episode, currentEpisode, tvControls)

    val latestIgnoreSafeAreas by rememberUpdatedState(LocalIgnoreSafeAreas.current)
    val enterFullscreen = { enterPlayerFullscreen(activity) { isFullscreen = it } }
    val exitFullscreen = {
        exitPlayerFullscreen(activity, latestIgnoreSafeAreas, { isRotationLocked = it }, { isFullscreen = it })
    }
    val toggleRotationLock = {
        togglePlayerRotationLock(activity, isRotationLocked) { isRotationLocked = it }
    }

    PlayerWindowEffects(
        activity = activity,
        tvControls = tvControls,
        isFullscreen = isFullscreen,
        isCasting = isCasting,
        nativeHdr = nativeHdr,
        showServerPicker = showServerPicker,
        ignoreSafeAreas = { latestIgnoreSafeAreas },
        onEnterFullscreen = enterFullscreen,
        onExitFullscreen = exitFullscreen,
        onDismissServerPicker = { showServerPicker = false }
    )

    LaunchedEffect(mediaType, tmdbId, season, episode, nextEpisode?.season, nextEpisode?.episode, isLocalOrDownloaded) {
        if (!isLocalOrDownloaded) nextEpisode?.let { viewModel.warmNextEpisode(mediaType, tmdbId, season, episode, it) }
    }

    PlayerDataWarningEffect(
        videoUrl = videoUrl,
        warnBeforeMeteredStream = appSettings.warnBeforeMeteredStream,
        tvControls = tvControls,
        viewModel = viewModel
    )

    val sourceActions = SourcesPageActions(
        onSelect = { viewModel.selectServer(it.id); showServerPicker = false },
        onRetry = viewModel::retryResolution,
        onDownload = viewModel::downloadVideo
    )

    val screen: @Composable () -> Unit = {
        PlayerLayout(
            mediaType = mediaType, tmdbId = tmdbId, season = season, episode = episode,
            videoUrl = videoUrl, isLocalOrDownloaded = isLocalOrDownloaded, isCasting = isCasting,
            isImmersive = isImmersive, isFullscreen = isFullscreen, isInPictureInPicture = isInPictureInPicture,
            tvControls = tvControls, showServerPicker = showServerPicker, showUpNext = showUpNext,
            showListSheet = showListSheet, showCastSheet = showCastSheet, mediaDetails = mediaDetails,
            currentEpisode = currentEpisode, seasonEpisodes = seasonEpisodes, isLoadingEpisodes = isLoadingEpisodes,
            episodeProgress = episodeProgress, nextEpisode = nextEpisode, currentDownload = currentDownload,
            activeServer = activeServer, serversState = serversState, isSaved = isSaved, saveLists = saveLists,
            memberOf = memberOf, castStatus = castStatus, snackbarHostState = snackbarHostState,
            sourceActions = sourceActions, viewModel = viewModel, onEpisodeClick = navigateToEpisode,
            onOpenDetails = onOpenDetails, onOpenTitle = onOpenTitle,
            onShowListSheet = { showListSheet = it }, onShowCastSheet = { showCastSheet = it },
            onShowServerPicker = { showServerPicker = it }, onShowUpNext = { showUpNext = it }
        ) {
            PlayerVideoContent(
                videoUrl = videoUrl, mediaType = mediaType, season = season, episode = episode,
                localMediaId = localMediaId, downloadId = downloadId, downloadMimeType = downloadMimeType,
                isLocalOrDownloaded = isLocalOrDownloaded, isResolvingLocalUri = isResolvingLocalUri,
                isCasting = isCasting, tvControls = tvControls, isFullscreen = isFullscreen,
                isRotationLocked = isRotationLocked, isInPictureInPicture = isInPictureInPicture,
                nativeHdr = nativeHdr, playerGeneration = playerGeneration, playerTitle = playerTitle,
                playerSubtitle = playerSubtitle, mediaDetails = mediaDetails, currentEpisode = currentEpisode,
                seasonEpisodes = seasonEpisodes, episodeProgress = episodeProgress, serversState = serversState,
                activeServer = activeServer, lighterServer = lighterServer, allSubtitles = allSubtitles,
                preferredSubtitleLanguage = preferredSubtitleLanguage, preferredAudioLanguage = preferredAudioLanguage,
                skipSegments = skipSegments, showUpNext = showUpNext, hasNextEpisode = nextEpisode != null,
                resumePositionMs = resumePositionMs, resumedFromMs = resumedFromMs,
                sessionPlaybackSpeed = sessionPlaybackSpeed, sleepTimer = sleepTimer, connection = connection,
                appSettings = appSettings, captionSettings = captionSettings, castStatus = castStatus,
                castError = castError, castLoading = castLoading, castSubtitles = castSubtitles,
                castStreamOptions = castStreamOptions, sourceActions = sourceActions, viewModel = viewModel,
                enterFullscreen = enterFullscreen, exitFullscreen = exitFullscreen, toggleRotationLock = toggleRotationLock,
                onBackClick = onBackClick, onEpisodeClick = navigateToEpisode,
                onNextClick = nextEpisode?.let { target -> { navigateToEpisode(target.season, target.episode) } },
                onShowServerPicker = { showServerPicker = true }, onShowCastSheet = { showCastSheet = true },
                onShowUpNext = { showUpNext = it }, onPositionChanged = { resumePositionMs = it },
                onPlaybackSpeedChanged = { sessionPlaybackSpeed = it }, onIsPlayingChanged = { isVideoPlaying = it },
                onPlayFromStart = {
                    resumedFromMs = null
                    resumePositionMs = 0L
                    viewModel.player.seekTo(0L)
                    viewModel.player.play()
                },
                enterPictureInPicture = enterPictureInPicture
            )
        }
    }
    if (tvControls) screen()
    else ArtworkTheme(mediaDetails?.posterPath ?: TitlePreviews.find(mediaType, tmdbId)?.posterPath, content = screen)
}
