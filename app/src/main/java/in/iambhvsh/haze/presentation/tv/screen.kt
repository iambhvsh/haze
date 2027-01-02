package `in`.iambhvsh.haze.presentation.tv

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.remote.model.distinctTitles
import `in`.iambhvsh.haze.data.remote.model.listKey
import `in`.iambhvsh.haze.presentation.details.DetailsUiState
import `in`.iambhvsh.haze.presentation.details.DetailsViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
@Composable
fun TvDetailsScreen(
    mediaType: String,
    animeId: Int,
    onPlay: (season: Int, episode: Int) -> Unit,
    onOpenTitle: (mediaType: String, id: Int) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DetailsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val isSaved by viewModel.isWatchLater.collectAsState()
    val resumeTarget by viewModel.resumeTarget.collectAsState()
    val episodeProgress by viewModel.episodeProgress.collectAsState()
    val latestEpisode by viewModel.latestEpisode.collectAsState()
    val episodeJump by viewModel.episodeJump.collectAsState()

    when (val state = uiState) {
        DetailsUiState.Loading -> TvLoading()
        is DetailsUiState.Error -> TvErrorState(onRetry = viewModel::loadDetails)
        is DetailsUiState.Success -> {
            val details = state.details
            val isMovie = mediaType == "movie"
            val playRequester = remember { FocusRequester() }
            LaunchedEffect(details.id) { runCatching { playRequester.requestFocus() } }

            val seasons = remember(details) { details.seasons.orEmpty().filter { it.seasonNumber > 0 } }
            val episodes = state.selectedSeasonDetails?.episodes.orEmpty()
            val selectedSeason = state.selectedSeasonDetails?.seasonNumber ?: resumeTarget?.season ?: details.firstPlayableSeason()
            val recommendations = details.recommendations?.results.orEmpty().filter { it.posterPath != null }

            BoxWithConstraints(modifier.fillMaxSize()) {
                TvBackdrop(url = (details.backdropPath ?: details.posterPath)?.let { "$TV_BACKDROP_BASE$it" }, modifier = Modifier.fillMaxSize())
                TvBackdropScrims()

                val listState = rememberLazyListState()
                val scope = rememberCoroutineScope()
                val headerSpace = with(LocalDensity.current) { 48.dp.toPx() }
                val rowPivot = remember(headerSpace) { tvRowPivot(headerSpace) }
                CompositionLocalProvider(LocalBringIntoViewSpec provides rowPivot) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 48.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item(key = "header") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(maxHeight - 176.dp)
                                    .padding(start = TvLayout.PageStart, end = TvLayout.ContentEnd)
                                    .onFocusChanged { if (it.hasFocus) scope.launch { listState.animateScrollToItem(0) } },
                                contentAlignment = Alignment.CenterStart
                            ) {
                                DetailsHeader(
                                    details = details,
                                    isMovie = isMovie,
                                    isSaved = isSaved,
                                    resumeTarget = resumeTarget,
                                    playRequester = playRequester,
                                    onPlay = {
                                        val resume = resumeTarget
                                        if (resume != null) onPlay(resume.season, resume.episode) else onPlay(details.firstPlayableSeason(), 1)
                                    },
                                    onToggleSaved = viewModel::toggleWatchLater
                                )
                            }
                        }

                        val latest = latestEpisode
                        val showLatest = latest != null && (seasons.size > 1 || latest.episodeNumber > 12)
                        if (!isMovie && (seasons.size > 1 || showLatest)) {
                            item(key = "seasons") {
                                val seasonRowState = rememberLazyListState()
                                LaunchedEffect(selectedSeason) {
                                    val index = seasons.indexOfFirst { it.seasonNumber == selectedSeason }
                                    if (index >= 0) seasonRowState.scrollToItem(index + if (showLatest) 1 else 0)
                                }
                                var pendingSeason by remember { mutableStateOf<Int?>(null) }
                                LaunchedEffect(pendingSeason) {
                                    val target = pendingSeason ?: return@LaunchedEffect
                                    if (target == selectedSeason) return@LaunchedEffect
                                    delay(450.milliseconds)
                                    viewModel.loadSeason(target)
                                }
                                LazyRow(
                                    state = seasonRowState,
                                    modifier = Modifier.focusRestorer(),
                                    contentPadding = PaddingValues(start = TvLayout.PageStart - 12.dp, end = TvLayout.ContentEnd, top = 4.dp, bottom = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (showLatest) {
                                        item(key = "latest") {
                                            SeasonTab(
                                                label = stringResource(R.string.details_latest) + "  " + stringResource(R.string.li_episode_code, latest.seasonNumber, latest.episodeNumber),
                                                selected = false,
                                                icon = Icons.Default.NewReleases,
                                                onFocused = {},
                                                onClick = viewModel::jumpToLatest
                                            )
                                        }
                                    }
                                    items(seasons, key = { "season:${it.seasonNumber}" }) { season ->
                                        SeasonTab(
                                            label = stringResource(R.string.details_season, season.seasonNumber),
                                            selected = season.seasonNumber == selectedSeason,
                                            onFocused = { pendingSeason = season.seasonNumber },
                                            onClick = { viewModel.loadSeason(season.seasonNumber) }
                                        )
                                    }
                                }
                            }
                        }

                        if (!isMovie && episodes.isNotEmpty()) {
                            item(key = "episodes:$selectedSeason") {
                                val episodeRowState = rememberLazyListState()
                                LaunchedEffect(episodes, episodeJump) {
                                    val jump = episodeJump
                                    val target = when {
                                        jump != null && jump.first == selectedSeason -> jump.second
                                        resumeTarget?.season == selectedSeason -> resumeTarget?.episode
                                        else -> null
                                    }
                                    val index = episodes.indexOfFirst { it.episodeNumber == target }
                                    if (index > 0) episodeRowState.scrollToItem(index)
                                    if (jump != null && jump.first == selectedSeason) viewModel.consumeEpisodeJump()
                                }
                                TvRail(title = stringResource(R.string.details_episodes), start = TvLayout.PageStart, state = episodeRowState) {
                                    items(episodes, key = { "ep:${it.seasonNumber}:${it.episodeNumber}" }) { episode ->
                                        TvEpisodeCard(episode, episodeProgress[episode.seasonNumber to episode.episodeNumber]) {
                                            onPlay(episode.seasonNumber, episode.episodeNumber)
                                        }
                                    }
                                }
                            }
                        }

                        if (recommendations.isNotEmpty()) {
                            item(key = "more") {
                                TvRail(title = stringResource(R.string.details_more_like_this), start = TvLayout.PageStart) {
                                    items(recommendations.distinctTitles(mediaType), key = { "rec:${it.listKey(mediaType)}" }) { item ->
                                        TvPosterCard(title = item.name, posterPath = item.posterPath, onClick = { onOpenTitle(item.mediaType ?: mediaType, item.id) })
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
