@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.player.components.touch

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi

import android.text.format.DateFormat
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.remote.model.EpisodeDto
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import `in`.iambhvsh.haze.presentation.player.session.SleepTimer
import java.util.Date
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import `in`.iambhvsh.haze.presentation.player.components.PagePadding
import `in`.iambhvsh.haze.presentation.player.components.ScrollingPage
import `in`.iambhvsh.haze.presentation.player.components.info.EpisodeThumb
import `in`.iambhvsh.haze.presentation.player.components.settings.PlayerSettingsActions
import `in`.iambhvsh.haze.presentation.player.components.settings.PlayerSettingsModel
import `in`.iambhvsh.haze.presentation.player.components.settings.SLEEP_TIMER_MINUTES
import `in`.iambhvsh.haze.presentation.player.components.settings.remainingLabel

@Composable
internal fun SleepPage(model: PlayerSettingsModel, actions: PlayerSettingsActions) = ScrollingPage {
    val haptics = LocalHapticFeedback.current
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val timer = model.sleepTimer
    val isMovie = model.episodes.isEmpty()
    fun set(next: SleepTimer?) {
        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
        actions.onSleepTimerChange(next)
    }
    // Keeps "12 minutes left" true while the page is open.
    val tick by produceState(0) {
        while (true) {
            delay(10.seconds)
            value++
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(84.dp).clip(MaterialShapes.Cookie9Sided.toShape()).background(if (timer != null) colors.primary else colors.surfaceContainerHighest)
        ) { Icon(Icons.Default.Bedtime, contentDescription = null, tint = if (timer != null) colors.onPrimary else colors.onSurfaceVariant, modifier = Modifier.size(38.dp)) }
        Column(Modifier.padding(start = 16.dp)) {
            Text(
                when (timer) {
                    null -> stringResource(R.string.set_sleep_title)
                    is SleepTimer.EndOfEpisode -> stringResource(if (isMovie) R.string.set_sleep_stops_end else R.string.set_sleep_stops_episode)
                    is SleepTimer.After -> stringResource(R.string.set_sleep_stops_at, DateFormat.getTimeFormat(context).format(Date(timer.endsAtMs)))
                },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Black
            )
            Text(
                if (timer is SleepTimer.After) androidx.compose.runtime.key(tick) { timer.remainingLabel() } else stringResource(R.string.set_sleep_body),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )
        }
    }
    SLEEP_TIMER_MINUTES.map<Int, Int?> { it }.plus(null).chunked(3).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { minutes ->
                val chosen = if (minutes == null) timer == SleepTimer.EndOfEpisode else (timer as? SleepTimer.After)?.minutes == minutes
                val corner by animateDpAsState(if (chosen) 38.dp else 24.dp, ExpressiveMotion.spatialSpec(), label = "Time corner")
                Surface(
                    selected = chosen,
                    onClick = { set(if (minutes == null) SleepTimer.EndOfEpisode else SleepTimer.After(minutes, System.currentTimeMillis() + minutes * 60_000L)) },
                    shape = RoundedCornerShape(corner.coerceAtLeast(0.dp)),
                    color = if (chosen) colors.primaryContainer else colors.surfaceContainerHighest,
                    contentColor = if (chosen) colors.onPrimaryContainer else colors.onSurface,
                    modifier = Modifier.weight(1f).heightIn(min = 84.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center, modifier = Modifier.padding(8.dp)) {
                        if (minutes != null) {
                            Text("$minutes", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
                            Text(stringResource(R.string.set_minutes), style = MaterialTheme.typography.labelMedium)
                        } else Text(
                            stringResource(if (isMovie) R.string.set_sleep_end else R.string.player_end_of_episode),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
    if (timer != null) Button(onClick = { set(null) }, shapes = ButtonDefaults.shapes(), modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
        Text(stringResource(R.string.set_sleep_off), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    }
}

@Composable
internal fun EpisodesPage(model: PlayerSettingsModel, onSelect: (EpisodeDto) -> Unit) {
    // Opens at the one that is on, with the one before it in sight.
    val state = rememberLazyListState((model.episodes.indexOfFirst { it.episodeNumber == model.currentEpisode } - 1).coerceAtLeast(0))
    LazyColumn(state = state, contentPadding = PagePadding, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        itemsIndexed(model.episodes, key = { _, episode -> episode.id }) { index, episode ->
            val isCurrent = episode.episodeNumber == model.currentEpisode
            val progress = model.episodeProgress[episode.seasonNumber to episode.episodeNumber]
            ChoiceCard(
                title = "${episode.episodeNumber}. ${episode.name}",
                selected = isCurrent,
                first = index == 0,
                last = index == model.episodes.lastIndex,
                detail = when {
                    isCurrent -> stringResource(R.string.er_now_playing)
                    progress?.completed == true -> stringResource(R.string.details_watched)
                    else -> episode.runtime?.takeIf { it > 0 }?.let { stringResource(R.string.misc_runtime_min, it) }
                },
                leading = { EpisodeThumb(episode, progress) },
                onClick = { if (!isCurrent) onSelect(episode) }
            )
        }
    }
}
