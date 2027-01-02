package `in`.iambhvsh.haze.presentation.details

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.local.dao.CustomListSummary
import `in`.iambhvsh.haze.data.local.entity.DownloadEntity
import `in`.iambhvsh.haze.data.remote.model.AnimeDetailsDto
import `in`.iambhvsh.haze.data.remote.model.VideoDto
import `in`.iambhvsh.haze.domain.model.DownloadStatus
import `in`.iambhvsh.haze.domain.model.WatchProgress
import `in`.iambhvsh.haze.presentation.components.ArtworkTheme
import `in`.iambhvsh.haze.presentation.lists.AddToListSheet

@Composable
internal fun DetailsActionSection(
    loaded: DetailsUiState.Success?,
    loadedDetails: AnimeDetailsDto,
    isMovie: Boolean,
    resumeTarget: WatchProgress?,
    isSaved: Boolean,
    memberOf: Set<Long>,
    episodeDownloads: Map<Pair<Int, Int>, DownloadEntity>,
    activeDownloads: Int,
    titleWatched: Boolean,
    titleWatchedBusy: Boolean,
    trailers: List<VideoDto>,
    onPlayClick: (season: Int, episode: Int) -> Unit,
    onShowListSheet: () -> Unit,
    onOpenDownloads: () -> Unit,
    onConfirmUnwatched: () -> Unit,
    onPlayTrailer: (VideoDto) -> Unit,
    viewModel: DetailsViewModel,
    modifier: Modifier = Modifier
) {
    // What Download stands for: the film, or the season on screen.
    val toDownload = if (isMovie) {
        listOf(loadedDetails.asMovieEpisode())
    } else {
        loaded?.selectedSeasonDetails?.episodes?.filter { it.isReleased() }.orEmpty()
    }
    val seasonNumber = loaded?.selectedSeasonDetails?.seasonNumber
    val movieDone = isMovie && episodeDownloads[1 to 1]?.status == DownloadStatus.COMPLETED
    Column(modifier) {
        BigPlayButton(
            isMovie = isMovie,
            resume = resumeTarget,
            onPlay = {
                if (resumeTarget != null) onPlayClick(resumeTarget.season, resumeTarget.episode)
                else onPlayClick(loadedDetails.firstPlayableSeason(), 1)
            }
        )
        ActionRow(
            saved = isSaved || memberOf.isNotEmpty(),
            onSave = onShowListSheet,
            download = DownloadAction(
                label = when {
                    activeDownloads > 0 -> stringResource(R.string.action_downloading)
                    movieDone -> stringResource(R.string.cd_downloaded)
                    isMovie || seasonNumber == null || seasonNumber == 0 -> stringResource(R.string.action_download)
                    else -> stringResource(R.string.action_download_season_n, seasonNumber)
                },
                busy = activeDownloads > 0,
                done = movieDone,
                onClick = {
                    if (activeDownloads > 0) onOpenDownloads() else if (toDownload.isNotEmpty()) viewModel.downloadEpisodes(toDownload)
                },
                onLongClick = { if (toDownload.isNotEmpty()) viewModel.openDownloadOptions(toDownload) }
            ),
            watched = titleWatched,
            watchedBusy = titleWatchedBusy,
            onToggleWatched = { if (titleWatched) onConfirmUnwatched() else viewModel.setTitleWatched(true) },
            onTrailer = trailers.firstOrNull()?.let { video -> { onPlayTrailer(video) } },
            modifier = Modifier.padding(top = 18.dp)
        )
        // Long-press is invisible, and a film has no other way to the list of sources.
        if (isMovie && activeDownloads == 0 && !movieDone) {
            Text(
                text = stringResource(R.string.details_hold_download),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DetailsDialogs(
    loaded: DetailsUiState.Success?,
    loadedTitle: String?,
    artworkKey: String?,
    showListSheet: Boolean,
    confirmUnwatched: Boolean,
    showAllEpisodes: Boolean,
    lists: List<CustomListSummary>,
    memberOf: Set<Long>,
    isSaved: Boolean,
    resumeTarget: WatchProgress?,
    episodeProgress: Map<Pair<Int, Int>, WatchProgress>,
    episodeDownloads: Map<Pair<Int, Int>, DownloadEntity>,
    downloadOptions: DownloadOptionsUiState?,
    viewModel: DetailsViewModel,
    onPlayClick: (season: Int, episode: Int) -> Unit,
    onDismissListSheet: () -> Unit,
    onDismissConfirmUnwatched: () -> Unit,
    onDismissAllEpisodes: () -> Unit
) {
    if (showListSheet && loadedTitle != null) {
        AddToListSheet(
            titleName = loadedTitle,
            lists = lists,
            memberOf = memberOf,
            isInWatchLater = isSaved,
            onToggleWatchLater = viewModel::toggleWatchLater,
            onToggleList = viewModel::setInList,
            onCreateList = viewModel::createListWithTitle,
            onDismiss = onDismissListSheet
        )
    }
    if (confirmUnwatched && loadedTitle != null) {
        AlertDialog(
            onDismissRequest = onDismissConfirmUnwatched,
            title = { Text(stringResource(R.string.details_mark_unwatched_confirm, loadedTitle)) },
            text = { Text(stringResource(R.string.pf_clear_profile_history)) },
            confirmButton = {
                TextButton(onClick = {
                    onDismissConfirmUnwatched()
                    viewModel.setTitleWatched(false)
                }) { Text(stringResource(R.string.action_mark_unwatched)) }
            },
            dismissButton = { TextButton(onClick = onDismissConfirmUnwatched) { Text(stringResource(R.string.action_cancel)) } }
        )
    }
    if (showAllEpisodes && loaded != null) {
        // The page's own colours: a sheet is drawn outside it.
        ArtworkTheme(artworkKey) {
            AllEpisodesSheet(
                state = loaded,
                nextUp = resumeTarget?.let { it.season to it.episode },
                progress = episodeProgress,
                downloads = episodeDownloads,
                viewModel = viewModel,
                onPlay = { season, episode ->
                    onDismissAllEpisodes()
                    onPlayClick(season, episode)
                },
                onDismiss = onDismissAllEpisodes
            )
        }
    }
    downloadOptions?.let { options ->
        DownloadOptionsSheet(
            state = options,
            onDismiss = viewModel::closeDownloadOptions,
            onDownload = viewModel::downloadFromServer,
            onRetry = viewModel::retryDownloadOptions
        )
    }
}
