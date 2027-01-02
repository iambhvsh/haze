@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.player.components.sources

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.domain.model.StreamAudio
import `in`.iambhvsh.haze.domain.model.StreamQuality
import `in`.iambhvsh.haze.domain.model.VideoServer
import `in`.iambhvsh.haze.presentation.player.ServersState
import `in`.iambhvsh.haze.presentation.player.sourceDetails
import `in`.iambhvsh.haze.ui.theme.ExpressiveShapes
import `in`.iambhvsh.haze.presentation.player.components.PanelIcon
import `in`.iambhvsh.haze.presentation.player.components.PanelNotice
import `in`.iambhvsh.haze.presentation.player.components.SourceFilter
import `in`.iambhvsh.haze.presentation.player.components.SourcesPageActions
import `in`.iambhvsh.haze.presentation.player.components.availableServers
import `in`.iambhvsh.haze.presentation.player.components.filterLabel
import `in`.iambhvsh.haze.presentation.player.components.qualityRank
import `in`.iambhvsh.haze.presentation.player.components.selectedServerId
import `in`.iambhvsh.haze.presentation.player.components.unavailableProviders

/** The TV's list, shared by the settings page and the standalone panel. Others have [TouchSourcesPage]. */
fun LazyListScope.sourcesPage(
    state: ServersState,
    filter: SourceFilter,
    actions: SourcesPageActions
) {
    val servers = state.availableServers
    val activeId = state.selectedServerId
    val qualityFilters = servers
        .map { it.quality.filterLabel() }
        .distinct()
        .sortedWith(compareByDescending<String> { qualityRank(it) }.thenBy { it })
    val selectedFilter = filter.quality.value?.takeIf { it in qualityFilters }
    // Only offer audio filters when sources actually disagree, e.g. some Sub and some Dub.
    val audioFilters = servers.map { it.audio }.filter { it != StreamAudio.UNKNOWN }.distinct().sortedByDescending { it.rank }
    val selectedAudio = filter.audio.value?.takeIf { it in audioFilters && audioFilters.size > 1 }
    val visibleServers = servers
        .filter { selectedFilter == null || it.quality.filterLabel() == selectedFilter }
        .filter { selectedAudio == null || it.audio == selectedAudio }

    if (state is ServersState.Resolving) {
        item(key = "resolving") {
            PanelNotice(
                title = stringResource(R.string.player_checking_sources),
                body = stringResource(R.string.player_results_as_respond),
                busy = true,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }
    }

    if (servers.isEmpty() && state is ServersState.Empty) {
        item(key = "empty") {
            PanelNotice(
                title = stringResource(R.string.player_no_source_ready),
                body = stringResource(R.string.player_hosts_change),
                actionLabel = stringResource(R.string.action_search_again),
                onAction = actions.onRetry
            )
        }
    }

    if (audioFilters.size > 1) {
        item(key = "audio-filters") {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedAudio == null,
                        onClick = { filter.audio.value = null },
                        label = { Text(stringResource(R.string.player_any_audio)) },
                        shape = ExpressiveShapes.small
                    )
                }
                items(audioFilters, key = { it.name }) { audio ->
                    FilterChip(
                        selected = selectedAudio == audio,
                        onClick = { filter.audio.value = audio },
                        label = { Text(audio.labelRes?.let { stringResource(it) } ?: audio.label) },
                        shape = ExpressiveShapes.small
                    )
                }
            }
        }
    }

    if (qualityFilters.size > 1) {
        item(key = "filters") {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedFilter == null,
                        onClick = { filter.quality.value = null },
                        label = { Text(stringResource(R.string.search_filter_all)) },
                        shape = ExpressiveShapes.small
                    )
                }
                items(qualityFilters, key = { it }) { quality ->
                    FilterChip(
                        selected = selectedFilter == quality,
                        onClick = { filter.quality.value = quality },
                        label = {
                            Text(
                                if (quality == StreamQuality.UNKNOWN.filterLabel()) {
                                    stringResource(R.string.src_adaptive)
                                } else {
                                    quality
                                }
                            )
                        },
                        shape = ExpressiveShapes.small
                    )
                }
            }
        }
    }

    // Both filters can be set to a pair no source offers (1080p only in Sub, say). Say so and
    // offer the way out, rather than leaving an empty list under two selected chips.
    if (servers.isNotEmpty() && visibleServers.isEmpty()) {
        item(key = "filtered-out") {
            PanelNotice(
                title = stringResource(R.string.player_no_source_matches_filters),
                body = stringResource(R.string.player_no_source_matches_filters_hint),
                actionLabel = stringResource(R.string.search_clear_filters),
                onAction = {
                    filter.quality.value = null
                    filter.audio.value = null
                }
            )
        }
    }

    itemsIndexed(visibleServers, key = { _, server -> server.id }) { index, server ->
        SourceRow(
            server = server,
            selected = server.id == activeId,
            index = index,
            count = visibleServers.size,
            actions = actions
        )
    }

    val failed = state.unavailableProviders.distinct()
    if (failed.isNotEmpty() && servers.isNotEmpty()) {
        item(key = "failed") {
            Text(
                text = stringResource(R.string.player_not_responding, failed.joinToString()),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp)
            )
        }
    }

    // Backup (web) sources only run on demand; they are slower but often carry subtitles.
    if (servers.isNotEmpty() && state is ServersState.Ready) {
        item(key = "more-sources") {
            PanelNotice(
                title = stringResource(R.string.dl_missing_dub),
                body = stringResource(R.string.dl_search_too),
                actionLabel = stringResource(R.string.action_find_more),
                onAction = actions.onRetry,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

@Composable
private fun SourceRow(
    server: VideoServer,
    selected: Boolean,
    index: Int,
    count: Int,
    actions: SourcesPageActions
) {
    val haptics = LocalHapticFeedback.current
    SegmentedListItem(
        selected = selected,
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
            actions.onSelect(server)
        },
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        colors = ListItemDefaults.segmentedColors(),
        leadingContent = {
            PanelIcon(
                icon = if (selected) Icons.Default.CheckCircle else Icons.Default.PlayCircle,
                highlighted = selected
            )
        },
        supportingContent = {
            Text(
                server.sourceDetails(LocalContext.current),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        },
        trailingContent = {
            if (server.isDownloadable) {
                IconButton(onClick = { actions.onDownload(server) }) {
                    Icon(Icons.Default.Download, contentDescription = stringResource(R.string.cd_download_from, server.name))
                }
            }
        }
    ) {
        Text(
            server.name,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
