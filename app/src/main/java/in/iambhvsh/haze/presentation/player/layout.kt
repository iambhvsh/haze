package `in`.iambhvsh.haze.presentation.player

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.media3.common.util.UnstableApi
import `in`.iambhvsh.haze.data.local.dao.CustomListSummary
import `in`.iambhvsh.haze.data.local.entity.DownloadEntity
import `in`.iambhvsh.haze.data.remote.model.AnimeDetailsDto
import `in`.iambhvsh.haze.data.remote.model.EpisodeDto
import `in`.iambhvsh.haze.domain.model.VideoServer
import `in`.iambhvsh.haze.domain.model.WatchProgress
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import `in`.iambhvsh.haze.presentation.components.LocalWindowWidthClass
import `in`.iambhvsh.haze.presentation.player.components.PlayerInfoSections
import `in`.iambhvsh.haze.presentation.player.components.SourcesPageActions
import `in`.iambhvsh.haze.presentation.player.components.SourcesPanel
import `in`.iambhvsh.haze.presentation.player.session.CastStatus
import `in`.iambhvsh.haze.presentation.player.session.LocalVideoFlight
import `in`.iambhvsh.haze.presentation.player.session.carriedVideo
import `in`.iambhvsh.haze.presentation.player.session.leavingPlayer

@androidx.annotation.OptIn(UnstableApi::class)
@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
@Composable
internal fun PlayerLayout(
    mediaType: String,
    tmdbId: Int,
    season: Int,
    episode: Int,
    videoUrl: String?,
    isLocalOrDownloaded: Boolean,
    isCasting: Boolean,
    isImmersive: Boolean,
    isFullscreen: Boolean,
    isInPictureInPicture: Boolean,
    tvControls: Boolean,
    showServerPicker: Boolean,
    showUpNext: Boolean,
    showListSheet: Boolean,
    showCastSheet: Boolean,
    mediaDetails: AnimeDetailsDto?,
    currentEpisode: EpisodeDto?,
    seasonEpisodes: List<EpisodeDto>,
    isLoadingEpisodes: Boolean,
    episodeProgress: Map<Pair<Int, Int>, WatchProgress>,
    nextEpisode: NextEpisodeTarget?,
    currentDownload: DownloadEntity?,
    activeServer: VideoServer?,
    serversState: ServersState,
    isSaved: Boolean,
    saveLists: List<CustomListSummary>,
    memberOf: Set<Long>,
    castStatus: CastStatus,
    snackbarHostState: SnackbarHostState,
    sourceActions: SourcesPageActions,
    viewModel: PlayerViewModel,
    onEpisodeClick: (season: Int, episode: Int) -> Unit,
    onOpenDetails: (mediaType: String, id: Int) -> Unit,
    onOpenTitle: (id: Int, mediaType: String) -> Unit,
    onShowListSheet: (Boolean) -> Unit,
    onShowCastSheet: (Boolean) -> Unit,
    onShowServerPicker: (Boolean) -> Unit,
    onShowUpNext: (Boolean) -> Unit,
    videoContent: @Composable () -> Unit
) {
    val flight = LocalVideoFlight.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .leavingPlayer(flight)
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Keep one Box across layouts so fullscreen/rotation never recreates the video view.
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (isImmersive) PaddingValues(0.dp) else WindowInsets.statusBars.asPaddingValues())
        ) {
            val wide = LocalWindowWidthClass.current == WindowWidthSizeClass.Expanded && maxWidth >= 840.dp
            val sideBySide = !isImmersive && wide
            val gutter = if (wide) 16.dp else 0.dp
            val queueWidth = if (wide) (maxWidth * 0.32f).coerceIn(340.dp, 420.dp) else 0.dp
            val columnWidth = (maxWidth - queueWidth - gutter).coerceAtLeast(0.dp)
            val filmHeight = if (wide) {
                min((columnWidth - gutter) * 9f / 16f, maxHeight * 0.66f).coerceAtLeast(0.dp)
            } else {
                min(maxWidth * 9f / 16f, maxHeight * 0.45f)
            }
            val videoWidth = if (wide) filmHeight * 16f / 9f else maxWidth
            val remoteRoom by animateDpAsState(
                if (isCasting && !wide && !isImmersive) (min(maxWidth, maxHeight * 0.52f) - filmHeight).coerceAtLeast(0.dp) else 0.dp,
                ExpressiveMotion.effectsSpec(),
                label = "Remote room"
            )
            val videoHeight = filmHeight + remoteRoom

            val videoModifier = if (isImmersive) {
                Modifier.fillMaxSize()
            } else {
                Modifier
                    .align(if (sideBySide) Alignment.TopStart else Alignment.TopCenter)
                    .padding(start = gutter, top = gutter)
                    .size(width = videoWidth, height = videoHeight)
            }

            Box(
                modifier = videoModifier
                    .carriedVideo(flight)
                    .background(MaterialTheme.colorScheme.scrim)
            ) {
                videoContent()

                val target = nextEpisode
                if (showUpNext && target != null && !isInPictureInPicture) {
                    PlayerUpNextSection(
                        target = target,
                        season = season,
                        fallbackArt = mediaDetails?.backdropPath,
                        tvControls = tvControls,
                        isFullscreen = isFullscreen,
                        onPlayNext = {
                            onShowUpNext(false)
                            onEpisodeClick(target.season, target.episode)
                        },
                        onCancel = { onShowUpNext(false) }
                    )
                }

                SourcesPanel(
                    // While casting there is no in-player settings panel, so show sources here.
                    visible = showServerPicker && (videoUrl == null || isCasting) && !isLocalOrDownloaded,
                    isFullscreen = isFullscreen,
                    tvControls = tvControls,
                    state = serversState,
                    actions = sourceActions,
                    onDismiss = { onShowServerPicker(false) }
                )
            }

            val renderInfo: @Composable (Modifier, PlayerInfoSections) -> Unit = { panelModifier, sections ->
                PlayerInfoSection(
                    visible = !isImmersive,
                    modifier = panelModifier,
                    mediaType = mediaType,
                    season = season,
                    episode = episode,
                    details = mediaDetails,
                    currentEpisode = currentEpisode,
                    seasonEpisodes = seasonEpisodes,
                    isLoadingEpisodes = isLoadingEpisodes,
                    episodeProgress = episodeProgress,
                    nextEpisode = nextEpisode,
                    download = currentDownload,
                    canDownload = !isLocalOrDownloaded && activeServer?.isDownloadable == true,
                    isSaved = isSaved || memberOf.isNotEmpty(),
                    onPlayEpisode = onEpisodeClick,
                    onDownload = { activeServer?.let(viewModel::downloadVideo) },
                    onRemoveDownload = { currentDownload?.let { viewModel.removeDownload(it.downloadId) } },
                    onSave = {
                        if (tvControls) viewModel.toggleSaved() else onShowListSheet(true)
                    },
                    onOpenDetails = { onOpenDetails(mediaType, tmdbId) },
                    onOpenTitle = onOpenTitle,
                    sections = sections
                )
            }
            if (wide) {
                renderInfo(
                    Modifier
                        .align(Alignment.TopStart)
                        .padding(top = gutter + videoHeight)
                        .width(columnWidth)
                        .fillMaxHeight(),
                    PlayerInfoSections.About
                )
                renderInfo(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = gutter)
                        .width(queueWidth)
                        .fillMaxHeight(),
                    PlayerInfoSections.Queue
                )
            } else {
                renderInfo(
                    Modifier
                        .fillMaxSize()
                        .padding(top = videoHeight),
                    PlayerInfoSections.All
                )
            }
        }

        PlayerLayoutOverlays(
            showListSheet = showListSheet,
            showCastSheet = showCastSheet,
            mediaDetails = mediaDetails,
            isSaved = isSaved,
            saveLists = saveLists,
            memberOf = memberOf,
            castStatus = castStatus,
            snackbarHostState = snackbarHostState,
            viewModel = viewModel,
            onShowListSheet = onShowListSheet,
            onShowCastSheet = onShowCastSheet
        )
    }
}
