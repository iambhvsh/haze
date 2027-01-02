@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.search

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemSpanScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.remote.model.AnimeDto
import `in`.iambhvsh.haze.domain.model.BrowseGenre
import `in`.iambhvsh.haze.domain.model.shelves
import `in`.iambhvsh.haze.presentation.components.OnReselect
import `in`.iambhvsh.haze.presentation.components.bottomContentPadding
import `in`.iambhvsh.haze.presentation.components.byWidth

internal val FullWidth: LazyGridItemSpanScope.() -> GridItemSpan = { GridItemSpan(maxLineSpan) }

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    onBackClick: () -> Unit,
    onAnimeClick: (Int, String) -> Unit,
    focusTrigger: Long = 0L,
    /** Opens as the page of this genre, with its name in place of the search box. */
    startGenre: BrowseGenre? = null,
    onOpenGenre: (BrowseGenre) -> Unit = {},
    viewModel: SearchViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val gridState = rememberLazyGridState()
    val open: (AnimeDto) -> Unit = { onAnimeClick(it.id, if (it.isMovie) "movie" else "tv") }
    val results = state.visibleResults
    val genreArt = if (startGenre == null) viewModel.genreArt.collectAsState().value else emptyMap()
    val shelves = if (startGenre != null) viewModel.shelves.collectAsState().value else emptyMap()
    val guess = if (startGenre == null) viewModel.guess.collectAsState().value else null
    val entrance = rememberEntrance(startGenre)
    // Opened from a search, so it is remembered with what was typed.
    val openFound: (AnimeDto) -> Unit = {
        if (state.query.isNotBlank()) viewModel.rememberOpened(it)
        open(it)
    }
    var showFilters by rememberSaveable { mutableStateOf(false) }

    if (showFilters) {
        FiltersSheet(
            filters = state.filters,
            matchCount = results.size,
            onChange = viewModel::onFiltersChange,
            onReset = viewModel::resetFilters,
            onDismiss = { showFilters = false }
        )
    }

    // Tapping the Search tab while already on it focuses the field.
    OnReselect(focusTrigger) {
        gridState.animateScrollToItem(0)
        focusRequester.requestFocus()
    }
    LaunchedEffect(startGenre) { if (startGenre != null && state.genre != startGenre) viewModel.selectGenre(startGenre) }
    // Looking through results means the typing is done, so the keyboard makes room.
    LaunchedEffect(gridState.isScrollInProgress) { if (gridState.isScrollInProgress) focusManager.clearFocus() }

    // Infinite scroll: fetch the next page as the grid nears its end.
    val nearEnd by remember {
        derivedStateOf {
            val last = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            last >= gridState.layoutInfo.totalItemsCount - 6
        }
    }
    LaunchedEffect(nearEnd, results.size) {
        if (nearEnd && results.isNotEmpty()) viewModel.loadMore()
    }

    LazyVerticalGrid(
        state = gridState,
        columns = GridCells.Adaptive(minSize = byWidth(compact = 112.dp, medium = 128.dp, expanded = 140.dp)),
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = PageEdge, end = PageEdge, bottom = bottomContentPadding),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item(key = "header", span = FullWidth) {
            if (startGenre != null) {
                GenreCover(
                    genre = startGenre,
                    title = state.cover,
                    entrance = entrance,
                    scrolled = { if (gridState.firstVisibleItemIndex == 0) gridState.firstVisibleItemScrollOffset.toFloat() else 0f },
                    onBack = onBackClick,
                    onOpen = open
                )
            } else {
                SearchHeader(
                    query = state.query,
                    genre = state.genre,
                    focusRequester = focusRequester,
                    onQueryChange = viewModel::onQueryChange,
                    onClear = viewModel::clear,
                    onSubmit = {
                        viewModel.submit()
                        focusManager.clearFocus()
                    }
                )
            }
        }

        if (startGenre != null) {
            startGenre.shelves.forEach { shelf ->
                val titles = shelves[shelf]
                if (titles == null || titles.isNotEmpty()) {
                    item(key = "shelf:${shelf.labelRes}", span = FullWidth) { GenreShelfRow(shelf, titles, open) }
                }
            }
            item(key = "everything", span = FullWidth) { SectionLabel(stringResource(R.string.genre_everything)) }
        }

        if (!state.isBrowsing) {
            item(key = "controls", span = FullWidth) {
                SearchControls(
                    state = state,
                    startGenre = startGenre,
                    onClear = viewModel::clear,
                    onFilterSelected = viewModel::onFilterSelected,
                    onSortSelected = viewModel::onSortSelected,
                    onOpenFilters = { showFilters = true },
                    onFiltersChange = viewModel::onFiltersChange
                )
            }
        }

        when {
            // For a moment, before the genre page has asked for its titles.
            state.isBrowsing && startGenre != null -> skeletonCards()

            state.isBrowsing -> browseContent(
                state = state,
                genreArt = genreArt,
                onRecent = { query ->
                    viewModel.submit(query)
                    focusManager.clearFocus()
                },
                onRemoveRecent = viewModel::removeRecent,
                onOpened = { title ->
                    viewModel.rememberOpened(title)
                    onAnimeClick(title.id, title.mediaType)
                },
                onRemoveOpened = viewModel::removeOpened,
                onClearRecent = viewModel::clearRecent,
                onOpen = open,
                onGenre = { genre ->
                    focusManager.clearFocus()
                    onOpenGenre(genre)
                }
            )

            else -> searchResults(
                state = state,
                results = results,
                guess = guess,
                onRetry = viewModel::retry,
                onResetFilters = viewModel::resetFilters,
                onAcceptGuess = { title ->
                    viewModel.acceptGuess(title)
                    focusManager.clearFocus()
                },
                onOpen = open,
                onOpenFound = openFound
            )
        }
    }
}
