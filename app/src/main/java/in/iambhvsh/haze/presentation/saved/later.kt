package `in`.iambhvsh.haze.presentation.saved

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.platform.LocalResources
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.local.entity.WatchLaterEntity
import `in`.iambhvsh.haze.presentation.components.ChoiceChips
import `in`.iambhvsh.haze.presentation.components.LibraryEmptyState
import `in`.iambhvsh.haze.presentation.components.LibraryHeader
import `in`.iambhvsh.haze.presentation.components.LocalSearchField
import `in`.iambhvsh.haze.presentation.components.SkeletonBox
import `in`.iambhvsh.haze.presentation.components.bottomContentPadding
import `in`.iambhvsh.haze.presentation.components.byWidth
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun WatchLaterScreen(
    onBackClick: () -> Unit,
    onAnimeClick: (Int, String) -> Unit,
    viewModel: WatchLaterViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current
    val undoLabel = stringResource(R.string.action_undo)
    var sortMenuOpen by remember { mutableStateOf(false) }
    val fullWidth: androidx.compose.foundation.lazy.grid.LazyGridItemSpanScope.() -> GridItemSpan = { GridItemSpan(maxLineSpan) }

    val remove: (WatchLaterEntity) -> Unit = { entry ->
        viewModel.remove(entry)
        scope.launch {
            val result = snackbar.showSnackbar(resources.getString(R.string.li_removed_title, entry.title), actionLabel = undoLabel)
            if (result == SnackbarResult.ActionPerformed) viewModel.restore(entry)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = byWidth(compact = 120.dp, medium = 128.dp, expanded = 140.dp)),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = bottomContentPadding),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item(key = "header", span = fullWidth) {
                LibraryHeader(
                    modifier = Modifier.bleed(16.dp),
                    title = stringResource(R.string.library_saved_for_later),
                    subtitle = when (state.totalCount) {
                        0 -> null
                        1 -> stringResource(R.string.count_title_one)
                        else -> stringResource(R.string.count_titles, state.totalCount)
                    },
                    onBackClick = onBackClick,
                    trailing = {
                        if (state.totalCount > 1) {
                            Box {
                                IconButton(onClick = { sortMenuOpen = true }) {
                                    Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = stringResource(R.string.cd_sort_by, stringResource(state.sort.labelRes)))
                                }
                                DropdownMenu(expanded = sortMenuOpen, onDismissRequest = { sortMenuOpen = false }) {
                                    SavedSort.entries.forEach { option ->
                                        DropdownMenuItem(
                                            text = { Text(stringResource(option.labelRes)) },
                                            trailingIcon = if (option == state.sort) {
                                                { Icon(Icons.Default.Check, contentDescription = stringResource(R.string.cd_selected)) }
                                            } else {
                                                null
                                            },
                                            onClick = {
                                                sortMenuOpen = false
                                                viewModel.onSortChange(option)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                )
            }

            if (state.totalCount > 0) {
                item(key = "search", span = fullWidth) {
                    Column(modifier = Modifier.bleed(16.dp)) {
                        LocalSearchField(
                            value = state.query,
                            onValueChange = viewModel::onQueryChange,
                            placeholder = stringResource(R.string.li_search_saved)
                        )
                        ChoiceChips(
                            options = SavedFilter.entries,
                            selected = state.filter,
                            label = { stringResource(it.labelRes) },
                            onSelect = viewModel::onFilterChange,
                            modifier = Modifier.padding(top = 12.dp)
                        )
                    }
                }
            }

            when {
                state.isLoading -> items(9, key = { "skeleton:$it" }) { SkeletonBox(Modifier.fillMaxWidth().aspectRatio(0.68f), shape = RoundedCornerShape(22.dp)) }
                state.totalCount == 0 -> item(key = "empty", span = fullWidth) {
                    LibraryEmptyState(
                        icon = Icons.Default.BookmarkBorder,
                        title = stringResource(R.string.saved_none_title),
                        body = stringResource(R.string.saved_none_body)
                    )
                }
                state.items.isEmpty() -> item(key = "no-matches", span = fullWidth) {
                    LibraryEmptyState(
                        icon = Icons.Default.SearchOff,
                        title = stringResource(R.string.nothing_here_title),
                        body = stringResource(R.string.saved_no_match_body),
                        action = {
                            TextButton(onClick = {
                                viewModel.onQueryChange("")
                                viewModel.onFilterChange(SavedFilter.ALL)
                            }) { Text(stringResource(R.string.search_clear_search_filters)) }
                        }
                    )
                }
            }

            items(state.items, key = { "saved:${it.entry.mediaType}:${it.entry.id}" }) { item ->
                SavedCard(
                    item = item,
                    onOpen = { onAnimeClick(item.entry.id, item.entry.mediaType) },
                    onRemove = { remove(item.entry) },
                    modifier = Modifier.animateItem()
                )
            }
        }

        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = bottomContentPadding)
        )
    }

}
