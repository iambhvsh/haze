package `in`.iambhvsh.haze.presentation.tv

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.tv.material3.OutlinedButton
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.local.entity.DownloadEntity
import `in`.iambhvsh.haze.domain.model.DownloadStatus
import `in`.iambhvsh.haze.presentation.downloads.DownloadViewModel
import `in`.iambhvsh.haze.presentation.downloads.formatBytes

/** What the confirm panel is about to delete. */
private sealed interface PendingDelete {
    data class One(val download: DownloadEntity) : PendingDelete
    data object Everything : PendingDelete
}

/**
 * Downloads as rows of cards, like Home. What is still downloading comes first (OK pauses,
 * resumes or retries); then movies as posters and one row per show of its episodes (OK plays).
 * Holding OK on any card asks to delete it in a centred panel, never a dialog. Imported local
 * files are a phone feature (they need a document picker) and are left out.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TvDownloadsScreen(
    onPlay: (DownloadEntity) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DownloadViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    var pending by remember { mutableStateOf<PendingDelete?>(null) }
    val firstCard = remember { FocusRequester() }

    val movies = remember(state.library) { state.library.filter { it.isMovie }.flatMap { it.items } }
    val shows = remember(state.library) { state.library.filterNot { it.isMovie } }
    val isEmpty = state.inProgress.isEmpty() && state.library.isEmpty()

    LaunchedEffect(state.isLoading, isEmpty) {
        if (!state.isLoading && !isEmpty) runCatching { firstCard.requestFocus() }
    }

    Box(
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(Modifier.fillMaxSize()) {
            val count = if (state.completedCount == 1) stringResource(R.string.dl_episode_one)
            else stringResource(R.string.dl_episodes_other, state.completedCount)
            TvPageHeader(
                title = stringResource(R.string.dl_title),
                supporting = if (isEmpty) null else listOf(
                    count,
                    stringResource(
                        R.string.dl_episodes_size,
                        formatBytes(state.storedBytes),
                        stringResource(R.string.dl_storage_free, formatBytes(state.freeBytes))
                    ),
                    stringResource(R.string.tv_hold_to_delete)
                ).joinToString("  ·  "),
                actions = {
                    if (!isEmpty) {
                        OutlinedButton(onClick = { pending = PendingDelete.Everything }) {
                            androidx.tv.material3.Text(stringResource(R.string.action_delete_all))
                        }
                    }
                }
            )

            when {
                state.isLoading -> TvLoading()
                isEmpty -> TvEmptyPage(stringResource(R.string.dl_nothing_yet))
                else -> {
                    val headerSpace = with(LocalDensity.current) { 48.dp.toPx() }
                    CompositionLocalProvider(LocalBringIntoViewSpec provides remember(headerSpace) { tvRowPivot(headerSpace) }) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(top = 8.dp, bottom = 48.dp)
                        ) {
                            var firstAssigned = false
                            fun takeFirst(): Modifier =
                                if (firstAssigned) Modifier else Modifier.focusRequester(firstCard).also { firstAssigned = true }

                            if (state.inProgress.isNotEmpty()) {
                                val first = takeFirst()
                                item(key = "in_progress") {
                                    TvRail(title = stringResource(R.string.hist_filter_in_progress)) {
                                        items(state.inProgress, key = { it.downloadId }) { download ->
                                            InProgressCard(
                                                download = download,
                                                modifier = if (download == state.inProgress.first()) first else Modifier,
                                                onClick = {
                                                    when (download.status) {
                                                        DownloadStatus.FAILED -> viewModel.retry(download)
                                                        DownloadStatus.PAUSED -> viewModel.resume(download)
                                                        else -> viewModel.pause(download)
                                                    }
                                                },
                                                onLongClick = { pending = PendingDelete.One(download) }
                                            )
                                        }
                                    }
                                }
                            }
                            if (movies.isNotEmpty()) {
                                val first = takeFirst()
                                item(key = "movies") {
                                    TvRail(title = stringResource(R.string.li_saved_movies)) {
                                        items(movies, key = { it.downloadId }) { download ->
                                            TvPosterCard(
                                                title = download.displayTitle,
                                                posterPath = download.posterPath,
                                                modifier = if (download == movies.first()) first else Modifier,
                                                onClick = { onPlay(download) },
                                                onLongClick = { pending = PendingDelete.One(download) }
                                            )
                                        }
                                    }
                                }
                            }
                            shows.forEach { group ->
                                val first = takeFirst()
                                item(key = group.key) {
                                    ShowRail(
                                        group = group,
                                        firstModifier = first,
                                        onPlay = onPlay,
                                        onDelete = { pending = PendingDelete.One(it) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        when (val target = pending) {
            is PendingDelete.One -> TvConfirmPanel(
                title = stringResource(R.string.dl_delete_confirm),
                message = target.download.label(),
                confirmLabel = stringResource(R.string.action_delete),
                onConfirm = {
                    viewModel.remove(target.download)
                    pending = null
                },
                onCancel = { pending = null }
            )
            PendingDelete.Everything -> TvConfirmPanel(
                title = stringResource(R.string.dl_delete_all_confirm),
                message = null,
                confirmLabel = stringResource(R.string.action_delete_all),
                onConfirm = {
                    viewModel.removeAll()
                    pending = null
                },
                onCancel = { pending = null }
            )
            null -> Unit
        }
    }
}
