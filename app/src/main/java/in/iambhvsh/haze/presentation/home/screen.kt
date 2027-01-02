package `in`.iambhvsh.haze.presentation.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalResources
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.remote.model.AnimeDto
import `in`.iambhvsh.haze.data.settings.HomeRows
import `in`.iambhvsh.haze.domain.model.Profile
import `in`.iambhvsh.haze.domain.model.WatchProgress
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import `in`.iambhvsh.haze.presentation.components.OnReselect
import `in`.iambhvsh.haze.presentation.components.ShareTint
import `in`.iambhvsh.haze.presentation.components.ShelfHeader
import `in`.iambhvsh.haze.presentation.components.bottomContentPadding
import `in`.iambhvsh.haze.ui.theme.ArtworkBehindStatusBar
import kotlinx.coroutines.launch

private enum class HomeHelp { PICK, TIME }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HomeScreen(
    onAnimeClick: (id: Int, mediaType: String) -> Unit,
    onResume: (WatchProgress) -> Unit,
    onPlay: (mediaType: String, id: Int) -> Unit,
    onOpenDetails: (mediaType: String, id: Int) -> Unit,
    onOpenDownloads: () -> Unit,
    profile: Profile? = null,
    onSwitchProfile: () -> Unit = {},
    onCover: (Boolean) -> Unit = {},
    somethingPlaying: Boolean = false,
    scrollToTop: Long = 0L,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val continueWatching by viewModel.continueWatching.collectAsState()
    val leftToWatch by viewModel.leftToWatch.collectAsState()
    val matches by viewModel.matches.collectAsState()
    val rowOrder by viewModel.rowOrder.collectAsState()
    val heroArt by viewModel.heroArt.collectAsState()
    val open: (AnimeDto) -> Unit = { onAnimeClick(it.id, it.kind) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val listState = rememberLazyListState()
    var help by rememberSaveable { mutableStateOf<HomeHelp?>(null) }
    val latestCover by rememberUpdatedState(onCover)
    DisposableEffect(help != null) {
        latestCover(help != null)
        onDispose { latestCover(false) }
    }
    val overHero by remember { derivedStateOf { listState.firstVisibleItemIndex == 0 } }
    ArtworkBehindStatusBar(overHero && help == null && (uiState as? HomeUiState.Success)?.hero?.isNotEmpty() == true)
    OnReselect(scrollToTop) { listState.animateScrollToItem(0) }
    val undoLabel = stringResource(R.string.action_undo)
    val resources = LocalResources.current
    val hide: (AnimeDto) -> Unit = { anime ->
        viewModel.hideTitle(anime)
        scope.launch {
            val result = snackbarHostState.showSnackbar(
                message = resources.getString(R.string.home_hidden, anime.name),
                actionLabel = undoLabel,
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) viewModel.unhideTitle(anime)
        }
    }
    val onKidsTap: () -> Unit = {
        scope.launch { snackbarHostState.showSnackbar(resources.getString(R.string.home_hold_avatar_kids)) }
    }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        when (val state = uiState) {
            HomeUiState.Loading -> HomeSkeleton()
            is HomeUiState.Error -> HomeError(onRetry = { viewModel.loadData() }, onOpenDownloads = onOpenDownloads)
            is HomeUiState.Success -> {
                val pager = rememberPagerState { state.hero.size }
                val scrolled: () -> Float = {
                    if (listState.firstVisibleItemIndex == 0) listState.firstVisibleItemScrollOffset.toFloat() else HERO_GONE
                }
                val refresh = rememberPullToRefreshState()
                PullToRefreshBox(
                    isRefreshing = state.isRefreshing,
                    onRefresh = viewModel::refresh,
                    state = refresh,
                    indicator = {
                        PullToRefreshDefaults.LoadingIndicator(
                            state = refresh,
                            isRefreshing = state.isRefreshing,
                            modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding()
                        )
                    },
                    modifier = Modifier.fillMaxSize().then(
                        if (state.hero.isEmpty()) Modifier else {
                            val glow = heroGlow(state.hero, pager, scrolled)
                            ShareTint(glow)
                            Modifier.drawBehind(glow)
                        }
                    )
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = bottomContentPadding)
                    ) {
                        item(key = "hero") {
                            Box {
                                if (state.hero.isNotEmpty()) {
                                    HomeHero(
                                        items = state.hero,
                                        art = heroArt,
                                        pager = pager,
                                        progress = continueWatching,
                                        scrolled = scrolled,
                                        onOpen = open,
                                        onPlay = { item, progress -> if (progress != null) onResume(progress) else onPlay(item.kind, item.id) }
                                    )
                                }
                                HomeTopBar(profile, onSwitchProfile, onKidsTap)
                            }
                        }
                        val railsByKey = state.rails.associateBy { it.key }
                        val shown = rowOrder.filter { key ->
                            when (key) {
                                HomeRows.CONTINUE_WATCHING -> continueWatching.isNotEmpty()
                                HomeRows.TOP_MATCHES -> matches.isNotEmpty()
                                else -> key in railsByKey
                            }
                        }
                        shown.forEachIndexed { index, key ->
                            when (key) {
                                HomeRows.CONTINUE_WATCHING -> item(key = key) {
                                    ShelfHeader(stringResource(R.string.home_pick_up), top = 24.dp)
                                    ContinueWatchingRail(
                                        items = continueWatching,
                                        left = leftToWatch,
                                        onResume = onResume,
                                        onOpenDetails = { onOpenDetails(it.mediaType, it.tmdbId) },
                                        onRemove = viewModel::removeFromContinueWatching
                                    )
                                }
                                HomeRows.TOP_MATCHES -> item(key = key) {
                                    ShelfHeader(stringResource(R.string.home_for_you))
                                    MatchRail(matches = matches, onOpen = open)
                                }
                                else -> railsByKey[key]?.let { rail ->
                                    item(key = rail.key) {
                                        ShelfHeader(rail.title)
                                        when (rail.style) {
                                            RailStyle.RANKED -> RankedRail(rail.key, rail.items, open, hide)
                                            RailStyle.LANDSCAPE -> LandscapeRail(rail.items, open, hide)
                                            RailStyle.POSTER -> PosterRail(rail.key, rail.items, open, hide)
                                        }
                                    }
                                }
                            }
                            if (index == 0) {
                                item(key = "choose-for-me") {
                                    ChooseForMe(
                                        onPick = { help = HomeHelp.PICK },
                                        onTime = { help = HomeHelp.TIME },
                                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 28.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                AnimatedVisibility(
                    visible = help == HomeHelp.PICK,
                    enter = fadeIn(ExpressiveMotion.finiteEffectsSpec()) + scaleIn(ExpressiveMotion.finiteEffectsSpec(), initialScale = 0.94f),
                    exit = fadeOut(ExpressiveMotion.finiteEffectsSpec())
                ) {
                    PickForMe(
                        pool = remember(state) { (state.hero + state.rails.flatMap { it.items }).distinctBy { it.titleKey } },
                        favourites = remember(matches) { matches.map { it.item } },
                        clearance = if (somethingPlaying) 104.dp else 0.dp,
                        onPlay = { onPlay(it.kind, it.id) },
                        onOpen = open,
                        onClose = { help = null }
                    )
                }
                AnimatedVisibility(
                    visible = help == HomeHelp.TIME,
                    enter = fadeIn(ExpressiveMotion.finiteEffectsSpec()) + scaleIn(ExpressiveMotion.finiteEffectsSpec(), initialScale = 0.94f),
                    exit = fadeOut(ExpressiveMotion.finiteEffectsSpec())
                ) {
                    TimeToSpare(
                        started = continueWatching,
                        left = leftToWatch,
                        clearance = if (somethingPlaying) 104.dp else 0.dp,
                        onResume = onResume,
                        onOpen = open,
                        onClose = { help = null }
                    )
                }
            }
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = bottomContentPadding)
        )
    }
}
