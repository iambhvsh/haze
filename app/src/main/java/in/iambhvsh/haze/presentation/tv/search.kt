package `in`.iambhvsh.haze.presentation.tv

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SpaceBar
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.remote.model.AnimeDto
import `in`.iambhvsh.haze.presentation.search.SearchViewModel

/** Letters, then digits: six to a row so the keyboard fits a narrow column. */
private val KEYBOARD_KEYS: List<List<Char>> = ("ABCDEFGHIJKLMNOPQRSTUVWXYZ1234567890").toList().chunked(6)
internal val KEY_SIZE: Dp = 40.dp
private val KEY_GAP: Dp = 6.dp

/**
 * Search the way TV apps do it: a narrow keyboard column on the left and the results filling the
 * rest of the screen, updating as letters are added (Android TV has no keyboard for a text field to
 * open). Before anything is typed, the right side offers recent searches, genres and what is
 * trending. Opening a result remembers the query as a recent search.
 */
@OptIn(ExperimentalComposeUiApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TvSearchScreen(
    onTitleClick: (animeId: Int, mediaType: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SearchViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val query = state.query
    val firstKey = remember { FocusRequester() }
    val gridState = rememberLazyGridState()

    LaunchedEffect(Unit) { runCatching { firstKey.requestFocus() } }

    fun type(next: String) = viewModel.onQueryChange(next)
    val open: (AnimeDto) -> Unit = { item ->
        if (query.isNotBlank()) viewModel.submit(query)
        onTitleClick(item.id, item.mediaType ?: if (item.isMovie) "movie" else "tv")
    }

    val nearEnd by remember {
        derivedStateOf {
            val last = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            last >= gridState.layoutInfo.totalItemsCount - 6
        }
    }
    val results = state.visibleResults
    LaunchedEffect(nearEnd, results.size) {
        if (nearEnd && results.isNotEmpty()) viewModel.loadMore()
    }

    Row(
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // The keyboard column.
        Column(
            Modifier
                .padding(start = TvLayout.ContentStart, top = 36.dp, end = 24.dp)
                .width(KEY_SIZE * 6 + KEY_GAP * 5)
                .fillMaxHeight()
        ) {
            QueryLine(query = query, genreLabel = state.genre?.let { stringResource(it.labelRes) })
            Spacer(Modifier.height(16.dp))
            Column(
                verticalArrangement = Arrangement.spacedBy(KEY_GAP),
                modifier = Modifier.focusRestorer(firstKey)
            ) {
                KEYBOARD_KEYS.forEachIndexed { rowIndex, row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(KEY_GAP)) {
                        row.forEachIndexed { column, key ->
                            Key(
                                width = KEY_SIZE,
                                label = key.toString(),
                                modifier = if (rowIndex == 0 && column == 0) Modifier.focusRequester(firstKey) else Modifier,
                                onClick = { type(query + key.lowercaseChar()) }
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(KEY_GAP)) {
                    Key(
                        width = KEY_SIZE * 2 + KEY_GAP,
                        icon = Icons.Default.SpaceBar,
                        contentDescription = stringResource(R.string.tv_key_space),
                        onClick = { if (query.isNotEmpty() && !query.endsWith(' ')) type("$query ") }
                    )
                    Key(
                        width = KEY_SIZE * 2 + KEY_GAP,
                        icon = Icons.AutoMirrored.Filled.Backspace,
                        contentDescription = stringResource(R.string.pin_backspace),
                        onClick = { if (query.isNotEmpty()) type(query.dropLast(1)) }
                    )
                    Key(
                        width = KEY_SIZE * 2 + KEY_GAP,
                        icon = Icons.Default.Close,
                        contentDescription = stringResource(R.string.cd_clear_search),
                        onClick = viewModel::clear
                    )
                }
            }
        }

        // Results, or something to browse before anything is typed.
        Box(
            Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            when {
                state.isBrowsing -> BrowsePane(
                    recent = state.recent,
                    trending = state.trending,
                    onSearchRecent = viewModel::submit,
                    onGenre = viewModel::selectGenre,
                    onOpen = open
                )
                state.error != null && results.isEmpty() -> TvErrorState(onRetry = viewModel::retry)
                state.isLoading && results.isEmpty() -> TvLoading()
                results.isEmpty() -> TvEmptyPage(
                    if (query.trim().length < 2) stringResource(R.string.search_hint)
                    else stringResource(R.string.search_no_results_hint)
                )
                else -> LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = TvLayout.PosterWidth),
                    state = gridState,
                    contentPadding = PaddingValues(
                        start = 8.dp,
                        end = TvLayout.ContentEnd,
                        top = 36.dp,
                        bottom = 48.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(TvLayout.CardGap),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    itemsIndexed(results, key = { _, item -> "${item.mediaType}:${item.id}" }) { _, item ->
                        TvCaptionedPoster(
                            title = item.name,
                            posterPath = item.posterPath ?: item.backdropPath,
                            caption = item.date.take(4).takeIf { it.length == 4 },
                            onClick = { open(item) }
                        )
                    }
                    if (state.isLoadingMore) {
                        item(key = "more", span = { GridItemSpan(maxLineSpan) }) {
                            Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                                LoadingIndicator()
                            }
                        }
                    }
                }
            }
        }
    }
}
