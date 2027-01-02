package `in`.iambhvsh.haze.presentation.library

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Weekend
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.local.entity.DownloadEntity
import `in`.iambhvsh.haze.domain.model.DownloadStatus
import `in`.iambhvsh.haze.domain.model.WatchProgress
import `in`.iambhvsh.haze.presentation.calendar.CalendarViewModel
import `in`.iambhvsh.haze.presentation.components.CenteredListBox
import `in`.iambhvsh.haze.presentation.components.LibraryEmptyState
import `in`.iambhvsh.haze.presentation.components.OnReselect
import `in`.iambhvsh.haze.presentation.components.PosterCard
import `in`.iambhvsh.haze.presentation.components.ShelfHeader
import `in`.iambhvsh.haze.presentation.components.bottomContentPadding
import `in`.iambhvsh.haze.presentation.components.byWidth
import `in`.iambhvsh.haze.presentation.downloads.DownloadViewModel
import `in`.iambhvsh.haze.presentation.lists.ListCard
import `in`.iambhvsh.haze.presentation.lists.ListNameDialog
import `in`.iambhvsh.haze.presentation.lists.NewListCard
import `in`.iambhvsh.haze.presentation.history.WatchHistoryViewModel
import `in`.iambhvsh.haze.presentation.saved.WatchLaterViewModel

/**
 * Your stuff: everything the viewer has kept, downloaded or watched, a shelf of each. The shelves
 * open the full Saved, Downloads, History, Upcoming and Stats screens.
 */
@Composable
fun LibraryScreen(
    onOpenTitle: (mediaType: String, id: Int) -> Unit,
    onPlayDownload: (DownloadEntity) -> Unit,
    onResume: (WatchProgress) -> Unit,
    onOpenSaved: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenList: (Long) -> Unit,
    onBrowse: () -> Unit,
    scrollToTop: Long = 0L,
    savedViewModel: WatchLaterViewModel = hiltViewModel(),
    downloadsViewModel: DownloadViewModel = hiltViewModel(),
    historyViewModel: WatchHistoryViewModel = hiltViewModel(),
    calendarViewModel: CalendarViewModel = hiltViewModel()
) {
    val saved by savedViewModel.uiState.collectAsState()
    val lists by savedViewModel.lists.collectAsState()
    val downloads by downloadsViewModel.uiState.collectAsState()
    val history by historyViewModel.uiState.collectAsState()
    val calendar by calendarViewModel.state.collectAsState()
    var creatingList by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()
    OnReselect(scrollToTop) { listState.animateScrollToItem(0) }

    if (creatingList) {
        ListNameDialog(
            title = stringResource(R.string.li_new_list),
            confirmLabel = stringResource(R.string.create_label),
            onConfirm = { name ->
                creatingList = false
                savedViewModel.createList(name, onOpenList)
            },
            onDismiss = { creatingList = false }
        )
    }

    val loading = saved.isLoading || downloads.isLoading || history.isLoading
    val upcoming = calendar.items.filter { !it.airDate.isBefore(calendar.today) }.take(10)
    val recent = history.groups.flatMap { it.items }.distinctBy { it.mediaType to it.tmdbId }.take(4)
    val nothingYet = !loading && saved.totalCount == 0 && downloads.isEmpty && history.totalCount == 0 && lists.isEmpty()
    val posterWidth = byWidth(compact = 124.dp, medium = 144.dp, expanded = 156.dp)

    CenteredListBox(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), maxContentWidth = 1100.dp) { gutter ->
        val edge = gutter + 16.dp
        val shelfPadding = PaddingValues(horizontal = edge)
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = bottomContentPadding)
        ) {
            item(key = "header") {
                LibraryTitleHeader(watchedThisWeekMs = history.watchedThisWeekMs, edge = edge)
            }

            if (loading) {
                item(key = "loading") { LibrarySkeleton(Modifier.padding(horizontal = edge)) }
                return@LazyColumn
            }

            if (nothingYet) {
                item(key = "empty") {
                    LibraryEmptyState(
                        icon = Icons.Default.Weekend,
                        title = stringResource(R.string.library_empty_title),
                        body = stringResource(R.string.library_empty_body),
                        action = {
                            Button(onClick = onBrowse, shapes = ButtonDefaults.shapes(), modifier = Modifier.heightIn(min = 56.dp)) {
                                Text(stringResource(R.string.library_empty_action), style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    )
                }
                return@LazyColumn
            }

            item(key = "places") {
                val active = downloads.inProgress.count { DownloadStatus.isActive(it.status) }
                LibraryPlacesRow(
                    savedCount = saved.totalCount,
                    downloadsCount = downloads.completedCount + downloads.localFiles.size,
                    hasActiveDownload = active > 0,
                    historyCount = history.totalCount,
                    onOpenSaved = onOpenSaved,
                    onOpenDownloads = onOpenDownloads,
                    onOpenHistory = onOpenHistory,
                    modifier = Modifier.padding(horizontal = edge)
                )
            }

            downloads.inProgress.firstOrNull { DownloadStatus.isActive(it.status) }?.let { current ->
                item(key = "downloading") {
                    DownloadingNow(
                        current = current,
                        others = downloads.inProgress.size - 1,
                        onClick = onOpenDownloads,
                        modifier = Modifier.padding(start = edge, end = edge, top = 12.dp)
                    )
                }
            }

            if (upcoming.isNotEmpty()) {
                item(key = "upcoming") {
                    ShelfHeader(stringResource(R.string.library_coming_up), horizontal = edge + 4.dp, onMore = onOpenCalendar)
                    LazyRow(contentPadding = shelfPadding, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(upcoming, key = { "${it.mediaType}:${it.tmdbId}:${it.season}:${it.episode}" }) { item ->
                            UpcomingCard(item, calendar.today, onClick = { onOpenTitle(item.mediaType, item.tmdbId) })
                        }
                    }
                }
            }

            if (saved.items.isNotEmpty()) {
                item(key = "saved") {
                    ShelfHeader(stringResource(R.string.library_saved_for_later), horizontal = edge + 4.dp, onMore = onOpenSaved)
                    LazyRow(contentPadding = shelfPadding, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(saved.items.take(15), key = { "${it.entry.mediaType}:${it.entry.id}" }) { item ->
                            PosterCard(
                                mediaType = item.entry.mediaType,
                                id = item.entry.id,
                                title = item.entry.title,
                                posterPath = item.entry.posterPath,
                                row = "library-saved",
                                onOpen = { onOpenTitle(item.entry.mediaType, item.entry.id) },
                                modifier = Modifier.width(posterWidth).animateItem()
                            )
                        }
                    }
                }
            }

            if (downloads.library.isNotEmpty()) {
                item(key = "offline") {
                    ShelfHeader(stringResource(R.string.library_ready_offline), horizontal = edge + 4.dp, onMore = onOpenDownloads)
                    LazyRow(contentPadding = shelfPadding, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(downloads.library.take(15), key = { it.key }) { group ->
                            val first = group.items.first()
                            PosterCard(
                                mediaType = first.mediaType,
                                id = first.tmdbId,
                                title = group.title,
                                posterPath = group.posterPath,
                                row = "library-offline",
                                // One film or episode plays straight away; a show opens its list of episodes.
                                onOpen = { if (group.items.size == 1) onPlayDownload(first) else onOpenDownloads() },
                                modifier = Modifier.width(posterWidth).animateItem(),
                                overlay = {
                                    if (group.items.size > 1) CountBadge(group.items.size, Modifier.align(Alignment.TopEnd))
                                }
                            )
                        }
                    }
                }
            }

            item(key = "lists") {
                ShelfHeader(stringResource(R.string.li_your_lists), horizontal = edge + 4.dp)
                if (lists.isEmpty()) {
                    FirstListCard(onClick = { creatingList = true }, modifier = Modifier.padding(horizontal = edge))
                } else LazyRow(contentPadding = shelfPadding, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(lists, key = { it.id }) { list -> ListCard(list, onClick = { onOpenList(list.id) }, modifier = Modifier.animateItem()) }
                    item(key = "new") { NewListCard(onClick = { creatingList = true }) }
                }
            }

            if (recent.isNotEmpty()) {
                item(key = "recent") {
                    ShelfHeader(stringResource(R.string.library_watched_lately), horizontal = edge + 4.dp, onMore = onOpenHistory)
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.padding(horizontal = edge)) {
                        recent.forEachIndexed { index, entry ->
                            RecentRow(entry, index, recent.size, onClick = { if (entry.completed) onOpenTitle(entry.mediaType, entry.tmdbId) else onResume(entry) })
                        }
                    }
                }
                item(key = "stats") {
                    StatsCard(onClick = onOpenStats, modifier = Modifier.padding(start = edge, end = edge, top = 28.dp))
                }
            }
        }
    }
}
