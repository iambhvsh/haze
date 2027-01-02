package `in`.iambhvsh.haze.presentation.history

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemSpanScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.domain.model.WatchProgress
import `in`.iambhvsh.haze.presentation.components.CenteredListBox
import `in`.iambhvsh.haze.presentation.components.ChoiceChips
import `in`.iambhvsh.haze.presentation.components.LibraryEmptyState
import `in`.iambhvsh.haze.presentation.components.LibraryHeader
import `in`.iambhvsh.haze.presentation.components.ListSkeleton
import `in`.iambhvsh.haze.presentation.components.LocalSearchField
import `in`.iambhvsh.haze.presentation.components.bottomContentPadding
import `in`.iambhvsh.haze.presentation.components.isCompactWidth
import kotlinx.coroutines.launch

private val FullRow: LazyGridItemSpanScope.() -> GridItemSpan = { GridItemSpan(maxLineSpan) }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalFoundationApi::class)
@Composable
fun WatchHistoryScreen(
    onBackClick: () -> Unit,
    onResume: (WatchProgress) -> Unit,
    onOpenDetails: (mediaType: String, id: Int) -> Unit,
    onOpenStats: () -> Unit,
    viewModel: WatchHistoryViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val undoLabel = stringResource(R.string.action_undo)
    val removedMessage = stringResource(R.string.dl_removed_history)
    var confirmClear by remember { mutableStateOf(false) }

    val remove: (WatchProgress) -> Unit = { entry ->
        viewModel.remove(entry)
        scope.launch {
            val result = snackbar.showSnackbar(removedMessage, actionLabel = undoLabel)
            if (result == SnackbarResult.ActionPerformed) viewModel.restore(entry)
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        val cards = !isCompactWidth
        CenteredListBox(
            Modifier.fillMaxSize(),
            minGutter = if (cards) 8.dp else 0.dp,
            maxContentWidth = if (cards) 1240.dp else 840.dp
        ) { gutter ->
            LazyVerticalGrid(
                columns = if (cards) GridCells.Adaptive(minSize = 280.dp) else GridCells.Fixed(1),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = gutter, end = gutter, bottom = bottomContentPadding)
            ) {
                item(key = "header", span = FullRow) {
                    LibraryHeader(
                        title = stringResource(R.string.nav_history),
                        subtitle = if (state.watchedThisWeekMs > 0) {
                            stringResource(R.string.history_this_week, formatDuration(state.watchedThisWeekMs))
                        } else if (state.totalCount > 0) {
                            stringResource(R.string.hi_watched_count, state.totalCount)
                        } else null,
                        onBackClick = onBackClick,
                        trailing = {
                            if (state.totalCount > 0) {
                                IconButton(onClick = onOpenStats) {
                                    Icon(Icons.Default.BarChart, contentDescription = stringResource(R.string.stats_title))
                                }
                                IconButton(onClick = { confirmClear = true }) {
                                    Icon(Icons.Default.DeleteSweep, contentDescription = stringResource(R.string.cd_clear_history))
                                }
                            }
                        }
                    )
                }

                if (state.totalCount > 0) {
                    item(key = "search", span = FullRow) {
                        LocalSearchField(
                            value = state.query,
                            onValueChange = viewModel::onQueryChange,
                            placeholder = stringResource(R.string.hi_search)
                        )
                    }
                    item(key = "filters", span = FullRow) {
                        ChoiceChips(
                            options = HistoryFilter.entries,
                            selected = state.filter,
                            label = { stringResource(it.labelRes) },
                            onSelect = viewModel::onFilterChange,
                            modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)
                        )
                    }
                }

                when {
                    state.isLoading -> item(key = "loading", span = FullRow) { ListSkeleton(Modifier.padding(top = 12.dp)) }
                    state.totalCount == 0 -> item(key = "empty", span = FullRow) {
                        LibraryEmptyState(Icons.Default.History, stringResource(R.string.history_none_title), stringResource(R.string.history_none_body))
                    }
                    !state.hasResults -> item(key = "no-matches", span = FullRow) {
                        LibraryEmptyState(
                            icon = Icons.Default.SearchOff,
                            title = stringResource(R.string.nothing_here_title),
                            body = stringResource(R.string.history_no_match_body),
                            action = {
                                TextButton(onClick = {
                                    viewModel.onQueryChange("")
                                    viewModel.onFilterChange(HistoryFilter.ALL)
                                }) { Text(stringResource(R.string.search_clear_search_filters)) }
                            }
                        )
                    }
                }

                state.groups.forEach { group ->
                    stickyHeader(key = "group:${group.label}") {
                        Text(
                            text = group.label,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.background)
                                .padding(start = 20.dp, top = 20.dp, bottom = 8.dp)
                                .semantics { heading() }
                        )
                    }
                    itemsIndexed(group.items, key = { _, entry -> "entry:${entry.mediaType}:${entry.tmdbId}:${entry.season}:${entry.episode}" }) { index, entry ->
                        if (cards) {
                            HistoryCard(entry, { onResume(entry) }, { onOpenDetails(entry.mediaType, entry.tmdbId) }, { remove(entry) }, Modifier.animateItem())
                        } else {
                            HistoryRow(entry, index, group.items.size, { onResume(entry) }, { onOpenDetails(entry.mediaType, entry.tmdbId) }, { remove(entry) }, Modifier.animateItem())
                        }
                    }
                }
            }
        }

        SnackbarHost(hostState = snackbar, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = bottomContentPadding))
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(R.string.history_clear_title)) },
            text = { Text(stringResource(R.string.history_clear_body)) },
            confirmButton = {
                TextButton(onClick = { confirmClear = false; viewModel.clearAll() }) {
                    Text(stringResource(R.string.action_clear), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text(stringResource(R.string.action_cancel)) } }
        )
    }
}
