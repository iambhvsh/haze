package `in`.iambhvsh.haze.presentation.details

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.remote.model.AiringEpisodeDto
import `in`.iambhvsh.haze.data.remote.model.AnimeDetailsDto
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import `in`.iambhvsh.haze.presentation.components.squish

/** The seasons as buttons that change shape when picked. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SeasonPicker(
    details: AnimeDetailsDto,
    selected: Int?,
    onSelect: (Int) -> Unit
) {
    val seasons = details.orderedSeasons()
    if (seasons.size <= 1) return
    val rowState = rememberLazyListState()
    val haptics = LocalHapticFeedback.current
    // Keep the picked season in view, e.g. after swiping to it from the episode list.
    LaunchedEffect(selected) {
        val index = seasons.indexOfFirst { it.seasonNumber == selected }
        if (index > 0) rowState.animateScrollToItem(index)
    }
    LazyRow(
        state = rowState,
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.padding(bottom = 8.dp)
    ) {
        items(seasons, key = { it.seasonNumber }) { season ->
            ToggleButton(
                checked = season.seasonNumber == selected,
                onCheckedChange = {
                    haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    onSelect(season.seasonNumber)
                },
                modifier = Modifier.heightIn(min = 48.dp).semantics { role = Role.Tab }
            ) {
                Text(season.name, maxLines = 1)
            }
        }
    }
}

/** The newest episode of a show, ready to play from the top of the list instead of somewhere inside it. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun NewestEpisodeCard(episode: AiringEpisodeDto, onPlay: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onPlay,
        interactionSource = interaction,
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        modifier = modifier.fillMaxWidth().squish(interaction, 0.98f)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(
                shape = MaterialShapes.Cookie7Sided.toShape(),
                color = MaterialTheme.colorScheme.tertiary,
                contentColor = MaterialTheme.colorScheme.onTertiary,
                modifier = Modifier.size(56.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.PlayArrow, contentDescription = stringResource(R.string.play_episode, episode.episodeNumber.toString()), modifier = Modifier.size(30.dp))
                }
            }
            Column(Modifier.weight(1f).padding(start = 14.dp, end = 4.dp)) {
                val plainName = stringResource(R.string.misc_episode_number, episode.episodeNumber.toString())
                val name = episode.name?.takeIf { it.isNotBlank() && it != "Episode ${episode.episodeNumber}" }
                val date = episode.airDate?.takeIf { it.isNotBlank() }?.let { friendlyDate(it) }
                Text(
                    listOfNotNull(stringResource(R.string.details_newest_episode), date).joinToString("  ·  "),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    if (name == null) plainName else "${episode.episodeNumber}. $name",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** How far through the season the viewer is, and the way to mark all of it. */
@Composable
internal fun SeasonProgress(watched: Int, total: Int, onToggleAll: () -> Unit, modifier: Modifier = Modifier) {
    val done = watched >= total
    val fraction by animateFloatAsState(watched / total.coerceAtLeast(1).toFloat(), ExpressiveMotion.effectsSpec(), label = "Season progress")
    Row(modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                text = when {
                    done -> stringResource(R.string.season_all_watched)
                    watched == 0 && total == 1 -> stringResource(R.string.season_one_episode)
                    watched == 0 -> stringResource(R.string.season_episodes, total)
                    else -> stringResource(R.string.season_some_watched, watched, total)
                },
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (watched in 1 until total) LinearWavyProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
        }
        TextButton(onClick = onToggleAll, modifier = Modifier.padding(start = 8.dp)) {
            Text(stringResource(if (done) R.string.season_mark_none else R.string.season_mark_all))
        }
    }
}
