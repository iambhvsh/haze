package `in`.iambhvsh.haze.presentation.details

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.local.entity.DownloadEntity
import `in`.iambhvsh.haze.data.remote.model.AiringEpisodeDto
import `in`.iambhvsh.haze.data.remote.model.AnimeDetailsDto
import `in`.iambhvsh.haze.data.remote.model.EpisodeDto
import `in`.iambhvsh.haze.domain.model.WatchProgress
import `in`.iambhvsh.haze.presentation.components.ShelfHeader
import `in`.iambhvsh.haze.presentation.components.SkeletonBox

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
internal fun LazyListScope.episodeItems(
    state: DetailsUiState.Success,
    columns: Int,
    nextUp: Pair<Int, Int>?,
    progress: Map<Pair<Int, Int>, WatchProgress>,
    downloads: Map<Pair<Int, Int>, DownloadEntity>,
    latest: AiringEpisodeDto?,
    onShowAll: () -> Unit,
    viewModel: DetailsViewModel,
    onPlay: (season: Int, episode: Int) -> Unit
) {
    val details = state.details
    val seasons = details.orderedSeasons().map { it.seasonNumber }
    val selected = state.failedSeason ?: state.selectedSeasonDetails?.seasonNumber
    // Swiping sideways across the episode list moves to the next or previous season.
    val swipe: @Composable () -> Modifier = {
        Modifier.seasonSwipe(
            onPrevious = {
                val index = seasons.indexOf(selected)
                if (index > 0) viewModel.loadSeason(seasons[index - 1])
            },
            onNext = {
                val index = seasons.indexOf(selected)
                if (index in 0 until seasons.lastIndex) viewModel.loadSeason(seasons[index + 1])
            }
        )
    }
    item(key = "episodes-header") {
        val long = (state.selectedSeasonDetails?.episodes?.size ?: 0) > LONG_SEASON
        ShelfHeader(stringResource(R.string.details_episodes), onMore = onShowAll.takeIf { long && state.failedSeason == null })
        val newest = latest?.takeIf {
            val key = it.seasonNumber to it.episodeNumber
            // In a short first season it is plainly in the list below.
            (seasons.size > 1 || it.episodeNumber > 12) && key != nextUp && progress[key]?.completed != true
        }
        if (newest != null) {
            NewestEpisodeCard(
                newest,
                onPlay = { onPlay(newest.seasonNumber, newest.episodeNumber) },
                modifier = Modifier.widthIn(max = 752.dp).padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
            )
        }
        SeasonPicker(details, selected, viewModel::loadSeason)
    }
    if (state.isLoadingEpisodes || (state.selectedSeasonDetails == null && state.failedSeason == null)) {
        items(4, key = { "episode-loading:$it" }) {
            SkeletonBox(
                Modifier.padding(horizontal = 16.dp, vertical = 5.dp).fillMaxWidth().height(if (it == 0) 260.dp else 98.dp).then(swipe()),
                shape = RoundedCornerShape(28.dp)
            )
        }
        return
    }
    val failed = state.failedSeason
    if (failed != null) {
        item(key = "episodes-failed") {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp, horizontal = 24.dp).then(swipe())
            ) {
                Text(
                    stringResource(R.string.episodes_failed_body),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                FilledTonalButton(onClick = { viewModel.loadSeason(failed) }, shapes = ButtonDefaults.shapes()) { Text(stringResource(R.string.action_try_again)) }
            }
        }
        return
    }
    val episodes = state.selectedSeasonDetails?.episodes.orEmpty()
    val released = episodes.filter { it.isReleased() }
    fun seen(episode: EpisodeDto) = progress[episode.seasonNumber to episode.episodeNumber]?.completed == true
    if (released.isNotEmpty()) {
        item(key = "season-watched") {
            val watched = released.count(::seen)
            SeasonProgress(watched, released.size, onToggleAll = { viewModel.setSeasonWatched(released, watched < released.size) })
        }
    }
    val featured = nextEpisode(released, nextUp, ::seen)
    // Hundreds of episodes would bury the cast and everything else below them.
    val long = episodes.size > LONG_SEASON
    val shown = if (long) episodeWindow(episodes, featured, if (columns == 1) 4 else 6) { it.isReleased() } else episodes
    val card: @Composable (EpisodeDto, Modifier) -> Unit = { episode, modifier ->
        EpisodeCard(
            episode = episode,
            progress = progress[episode.seasonNumber to episode.episodeNumber],
            download = downloads[episode.seasonNumber to episode.episodeNumber],
            featured = columns == 1 && episode.id == featured?.id,
            onPlay = { onPlay(episode.seasonNumber, episode.episodeNumber) },
            onDownload = { viewModel.downloadEpisodes(listOf(episode)) },
            onDownloadLongPress = { viewModel.openDownloadOptions(listOf(episode)) },
            onSetWatched = { viewModel.setWatched(episode, it) },
            modifier = modifier
        )
    }
    if (columns <= 1) {
        items(shown, key = { "episode:${it.id}" }) { episode ->
            Box(Modifier.animateItem().padding(horizontal = 16.dp, vertical = 5.dp).then(swipe())) { card(episode, Modifier.widthIn(max = 720.dp)) }
        }
    } else {
        // Wide screens: episode cards side by side instead of stretched rows.
        items(shown.chunked(columns), key = { "episodes:${it.first().id}" }) { row ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp).then(swipe())
            ) {
                row.forEach { card(it, Modifier.weight(1f)) }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
    if (long) {
        item(key = "all-episodes") {
            FilledTonalButton(
                onClick = onShowAll,
                shapes = ButtonDefaults.shapesFor(64.dp),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp).widthIn(max = 720.dp).fillMaxWidth().heightIn(min = 64.dp)
            ) {
                Text(stringResource(R.string.episodes_all, episodes.size), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** Seasons with episodes, specials last: the order the picker and the season swipe share. */
internal fun AnimeDetailsDto.orderedSeasons() = seasons.orEmpty()
    .filter { it.episodeCount > 0 }
    .sortedBy { if (it.seasonNumber == 0) Int.MAX_VALUE else it.seasonNumber }

/** A decided horizontal swipe (a fifth of the width) calls [onPrevious] (right) or [onNext] (left). */
@Composable
private fun Modifier.seasonSwipe(onPrevious: () -> Unit, onNext: () -> Unit): Modifier {
    val latestPrevious by rememberUpdatedState(onPrevious)
    val latestNext by rememberUpdatedState(onNext)
    val haptics = LocalHapticFeedback.current
    return pointerInput(Unit) {
        var travel = 0f
        detectHorizontalDragGestures(
            onDragStart = { travel = 0f },
            onDragEnd = {
                val threshold = size.width / 5f
                when {
                    travel < -threshold -> { haptics.performHapticFeedback(HapticFeedbackType.GestureEnd); latestNext() }
                    travel > threshold -> { haptics.performHapticFeedback(HapticFeedbackType.GestureEnd); latestPrevious() }
                }
            }
        ) { change, amount ->
            change.consume()
            travel += amount
        }
    }
}
