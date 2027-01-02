package `in`.iambhvsh.haze.presentation.details

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.local.entity.DownloadEntity
import `in`.iambhvsh.haze.data.remote.model.EpisodeDto
import `in`.iambhvsh.haze.domain.model.WatchProgress
import `in`.iambhvsh.haze.presentation.components.LibraryEmptyState
import `in`.iambhvsh.haze.presentation.components.LocalSearchField

/**
 * Every episode of a season too long for the title's page. It opens on the episode to watch next,
 * or the newest one out when all are seen, and always offers the way back to the next. A long list has a handle to drag, with the episode it is at in a
 * bubble, and the search box takes a number as well as a name.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun AllEpisodesSheet(
    state: DetailsUiState.Success,
    nextUp: Pair<Int, Int>?,
    progress: Map<Pair<Int, Int>, WatchProgress>,
    downloads: Map<Pair<Int, Int>, DownloadEntity>,
    viewModel: DetailsViewModel,
    onPlay: (season: Int, episode: Int) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
        ),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        val seasonNumber = state.failedSeason ?: state.selectedSeasonDetails?.seasonNumber
        val episodes = state.selectedSeasonDetails?.episodes.orEmpty()
        val seen: (EpisodeDto) -> Boolean = { progress[it.seasonNumber to it.episodeNumber]?.completed == true }
        val released = remember(episodes) { episodes.filter { it.isReleased() } }
        val next = nextEpisode(released, nextUp, seen)
        val newest = remember(episodes) { episodes.getOrNull(newestOut(episodes) { it.isReleased() }) }
        var query by rememberSaveable { mutableStateOf("") }
        var newestFirst by rememberSaveable { mutableStateOf(false) }
        val shown = remember(episodes, query, newestFirst) { findEpisodes(if (newestFirst) episodes.asReversed() else episodes, query) }

        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.details_episodes),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.semantics { heading() }
                    )
                    val watched = released.count(seen)
                    Text(
                        if (watched > 0) stringResource(R.string.season_some_watched, watched, released.size) else stringResource(R.string.season_episodes, episodes.size),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                ToggleButton(checked = newestFirst, onCheckedChange = { newestFirst = it }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Default.SwapVert, contentDescription = null, modifier = Modifier.size(20.dp))
                    Text(stringResource(R.string.episodes_newest_first), modifier = Modifier.padding(start = 6.dp))
                }
            }
            SeasonPicker(
                state.details,
                seasonNumber,
                onSelect = {
                    query = ""
                    viewModel.loadSeason(it)
                }
            )
            LocalSearchField(value = query, onValueChange = { query = it }, placeholder = stringResource(R.string.episodes_search))

            val failed = state.failedSeason
            Box(Modifier.weight(1f).fillMaxWidth().imePadding()) {
                when {
                    state.isLoadingEpisodes -> LoadingIndicator(Modifier.align(Alignment.Center).size(72.dp))
                    failed != null -> Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.align(Alignment.Center).padding(24.dp)
                    ) {
                        Text(stringResource(R.string.episodes_failed_body), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
                        FilledTonalButton(onClick = { viewModel.loadSeason(failed) }, shapes = ButtonDefaults.shapes()) { Text(stringResource(R.string.action_try_again)) }
                    }
                    shown.isEmpty() -> LibraryEmptyState(
                        icon = Icons.Default.SearchOff,
                        title = stringResource(R.string.nothing_here_title),
                        body = stringResource(R.string.episodes_none_body)
                    )
                    else -> EpisodeScroller(
                        shown = shown,
                        next = next,
                        searching = query.isNotBlank(),
                        // A new season or order starts again from where it makes sense to.
                        startKey = "$seasonNumber/$newestFirst/${query.trim()}",
                        startAt = when {
                            query.isNotBlank() -> null
                            newestFirst -> newest
                            else -> next ?: newest
                        }
                    ) { episode ->
                        val key = episode.seasonNumber to episode.episodeNumber
                        EpisodeCard(
                            episode = episode,
                            progress = progress[key],
                            download = downloads[key],
                            featured = query.isBlank() && episode.id == next?.id,
                            showOverview = false,
                            onPlay = { onPlay(episode.seasonNumber, episode.episodeNumber) },
                            onDownload = { viewModel.downloadEpisodes(listOf(episode)) },
                            onDownloadLongPress = { viewModel.openDownloadOptions(listOf(episode)) },
                            onSetWatched = { viewModel.setWatched(episode, it) }
                        )
                    }
                }
            }
        }
    }
}
