package `in`.iambhvsh.haze.presentation.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.remote.model.AnimeDetailsDto
import `in`.iambhvsh.haze.data.remote.model.EpisodeDto
import `in`.iambhvsh.haze.domain.model.VideoServer
import `in`.iambhvsh.haze.presentation.components.ExpressiveBackButton
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import `in`.iambhvsh.haze.presentation.tv.TV_BACKDROP_BASE
import `in`.iambhvsh.haze.presentation.tv.TvPlayerLoading
import `in`.iambhvsh.haze.presentation.tv.TvPlayerLoadingStatus
import `in`.iambhvsh.haze.ui.theme.onScrim

@Composable
internal fun TvLoadingOverlay(
    mediaType: String,
    localMediaId: Long?,
    season: Int,
    episode: Int,
    playerTitle: String,
    mediaDetails: AnimeDetailsDto?,
    currentEpisode: EpisodeDto?,
    isResolvingLocalUri: Boolean,
    serversState: ServersState,
    activeServer: VideoServer?,
    onChooseSource: () -> Unit,
    onRetry: () -> Unit
) {
    val isMovie = mediaType == "movie" || localMediaId != null
    val runtime = if (isMovie) mediaDetails?.runtime else currentEpisode?.runtime
    val rating = (if (isMovie) mediaDetails?.voteAverage else currentEpisode?.voteAverage)
        ?.takeIf { it > 0 }
    TvPlayerLoading(
        showName = mediaDetails?.name.takeIf { !isMovie },
        title = if (isMovie) playerTitle else {
            currentEpisode?.name ?: stringResource(R.string.misc_episode_number, episode)
        },
        meta = listOfNotNull(
            if (isMovie) mediaDetails?.date?.take(4)?.takeIf { it.isNotBlank() }
            else stringResource(R.string.li_episode_code, season, episode),
            runtime?.let { stringResource(R.string.misc_runtime_min, it) },
            rating?.let { "★ %.1f".format(it) }
        ).joinToString("  ·  "),
        overview = (if (isMovie) mediaDetails?.overview else currentEpisode?.overview)
            ?.takeIf { it.isNotBlank() } ?: mediaDetails?.overview,
        imageUrl = (currentEpisode?.stillPath?.takeIf { !isMovie } ?: mediaDetails?.backdropPath)
            ?.let { "$TV_BACKDROP_BASE$it" },
        status = if (isResolvingLocalUri) TvPlayerLoadingStatus.OpeningOffline else when (serversState) {
            is ServersState.Resolving -> TvPlayerLoadingStatus.Searching(
                found = serversState.servers.size,
                checked = serversState.completedProviders,
                total = serversState.totalProviders
            )
            // A picked source is only waiting for the saved position.
            is ServersState.Ready -> if (activeServer == null) {
                TvPlayerLoadingStatus.ChooseSource
            } else {
                TvPlayerLoadingStatus.Preparing
            }
            is ServersState.Empty -> TvPlayerLoadingStatus.NothingFound
            ServersState.Idle -> TvPlayerLoadingStatus.Preparing
        },
        onChooseSource = onChooseSource,
        onRetry = onRetry
    )
}

@kotlin.OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun PlayerLoadingOverlay(
    backdropPath: String?,
    playerTitle: String,
    playerSubtitle: String,
    serversState: ServersState,
    activeServer: VideoServer?,
    isFullscreen: Boolean,
    onRetry: () -> Unit,
    onChooseSource: () -> Unit,
    onBackClick: () -> Unit
) {
    Box(Modifier.fillMaxSize()) {
        // Resolution / Loading Overlay (Cinematic)
        Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.scrim)
            ) {
                // Blurred Backdrop
                // Hoisted: draw blocks aren't composable and can't read the theme.
                val backdropScrim = MaterialTheme.colorScheme.scrim
                if (backdropPath != null) {
                    AsyncImage(
                        model = "https://image.tmdb.org/t/p/w1280$backdropPath",
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxSize()
                            .blur(20.dp)
                            .drawWithContent {
                                drawContent()
                                drawRect(
                                    brush = Brush.verticalGradient(
                                        colors = listOf(
                                            backdropScrim.copy(alpha = 0.5f),
                                            backdropScrim.copy(alpha = 0.8f)
                                        )
                                    ),
                                    blendMode = BlendMode.SrcOver
                                )
                            },
                        contentScale = ContentScale.Crop,
                        alpha = 0.7f
                    )
                }

                // Centered loading content. Inline it has to fit a 16:9 box about
                // 200dp tall, so type and spacing stay compact there.
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 64.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (isFullscreen) 12.dp else 6.dp)
                ) {
                    if (serversState !is ServersState.Empty) {
                        LoadingIndicator(
                            modifier = Modifier.size(if (isFullscreen) 72.dp else 52.dp),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = playerTitle,
                        color = MaterialTheme.colorScheme.onScrim,
                        style = if (isFullscreen) {
                            MaterialTheme.typography.headlineSmall
                        } else {
                            MaterialTheme.typography.titleMedium
                        },
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (playerSubtitle.isNotEmpty()) {
                        Text(
                            text = playerSubtitle,
                            color = MaterialTheme.colorScheme.onScrim.copy(alpha = 0.7f),
                            style = if (isFullscreen) {
                                MaterialTheme.typography.titleSmall
                            } else {
                                MaterialTheme.typography.bodySmall
                            },
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = stringResource(
                            when (serversState) {
                                is ServersState.Empty -> R.string.watch_not_found
                                is ServersState.Ready -> if (activeServer == null) R.string.watch_pick else R.string.watch_starting
                                is ServersState.Resolving -> R.string.watch_looking
                                ServersState.Idle -> R.string.watch_starting
                            }
                        ),
                        color = MaterialTheme.colorScheme.onScrim.copy(alpha = 0.8f),
                        style = if (isFullscreen) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                    (serversState as? ServersState.Resolving)?.takeIf { it.totalProviders > 0 }?.let { looking ->
                        val done by animateFloatAsState(looking.completedProviders.toFloat() / looking.totalProviders, ExpressiveMotion.effectsSpec(), label = "Looking")
                        LinearWavyProgressIndicator(
                            progress = { done },
                            trackColor = MaterialTheme.colorScheme.onScrim.copy(alpha = 0.24f),
                            modifier = Modifier.padding(top = 4.dp).width(if (isFullscreen) 220.dp else 160.dp)
                        )
                    }
                    if (serversState is ServersState.Empty) {
                        Button(
                            onClick = onRetry,
                            shapes = ButtonDefaults.shapes()
                        ) {
                            Text(stringResource(R.string.action_try_again))
                        }
                    } else if (serversState is ServersState.Ready && activeServer == null) {
                        Button(
                            onClick = onChooseSource,
                            shapes = ButtonDefaults.shapes()
                        ) {
                            Text(stringResource(R.string.watch_choose))
                        }
                    }
                }

                // Back button
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(if (isFullscreen) 16.dp else 12.dp)
                ) {
                    ExpressiveBackButton(
                        onClick = onBackClick,
                        containerColor = MaterialTheme.colorScheme.scrim.copy(alpha = 0.1f),
                        contentColor = MaterialTheme.colorScheme.onScrim
                    )
                }
            }
    }
}
