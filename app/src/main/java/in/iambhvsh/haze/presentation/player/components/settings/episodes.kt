@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.player.components.settings

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.input.key.key
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.remote.model.EpisodeDto
import `in`.iambhvsh.haze.presentation.player.session.SleepTimer
import `in`.iambhvsh.haze.presentation.player.components.info.EpisodeThumb

internal fun LazyListScope.episodesPage(
    model: PlayerSettingsModel,
    onSelect: (EpisodeDto) -> Unit
) {
    itemsIndexed(model.episodes, key = { _, episode -> "episode:${episode.id}" }) { index, episode ->
        val isCurrent = episode.episodeNumber == model.currentEpisode
        val progress = model.episodeProgress[episode.seasonNumber to episode.episodeNumber]
        SegmentedListItem(
            selected = isCurrent,
            onClick = { if (!isCurrent) onSelect(episode) },
            shapes = ListItemDefaults.segmentedShapes(index = index, count = model.episodes.size),
            colors = ListItemDefaults.segmentedColors(),
            leadingContent = { EpisodeThumb(episode, progress) },
            supportingContent = {
                Text(
                    text = when {
                        isCurrent -> stringResource(R.string.er_now_playing)
                        progress?.completed == true -> stringResource(R.string.details_watched)
                        else -> episode.runtime?.takeIf { it > 0 }?.let { stringResource(R.string.misc_runtime_min, it) } ?: stringResource(R.string.misc_episode_number, episode.episodeNumber)
                    },
                    color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        ) {
            Text(
                text = "${episode.episodeNumber}. ${episode.name}",
                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// endregion

// region Sleep timer

internal val SLEEP_TIMER_MINUTES = listOf(15, 30, 45, 60, 90)

internal fun LazyListScope.sleepPage(
    model: PlayerSettingsModel,
    actions: PlayerSettingsActions,
    onDone: () -> Unit
) {
    val current = model.sleepTimer
    // Choice payload: minutes, null for off, -1 for end of episode. Titles resolve
    // in the item content below so no composable call happens in this builder.
    val choices: List<Pair<Int?, () -> SleepTimer?>> = buildList {
        add(null to { null })
        SLEEP_TIMER_MINUTES.forEach { minutes ->
            add(minutes to { SleepTimer.After(minutes, System.currentTimeMillis() + minutes * 60_000L) })
        }
        add(-1 to { SleepTimer.EndOfEpisode })
    }
    itemsIndexed(choices, key = { index, _ -> "sleep:$index" }) { index, (minutes, build) ->
        val selectedMinutes = SLEEP_TIMER_MINUTES.getOrNull(index - 1)
        val selected = when {
            index == 0 -> current == null
            selectedMinutes != null -> (current as? SleepTimer.After)?.minutes == selectedMinutes
            else -> current == SleepTimer.EndOfEpisode
        }
        SelectableRow(
            selected = selected,
            index = index,
            count = choices.size,
            title = when (minutes) {
                null -> stringResource(R.string.misc_off)
                -1 -> stringResource(R.string.player_end_of_episode)
                else -> stringResource(R.string.sleep_minutes, minutes)
            },
            supporting = (current as? SleepTimer.After)?.takeIf { selected }?.remainingLabel(),
            onClick = {
                actions.onSleepTimerChange(build())
                onDone()
            }
        )
    }
}

@Composable
internal fun SleepTimer.After.remainingLabel(): String {
    val minutesLeft = ((endsAtMs - System.currentTimeMillis()).coerceAtLeast(0L) + 59_999L) / 60_000L
    return stringResource(R.string.details_minutes_left, minutesLeft)
}

// endregion

// region Caption style
