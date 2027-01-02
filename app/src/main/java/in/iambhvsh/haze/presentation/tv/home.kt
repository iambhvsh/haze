package `in`.iambhvsh.haze.presentation.tv

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.remote.model.AnimeDto
import `in`.iambhvsh.haze.domain.model.WatchProgress
import `in`.iambhvsh.haze.presentation.home.HomeUiState
import `in`.iambhvsh.haze.presentation.home.HomeViewModel
import kotlinx.coroutines.flow.debounce
import kotlin.time.Duration.Companion.milliseconds

internal sealed interface HomeFocus {
    data class Title(val item: AnimeDto) : HomeFocus
    data class Resume(val progress: WatchProgress) : HomeFocus
}

private fun AnimeDto.tvMediaType(): String = mediaType ?: if (isMovie) "movie" else "tv"

@OptIn(ExperimentalFoundationApi::class, kotlinx.coroutines.FlowPreview::class)
@Composable
fun TvHomeScreen(
    onOpenTitle: (mediaType: String, id: Int) -> Unit,
    onPlay: (mediaType: String, id: Int, season: Int, episode: Int) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val continueWatching by viewModel.continueWatching.collectAsState()

    when (val state = uiState) {
        HomeUiState.Loading -> TvLoading()
        is HomeUiState.Error -> TvErrorState(onRetry = viewModel::refresh)
        is HomeUiState.Success -> {
            val featured = remember(state.hero) { state.hero.firstOrNull { it.backdropPath != null } }
            val reducedMotion = LocalTvReducedMotion.current
            val lowPerf = LocalTvLowPerf.current
            var focus by remember { mutableStateOf<HomeFocus?>(null) }
            // Moving quickly along a row should not flash every backdrop on the way.
            val debounceMs = if (lowPerf) 280L else 180L
            val shown by produceState<HomeFocus?>(featured?.let { HomeFocus.Title(it) }, featured, debounceMs) {
                snapshotFlow { focus ?: featured?.let { HomeFocus.Title(it) } }
                    .debounce(debounceMs.milliseconds)
                    .collect { value = it }
            }
            val featuredProgress = featured?.let { hero -> continueWatching.firstOrNull { it.tmdbId == hero.id } }

            val playRequester = remember { FocusRequester() }
            LaunchedEffect(Unit) { runCatching { playRequester.requestFocus() } }

            BoxWithConstraints(modifier.fillMaxSize()) {
                val panelHeight = maxHeight * 0.5f
                TvBackdrop(
                    url = shown.backdropUrl(lowPerf = lowPerf),
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.78f)
                        .align(Alignment.TopEnd)
                )
                TvBackdropScrims()

                Column(Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(panelHeight)
                            .padding(start = TvLayout.ContentStart, end = TvLayout.ContentEnd, bottom = 12.dp),
                        contentAlignment = Alignment.BottomStart
                    ) {
                        Column {
                            InfoPanel(shown)
                            if (featured != null) {
                                // Keep hidden buttons focusable so Up from the first row restores them.
                                val buttonsAlpha = if (reducedMotion) {
                                    if (focus == null) 1f else 0f
                                } else {
                                    animateFloatAsState(if (focus == null) 1f else 0f, label = "buttons").value
                                }
                                Spacer(Modifier.height(16.dp))
                                FeaturedButtons(
                                    progress = featuredProgress,
                                    playRequester = playRequester,
                                    modifier = Modifier
                                        .alpha(buttonsAlpha)
                                        .onFocusChanged { if (it.hasFocus) focus = null },
                                    onPlay = {
                                        val progress = featuredProgress
                                        if (progress != null) {
                                            onPlay(progress.mediaType, progress.tmdbId, progress.season, progress.episode)
                                        } else {
                                            onPlay(featured.tvMediaType(), featured.id, 1, 1)
                                        }
                                    },
                                    onDetails = { onOpenTitle(featured.tvMediaType(), featured.id) }
                                )
                            }
                        }
                    }

                    val headerSpace = with(LocalDensity.current) { 40.dp.toPx() }
                    val rowPivot = remember(headerSpace) { tvRowPivot(headerSpace) }
                    val defaultSpec = LocalBringIntoViewSpec.current
                    CompositionLocalProvider(LocalBringIntoViewSpec provides rowPivot) {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentPadding = PaddingValues(bottom = 48.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (continueWatching.isNotEmpty()) {
                                item(key = "continue") {
                                    // Rows scroll sideways the usual way; only the column pivots.
                                    CompositionLocalProvider(LocalBringIntoViewSpec provides defaultSpec) {
                                        TvRail(title = stringResource(R.string.home_continue_watching)) {
                                            items(continueWatching, key = { "cw:${it.mediaType}:${it.tmdbId}" }) { progress ->
                                                ContinueCard(
                                                    progress = progress,
                                                    onClick = {
                                                        onPlay(progress.mediaType, progress.tmdbId, progress.season, progress.episode)
                                                    },
                                                    onFocused = { focus = HomeFocus.Resume(progress) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            items(state.rails.filter { it.items.isNotEmpty() }, key = { "rail:${it.key}" }) { rail ->
                                CompositionLocalProvider(LocalBringIntoViewSpec provides defaultSpec) {
                                    TitleRail(
                                        rail = rail,
                                        onOpen = { onOpenTitle(it.tvMediaType(), it.id) },
                                        onFocused = { focus = HomeFocus.Title(it) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
