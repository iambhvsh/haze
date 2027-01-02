package `in`.iambhvsh.haze.presentation.player

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.remote.model.AnimeDetailsDto
import `in`.iambhvsh.haze.data.remote.model.EpisodeDto
import `in`.iambhvsh.haze.data.remote.model.SubtitleDto
import `in`.iambhvsh.haze.data.settings.PipAction
import `in`.iambhvsh.haze.data.subtitles.isStoryboardSubtitleTrack
import `in`.iambhvsh.haze.domain.model.SkipSegment
import `in`.iambhvsh.haze.domain.model.VideoServer
import `in`.iambhvsh.haze.domain.model.forDuration
import `in`.iambhvsh.haze.presentation.player.components.exo.MANUAL_SKIP_MS

@Composable
internal fun PlayerPipEffect(
    enabled: Boolean,
    isPlaying: Boolean,
    leftAction: PipAction,
    rightAction: PipAction,
    seekStepSeconds: Int,
    nextEpisode: NextEpisodeTarget?,
    activeServer: VideoServer?,
    skipSegments: List<SkipSegment>,
    viewModel: PlayerViewModel,
    onEpisodeClick: (season: Int, episode: Int) -> Unit
) {
    PictureInPictureEffect(
        enabled = enabled,
        isPlaying = isPlaying,
        onTogglePlayback = { viewModel.player.playWhenReady = !viewModel.player.playWhenReady },
        leftAction = leftAction,
        rightAction = rightAction,
        seekStepSeconds = seekStepSeconds,
        canGoNext = nextEpisode != null,
        onAction = { action ->
            val player = viewModel.player
            val position = player.currentPosition.coerceAtLeast(0L)
            val stepMs = seekStepSeconds * 1_000L
            when (action) {
                PipAction.REWIND -> player.seekTo((position - stepMs).coerceAtLeast(0L))
                PipAction.FORWARD -> player.seekTo(position + stepMs)
                PipAction.NEXT_EPISODE -> nextEpisode?.let { onEpisodeClick(it.season, it.episode) }
                PipAction.SKIP_INTRO -> {
                    val segments = activeServer?.skipSegments?.takeIf { it.isNotEmpty() } ?: skipSegments
                    val segment = segments.forDuration(player.duration.coerceAtLeast(0L))
                        .firstOrNull { position >= it.startMs && position < it.endMs - 1_000 }
                    player.seekTo(segment?.endMs ?: (position + MANUAL_SKIP_MS))
                }
            }
        }
    )
}

@Composable
internal fun PlayerLoadEffect(
    mediaType: String,
    tmdbId: Int,
    season: Int,
    episode: Int,
    downloadId: String?,
    localMediaId: Long?,
    viewModel: PlayerViewModel,
    onResolvingChanged: (Boolean) -> Unit,
    onLocalVideoUrl: (String) -> Unit,
    onDownloadMimeType: (String?) -> Unit
) {
    LaunchedEffect(tmdbId, season, episode, downloadId, localMediaId) {
        if (localMediaId != null) {
            onResolvingChanged(true)
            viewModel.getLocalMedia(localMediaId)?.let { onLocalVideoUrl(it.uri) }
            onResolvingChanged(false)
            viewModel.loadLocalMedia(localMediaId)
        } else {
            if (downloadId != null) {
                onResolvingChanged(true)
                onDownloadMimeType(viewModel.getPlaybackMimeType(downloadId))
                viewModel.getPlaybackUri(downloadId)?.let(onLocalVideoUrl)
                onResolvingChanged(false)
            }
            viewModel.loadSeasonDetails(mediaType, tmdbId, season, episode, resolveStreams = downloadId == null)
        }
    }
}

@Composable
internal fun PlayerEventsEffect(
    snackbarHostState: SnackbarHostState,
    viewModel: PlayerViewModel,
    onShowServerPicker: () -> Unit
) {
    val sourcesActionLabel = stringResource(R.string.sheet_sources)
    val noHealthyMessage = stringResource(R.string.player_no_healthy_action)
    LaunchedEffect(Unit) {
        viewModel.playerEvents.collect { message ->
            val needsSourceAction = message == noHealthyMessage
            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = if (needsSourceAction) sourcesActionLabel else null,
                duration = if (needsSourceAction) SnackbarDuration.Long else SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) onShowServerPicker()
        }
    }
}

@Composable
internal fun PlayerDataWarningEffect(
    videoUrl: String?,
    warnBeforeMeteredStream: Boolean,
    tvControls: Boolean,
    viewModel: PlayerViewModel
) {
    val dataWarningMessage = stringResource(R.string.st_data_mobile_now_hint)
    var showDataWarning by remember { mutableStateOf(false) }
    LaunchedEffect(videoUrl, warnBeforeMeteredStream) {
        if (videoUrl != null && warnBeforeMeteredStream && viewModel.shouldWarnBeforeStreaming()) {
            showDataWarning = true
        }
    }
    if (showDataWarning) {
        MeteredStreamWarning(
            tvControls = tvControls,
            message = dataWarningMessage,
            onContinue = { viewModel.markDataWarningAnswered(); showDataWarning = false },
            onPlaySmall = {
                viewModel.markDataWarningAnswered()
                viewModel.setWarnBeforeMeteredStream(false)
                viewModel.capVideoHeight(480)
                showDataWarning = false
            },
            onDismiss = { viewModel.markDataWarningAnswered(); showDataWarning = false }
        )
    }
}

internal fun mergePlayerSubtitles(
    activeServer: VideoServer?,
    remoteSubtitles: List<SubtitleDto>
): List<SubtitleDto> {
    val providerSubtitles = activeServer?.subtitles.orEmpty().mapIndexed { index, subtitle ->
        SubtitleDto(
            id = "provider_${activeServer?.id}_$index",
            url = subtitle.url,
            display = subtitle.label,
            language = subtitle.language,
            source = activeServer?.providerName,
            headers = subtitle.headers
        )
    }
    return (providerSubtitles + remoteSubtitles)
        .filterNot { isStoryboardSubtitleTrack(it.url, it.display, it.id) }
        .distinctBy { it.url }
}

@Composable
internal fun playerHeaderTitle(
    localMediaId: Long?,
    mediaType: String,
    mediaDetails: AnimeDetailsDto?
): String = when {
    localMediaId != null -> mediaDetails?.name ?: stringResource(R.string.local_file)
    mediaType == "movie" -> mediaDetails?.name ?: stringResource(R.string.details_movie)
    else -> mediaDetails?.name ?: stringResource(R.string.player_show_fallback)
}

@Composable
internal fun playerHeaderSubtitle(
    localMediaId: Long?,
    mediaType: String,
    season: Int,
    episode: Int,
    currentEpisode: EpisodeDto?,
    tvControls: Boolean
): String = if (localMediaId != null || mediaType == "movie") "" else {
    val epName = currentEpisode?.name ?: stringResource(R.string.misc_episode_number, episode)
    if (tvControls) "S$season:E$episode • $epName"
    else "${stringResource(R.string.episode_in_words, season, episode)} · $epName"
}
