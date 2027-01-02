package `in`.iambhvsh.haze.presentation.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.repository.UpcomingItem
import `in`.iambhvsh.haze.presentation.components.CenteredListBox
import `in`.iambhvsh.haze.presentation.components.ConnectedChoiceGroup
import `in`.iambhvsh.haze.presentation.components.LibraryHeader
import `in`.iambhvsh.haze.presentation.components.ListSkeleton
import `in`.iambhvsh.haze.presentation.components.bottomContentPadding

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    onBackClick: () -> Unit,
    onOpenDetails: (id: Int, mediaType: String) -> Unit,
    onPlay: (UpcomingItem) -> Unit,
    viewModel: CalendarViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val sections = state.sections
    val listState = rememberLazyListState()
    val nextUp = state.nextUp
    val showPartialFailure = state.failedCount > 0 && !state.loadFailed
    val leadingItems = 3 + (if (nextUp != null) 1 else 0) + (if (showPartialFailure) 1 else 0)

    LaunchedEffect(state.selectedDay) {
        val day = state.selectedDay ?: return@LaunchedEffect
        var index = leadingItems
        for (section in sections) {
            if (section.day == day) {
                listState.animateScrollToItem(index)
                break
            }
            index += section.items.size + 1
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = viewModel::refresh,
            modifier = Modifier.fillMaxSize()
        ) {
            CenteredListBox(modifier = Modifier.fillMaxSize()) { gutter ->
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = gutter, end = gutter, bottom = bottomContentPadding)
                ) {
                    item(key = "header") {
                        LibraryHeader(
                            title = stringResource(R.string.calendar_title),
                            subtitle = null,
                            onBackClick = onBackClick
                        )
                    }
                    item(key = "filters") {
                        ConnectedChoiceGroup(
                            options = CalendarFilter.entries,
                            selected = state.filter,
                            label = { stringResource(it.labelRes) },
                            onSelect = viewModel::setFilter,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                    if (nextUp != null) {
                        item(key = "next") {
                            NextUpBanner(
                                item = nextUp,
                                today = state.today,
                                onClick = { onOpenDetails(nextUp.tmdbId, nextUp.mediaType) },
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }
                    item(key = "strip") {
                        if (state.items.isNotEmpty()) {
                            DayStrip(
                                days = state.stripDays,
                                today = state.today,
                                selected = state.selectedDay,
                                counts = state.countsByDay,
                                onSelect = { viewModel.selectDay(if (it == state.selectedDay) null else it) }
                            )
                        }
                    }

                    if (showPartialFailure) {
                        item(key = "partial") {
                            Text(
                                text = stringResource(R.string.upcoming_some_missing),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }

                    sections.forEach { section ->
                        item(key = "day:${section.day}") {
                            SectionHeading(
                                text = section.day?.let { CalendarFormat.dayHeading(it, state.today) }
                                    ?: stringResource(R.string.calendar_out_now)
                            )
                        }
                        items(section.items, key = { it.key }) { item ->
                            AgendaRow(
                                item = item,
                                today = state.today,
                                reminded = item.tmdbId in state.remindedMovies,
                                onOpen = { onOpenDetails(item.tmdbId, item.mediaType) },
                                onPlay = { onPlay(item) },
                                onToggleReminder = { viewModel.toggleMovieReminder(item) },
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp)
                            )
                        }
                    }

                    if (state.isLoading) {
                        item(key = "loading") { ListSkeleton(Modifier.padding(top = 12.dp)) }
                    }
                    if (!state.isLoading && sections.isEmpty()) {
                        item(key = "empty") {
                            EmptyCalendar(
                                state = state,
                                onRetry = viewModel::retry,
                                onOpenSuggestion = { onOpenDetails(it.id, "tv") }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SectionHeading(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.ExtraBold,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier
            .padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 6.dp)
            .semantics { heading() }
    )
}

@Composable
internal fun episodeLine(item: UpcomingItem): String? {
    val code = item.season?.let { season -> stringResource(R.string.episode_in_words, season, item.episode ?: 0) }
    return code
}
