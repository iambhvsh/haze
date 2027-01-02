package `in`.iambhvsh.haze.presentation.details

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.remote.model.AnimeDetailsDto
import `in`.iambhvsh.haze.data.remote.model.VideoDto
import `in`.iambhvsh.haze.domain.model.BrowseGenre
import `in`.iambhvsh.haze.domain.model.DownloadStatus
import `in`.iambhvsh.haze.presentation.components.ArtworkTheme
import `in`.iambhvsh.haze.presentation.components.ShareTint
import `in`.iambhvsh.haze.presentation.components.TitlePreviews
import `in`.iambhvsh.haze.presentation.components.bottomContentPadding
import `in`.iambhvsh.haze.presentation.components.overSharedArtwork
import `in`.iambhvsh.haze.presentation.components.rememberSharedArtwork
import `in`.iambhvsh.haze.ui.theme.ArtworkBehindStatusBar
import `in`.iambhvsh.haze.ui.theme.LocalAmoledBlack

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DetailsScreen(
    mediaType: String,
    onBackClick: () -> Unit,
    onPlayClick: (season: Int, episode: Int) -> Unit,
    onOpenDownloads: () -> Unit = {},
    onOpenTitle: (id: Int, mediaType: String) -> Unit = { _, _ -> },
    onOpenPerson: (personId: Int) -> Unit = {},
    onOpenGenre: (BrowseGenre) -> Unit = {},
    viewModel: DetailsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val isSaved by viewModel.isWatchLater.collectAsState()
    val episodeDownloads by viewModel.episodeDownloads.collectAsState()
    val episodeProgress by viewModel.episodeProgress.collectAsState()
    val resumeTarget by viewModel.resumeTarget.collectAsState()
    val titleWatched by viewModel.titleWatched.collectAsState()
    val titleWatchedBusy by viewModel.titleWatchedBusy.collectAsState()
    val lists by viewModel.lists.collectAsState()
    val memberOf by viewModel.memberOf.collectAsState()
    val remindable by viewModel.remindable.collectAsState()
    val reminderSet by viewModel.reminderSet.collectAsState()
    val rating by viewModel.rating.collectAsState()
    var showListSheet by remember { mutableStateOf(false) }
    var confirmUnwatched by remember { mutableStateOf(false) }
    var openTrailer by remember { mutableStateOf<VideoDto?>(null) }
    val playTrailer: (VideoDto) -> Unit = { video ->
        viewModel.pauseForTrailer()
        openTrailer = video
    }
    openTrailer?.let { video -> TrailerPlayerDialog(video, onDismiss = { openTrailer = null }) }
    val downloadOptions by viewModel.downloadOptions.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        viewModel.messages.collect { snackbar.showSnackbar(it) }
    }
    val latestEpisode by viewModel.latestEpisode.collectAsState()
    var showAllEpisodes by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val titleArt by viewModel.titleArt.collectAsState()
    // What the tapped card knew: enough for a first frame while the rest is on its way.
    val preview = remember { TitlePreviews.find(mediaType, viewModel.animeId) }
    val origin by rememberSaveable { mutableStateOf(preview?.origin) }
    val artwork = rememberSharedArtwork(origin)
    // Hidden over the artwork, solid once the title in it has scrolled away.
    val barShown: () -> Float = {
        val hero = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == "hero" }
        when {
            listState.layoutInfo.totalItemsCount == 0 -> 0f
            hero == null -> 1f
            else -> ((-hero.offset / hero.size.toFloat() - 0.62f) / 0.18f).coerceIn(0f, 1f)
        }
    }
    val overArtwork by remember { derivedStateOf { barShown() < 0.5f } }
    val context = LocalContext.current
    val resources = LocalResources.current
    val share: () -> Unit = {
        (uiState as? DetailsUiState.Success)?.details?.let { details ->
            val send = Intent(Intent.ACTION_SEND)
                .setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, "${details.name}\nhttps://www.themoviedb.org/$mediaType/${details.id}")
            context.startActivity(Intent.createChooser(send, resources.getString(R.string.share_title, details.name)))
        }
    }

    val loaded = uiState as? DetailsUiState.Success
    val details = loaded?.details
    val name = details?.name ?: preview?.title
    val poster = details?.posterPath ?: preview?.posterPath
    val backdrop = details?.backdropPath ?: preview?.backdropPath
    val isMovie = mediaType == "movie"
    ArtworkBehindStatusBar(name != null && overArtwork)

    ArtworkTheme(poster ?: backdrop) {
        val background = MaterialTheme.colorScheme.background
        val glow = lerp(background, MaterialTheme.colorScheme.primaryContainer, if (LocalAmoledBlack.current) 0.28f else 0.55f)
        val heroHeight = detailsHeroHeight
        val wash: DrawScope.() -> Unit = {
            // The poster's colour, strongest behind the title and gone by the episodes.
            val hero = heroHeight.toPx()
            val end = hero + 560.dp.toPx()
            val top = when (listState.firstVisibleItemIndex) {
                0 -> -listState.firstVisibleItemScrollOffset.toFloat()
                else -> listState.layoutInfo.visibleItemsInfo.firstOrNull()?.let { it.offset - end * 0.75f } ?: -end
            }
            if (top + end > 0f) {
                drawRect(Brush.verticalGradient(0f to glow, hero / end to glow, 1f to glow.copy(alpha = 0f), startY = top, endY = top + end))
            }
        }
        ShareTint(wash)
        Box(Modifier.fillMaxSize().background(background).drawBehind(wash)) {
            val state = uiState
            if (name == null) {
                if (state is DetailsUiState.Error) DetailsError(viewModel::loadDetails, Modifier.align(Alignment.Center)) else DetailsSkeleton()
            } else {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val wide = maxWidth >= WIDE_MIN_WIDTH
                    val episodeColumns = if (maxWidth >= TWO_COLUMN_EPISODES_MIN_WIDTH) 2 else 1
                    val trailers = details?.videos?.results.orEmpty()
                        .filter { it.site == "YouTube" && (it.type == "Trailer" || it.type == "Teaser") }
                    val activeDownloads = episodeDownloads.values.count { DownloadStatus.isActive(it.status) }
                    val main: @Composable (AnimeDetailsDto, Modifier) -> Unit = { loadedDetails, mainModifier ->
                        DetailsActionSection(
                            loaded, loadedDetails, isMovie, resumeTarget, isSaved, memberOf, episodeDownloads,
                            activeDownloads, titleWatched, titleWatchedBusy, trailers, onPlayClick,
                            onShowListSheet = { showListSheet = true }, onOpenDownloads = onOpenDownloads,
                            onConfirmUnwatched = { confirmUnwatched = true }, onPlayTrailer = playTrailer,
                            viewModel = viewModel, modifier = mainModifier
                        )
                    }
                    val about: @Composable (AnimeDetailsDto, Modifier) -> Unit = { loadedDetails, aboutModifier ->
                        Column(aboutModifier) {
                            if (loadedDetails.overview.isNotBlank()) Overview(loadedDetails.overview)
                            TitleLinks(loadedDetails, onOpenGenre, onOpenPerson, Modifier.padding(top = 8.dp))
                        }
                    }
                    LazyColumn(state = listState, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = bottomContentPadding)) {
                        item(key = "hero") {
                            DetailsHero(
                                name = name, posterPath = poster, backdropPath = backdrop, art = titleArt,
                                details = details, isMovie = isMovie, artwork = artwork,
                                toCard = origin?.startsWith("hero/") == false, wide = wide,
                                scrolled = { if (listState.firstVisibleItemIndex == 0) listState.firstVisibleItemScrollOffset.toFloat() else 0f }
                            )
                        }
                        when {
                            state is DetailsUiState.Error -> item(key = "error") { DetailsError(viewModel::loadDetails) }
                            loaded == null || details == null -> item(key = "loading") { DetailsBodySkeleton() }
                            else -> {
                                if (wide) {
                                    item(key = "main") {
                                        Row(horizontalArrangement = Arrangement.spacedBy(32.dp), modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 8.dp)) {
                                            main(details, Modifier.weight(1f))
                                            about(details, Modifier.weight(1f))
                                        }
                                    }
                                } else {
                                    item(key = "main") { main(details, Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp)) }
                                    item(key = "about") { about(details, Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp)) }
                                }
                                val next = details.nextEpisodeToAir?.takeIf { !isMovie && it.airDate != null }
                                if (next != null || remindable || reminderSet) {
                                    item(key = "next-airing") {
                                        ComingUpCard(
                                            title = stringResource(if (next != null) R.string.next_episode_coming else if (isMovie) R.string.movie_coming else R.string.series_coming),
                                            detail = if (next != null) {
                                                stringResource(R.string.next_episode_when, friendlyDate(next.airDate.orEmpty()), next.seasonNumber, next.episodeNumber)
                                            } else {
                                                details.date.takeIf { it.isNotBlank() }?.let { friendlyDate(it) } ?: stringResource(R.string.no_date_yet)
                                            },
                                            showBell = remindable || reminderSet, bellOn = reminderSet, onBell = viewModel::toggleReminder,
                                            modifier = Modifier.widthIn(max = 720.dp).padding(start = 16.dp, end = 16.dp, top = 20.dp)
                                        )
                                    }
                                }
                                if (!isMovie && !details.seasons.isNullOrEmpty()) {
                                    episodeItems(loaded, episodeColumns, resumeTarget?.let { it.season to it.episode }, episodeProgress, episodeDownloads, latestEpisode, { showAllEpisodes = true }, viewModel, onPlayClick)
                                }
                                detailsLowerItems(
                                    details = details,
                                    isMovie = isMovie,
                                    mediaType = mediaType,
                                    animeId = viewModel.animeId,
                                    rating = rating,
                                    trailers = trailers,
                                    onRate = viewModel::rate,
                                    onOpenPerson = onOpenPerson,
                                    onPlayTrailer = playTrailer,
                                    onOpenTitle = onOpenTitle
                                )
                            }
                        }
                    }
                }
            }
            DetailsTopBar(name.orEmpty(), if (name == null) { { 0f } } else barShown, onBackClick, share.takeIf { details != null }, Modifier.overSharedArtwork(artwork))
            SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(16.dp))
        }
    }

    DetailsDialogs(
        loaded, details?.name, poster ?: backdrop, showListSheet, confirmUnwatched, showAllEpisodes,
        lists, memberOf, isSaved, resumeTarget, episodeProgress, episodeDownloads, downloadOptions,
        viewModel, onPlayClick, { showListSheet = false }, { confirmUnwatched = false }, { showAllEpisodes = false }
    )
}

/** From here Details uses the backdrop hero; below it, the phone layout. */
private val WIDE_MIN_WIDTH = 600.dp

/** Episode cards go two to a row from here. */
private val TWO_COLUMN_EPISODES_MIN_WIDTH = 900.dp
