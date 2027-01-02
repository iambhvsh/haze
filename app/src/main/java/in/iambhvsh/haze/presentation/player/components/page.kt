@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.player.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.domain.model.StreamAudio
import `in`.iambhvsh.haze.domain.model.StreamQuality
import `in`.iambhvsh.haze.domain.model.VideoServer
import `in`.iambhvsh.haze.presentation.player.ServersState
import `in`.iambhvsh.haze.presentation.player.components.sources.sourcesPage

class SourcesPageActions(
    val onSelect: (VideoServer) -> Unit,
    val onRetry: () -> Unit,
    val onDownload: (VideoServer) -> Unit
)

/** Standalone Sources panel shown before playback starts or after all servers fail. */
@Composable
fun SourcesPanel(
    visible: Boolean,
    isFullscreen: Boolean,
    state: ServersState,
    actions: SourcesPageActions,
    onDismiss: () -> Unit,
    tvControls: Boolean = false
) {
    PlayerPanelHost(
        visible = visible,
        isFullscreen = isFullscreen,
        onDismiss = onDismiss,
        tvControls = tvControls
    ) { listModifier, onClose ->
        val filter = rememberSourceFilter()
        if (!tvControls) {
            TouchPanelHeader(
                title = stringResource(R.string.sheet_sources),
                subtitle = sourcesStatus(state),
                onBack = null,
                onClose = onClose
            ) { SourcesRefreshAction(state, actions.onRetry) }
            TouchSourcesPage(state, filter, actions, listModifier)
            return@PlayerPanelHost
        }
        PanelHeader(
            title = stringResource(R.string.sheet_sources),
            subtitle = sourcesStatus(state),
            onClose = onClose,
            actions = { SourcesRefreshAction(state, actions.onRetry) }
        )
        LazyColumn(
            modifier = listModifier.fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
        ) {
            sourcesPage(state, filter, actions)
        }
    }
}

class SourceFilter(val quality: MutableState<String?>, val audio: MutableState<StreamAudio?>)

@Composable
fun rememberSourceFilter(): SourceFilter = SourceFilter(
    quality = rememberSaveable { mutableStateOf(null) },
    audio = rememberSaveable { mutableStateOf(null) }
)

@Composable
fun SourcesRefreshAction(state: ServersState, onRetry: () -> Unit) {
    if (state !is ServersState.Idle) {
        IconButton(onClick = onRetry) {
            Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.action_search_sources_again))
        }
    }
}

@Composable
fun sourcesStatus(state: ServersState): String {
    val servers = state.availableServers
    val failed = state.unavailableProviders.distinct()
    return when (state) {
        is ServersState.Resolving ->
            stringResource(R.string.sources_progress, servers.size, state.completedProviders, state.totalProviders)
        is ServersState.Ready ->
            if (failed.isNotEmpty()) {
                stringResource(
                    R.string.player_failed_count,
                    stringResource(R.string.src_available_count, servers.size),
                    failed.size
                )
            } else {
                stringResource(R.string.src_available_count, servers.size)
            }
        is ServersState.Empty -> stringResource(R.string.player_no_source_responded)
        ServersState.Idle -> stringResource(R.string.player_waiting_search)
    }
}

val ServersState.availableServers: List<VideoServer>
    get() = when (this) {
        is ServersState.Resolving -> servers
        is ServersState.Ready -> servers
        else -> emptyList()
    }

internal val ServersState.selectedServerId: String?
    get() = when (this) {
        is ServersState.Resolving -> activeId
        is ServersState.Ready -> activeId
        else -> null
    }

internal val ServersState.unavailableProviders: List<String>
    get() = when (this) {
        is ServersState.Resolving -> failedProviders
        is ServersState.Ready -> failedProviders
        is ServersState.Empty -> failedProviders
        ServersState.Idle -> emptyList()
    }

internal fun StreamQuality.filterLabel(): String = when (this) {
    StreamQuality.UNKNOWN -> "Adaptive"
    else -> label
}

internal fun qualityRank(label: String): Int = when (label) {
    "4K" -> 6
    "1440p" -> 5
    "1080p" -> 4
    "HD" -> 3
    "720p" -> 2
    "480p" -> 1
    else -> 0
}
