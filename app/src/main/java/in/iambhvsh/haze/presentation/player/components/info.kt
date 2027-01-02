package `in`.iambhvsh.haze.presentation.player.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.local.entity.DownloadEntity
import `in`.iambhvsh.haze.data.remote.model.AnimeDetailsDto
import `in`.iambhvsh.haze.data.remote.model.EpisodeDto
import `in`.iambhvsh.haze.data.remote.model.distinctTitles
import `in`.iambhvsh.haze.data.remote.model.listKey
import `in`.iambhvsh.haze.domain.model.WatchProgress
import `in`.iambhvsh.haze.presentation.components.ListSkeleton
import `in`.iambhvsh.haze.presentation.player.NextEpisodeTarget
import `in`.iambhvsh.haze.presentation.player.components.info.EpisodeThumb
import `in`.iambhvsh.haze.presentation.player.components.info.ExpandableText
import `in`.iambhvsh.haze.presentation.player.components.info.PlayerInfoActions
import `in`.iambhvsh.haze.presentation.player.components.info.PlayerInfoHeader
import `in`.iambhvsh.haze.presentation.player.components.info.RecommendationListItem
import `in`.iambhvsh.haze.presentation.player.components.info.RecommendationRow
import `in`.iambhvsh.haze.presentation.player.components.info.formatMinutes

enum class PlayerInfoSections {
    All,
    About,
    Queue
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PlayerInfoPanel(
    mediaType: String,
    season: Int,
    episode: Int,
    details: AnimeDetailsDto?,
    currentEpisode: EpisodeDto?,
    seasonEpisodes: List<EpisodeDto>,
    isLoadingEpisodes: Boolean,
    episodeProgress: Map<Pair<Int, Int>, WatchProgress>,
    nextEpisode: NextEpisodeTarget?,
    download: DownloadEntity?,
    canDownload: Boolean,
    isSaved: Boolean,
    onPlayEpisode: (season: Int, episode: Int) -> Unit,
    onDownload: () -> Unit,
    onRemoveDownload: () -> Unit,
    onSave: () -> Unit,
    onOpenDetails: () -> Unit,
    onOpenTitle: (id: Int, mediaType: String) -> Unit,
    modifier: Modifier = Modifier,
    sections: PlayerInfoSections = PlayerInfoSections.All
) {
    val isMovie = mediaType == "movie"
    val showAbout = sections != PlayerInfoSections.Queue
    val showQueue = sections != PlayerInfoSections.About
    val queueTopPadding = if (sections == PlayerInfoSections.Queue) 8.dp else 28.dp

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 40.dp)
    ) {
        if (showAbout) item(key = "header") {
            PlayerInfoHeader(isMovie, season, episode, details, currentEpisode, onOpenDetails)
        }

        if (showAbout) item(key = "actions") {
            PlayerInfoActions(
                mediaType = mediaType,
                isMovie = isMovie,
                season = season,
                episode = episode,
                details = details,
                nextEpisode = nextEpisode,
                download = download,
                canDownload = canDownload,
                isSaved = isSaved,
                onPlayEpisode = onPlayEpisode,
                onDownload = onDownload,
                onRemoveDownload = onRemoveDownload,
                onSave = onSave,
                onOpenDetails = onOpenDetails
            )
        }

        val overview = if (isMovie) details?.overview else currentEpisode?.overview?.ifBlank { details?.overview }
        if (showAbout && !overview.isNullOrBlank()) {
            item(key = "overview") { ExpandableText(overview) }
        }

        if (!showQueue) return@LazyColumn

        if (!isMovie) {
            item(key = "episodes-title") {
                Row(
                    modifier = Modifier.padding(start = 20.dp, end = 8.dp, top = queueTopPadding, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.details_season, season),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier
                            .weight(1f)
                            .semantics { heading() }
                    )
                    TextButton(onClick = onOpenDetails) { Text(stringResource(R.string.details_all_seasons)) }
                }
            }
            if (isLoadingEpisodes && seasonEpisodes.isEmpty()) {
                item(key = "episodes-loading") {
                    ListSkeleton(rows = 4)
                }
            }
            itemsIndexed(seasonEpisodes, key = { _, ep -> "ep:${ep.id}" }) { index, ep ->
                val isCurrent = ep.episodeNumber == episode
                val progress = episodeProgress[ep.seasonNumber to ep.episodeNumber]
                SegmentedListItem(
                    selected = isCurrent,
                    onClick = { if (!isCurrent) onPlayEpisode(ep.seasonNumber, ep.episodeNumber) },
                    shapes = ListItemDefaults.segmentedShapes(index = index, count = seasonEpisodes.size),
                    colors = ListItemDefaults.segmentedColors(),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 1.dp),
                    leadingContent = { EpisodeThumb(ep, progress) },
                    supportingContent = {
                        val epRuntimeText = ep.runtime?.takeIf { it > 0 }?.let { formatMinutes(it) }
                        Text(
                            text = if (isCurrent) stringResource(R.string.er_now_playing) else listOfNotNull(
                                epRuntimeText,
                                if (progress?.completed == true) stringResource(R.string.details_watched) else null
                            ).joinToString(" · ").ifEmpty { stringResource(R.string.misc_episode_number, ep.episodeNumber) },
                            color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    trailingContent = if (isCurrent) {
                        { Icon(Icons.Default.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                    } else {
                        null
                    }
                ) {
                    Text(
                        text = "${ep.episodeNumber}. ${ep.name}",
                        fontWeight = if (isCurrent) FontWeight.Black else FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        } else {
            val recommendations = details?.recommendations?.results.orEmpty().filter { it.posterPath != null }
            if (recommendations.isNotEmpty()) {
                item(key = "more-like-this") {
                    Text(
                        text = stringResource(R.string.details_more_like_this),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier
                            .padding(start = 20.dp, top = queueTopPadding, bottom = 12.dp)
                            .semantics { heading() }
                    )
                    if (sections != PlayerInfoSections.Queue) RecommendationRow(recommendations, onOpenTitle)
                }
                if (sections == PlayerInfoSections.Queue) {
                    items(recommendations.distinctTitles(), key = { "rec:${it.listKey()}" }) { anime ->
                        RecommendationListItem(anime, onOpenTitle)
                    }
                }
            }
        }
    }
}
