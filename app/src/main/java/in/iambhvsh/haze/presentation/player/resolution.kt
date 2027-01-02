package `in`.iambhvsh.haze.presentation.player

import android.util.Log
import androidx.lifecycle.viewModelScope
import androidx.media3.common.PlaybackException
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.streaming.ServerChoice
import `in`.iambhvsh.haze.domain.model.MediaIdentity
import `in`.iambhvsh.haze.domain.model.VideoServer
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

internal fun PlayerViewModel.selectServerImpl(serverId: String) {
    val server = availableServers().firstOrNull { it.id == serverId } ?: return
    userChosenServerId = serverId
    switchedFrom = _activeServer.value?.takeIf { it.id != serverId }
    failedServerIds.remove(serverId)
    audioToKeep = null
    automaticFailovers = 0
    _activeServer.value = server
    setActiveId(serverId)
    // Remembered as working only once it plays (onPlaybackReady).
    currentIdentity?.let { streamingRepository.rememberServer(it, server) }
}

internal fun PlayerViewModel.handlePlaybackError(error: PlaybackException?) {
    // A connection drop mid-episode: the session is reconnecting to this same stream.
    if (playbackSession.isRecoveringFromNetworkDrop) return
    val failed = _activeServer.value ?: return
    failedServerIds += failed.id
    deadLinks.markDead(failed.url)
    // Its links may have expired: the next open of this episode searches the sources again.
    currentIdentity?.let(streamingRepository::forgetResolvedServers)
    // Revert to the previous working server instead of jumping to an arbitrary host.
    val previous = switchedFrom?.takeIf { it.id !in failedServerIds }
    switchedFrom = null
    if (previous != null) {
        _activeServer.value = previous
        setActiveId(previous.id)
        currentIdentity?.let { streamingRepository.rememberServer(it, previous) }
        val label = failed.audioLanguage?.let { "${failed.name} ($it)" } ?: failed.name
        _playerEvents.tryEmit(context.getString(R.string.details_failed_devices, label, previous.name))
        return
    }
    // Surface unsupported H.265 codec errors before failing over.
    if (error != null && error.isUnsupportedVideoFormat()) {
        _playerEvents.tryEmit(context.getString(R.string.player_error_codec))
    }
    val wanted = audioToKeep ?: failed.also { audioToKeep = it }
    val next = ServerChoice.standIn(
        wanted,
        availableServers().filterNot { it.id in failedServerIds },
        isDead = { deadLinks.isDead(it.url) }
    )
    val identity = currentIdentity
    if (next != null && automaticFailovers < MAX_AUTOMATIC_FAILOVERS) {
        automaticFailovers++
        _activeServer.value = next
        setActiveId(next.id)
        _playerEvents.tryEmit(
            if (ServerChoice.audioFit(wanted, next) == ServerChoice.OTHER_AUDIO) {
                context.getString(R.string.player_failed_other_language, next.name)
            } else {
                context.getString(R.string.details_failed_trying_next, failed.name, next.name)
            }
        )
    } else if (!backupSourcesSearched && identity != null) {
        backupSourcesSearched = true
        automaticFailovers = 0
        _activeServer.value = null
        _playerEvents.tryEmit(context.getString(R.string.details_failed_searching_backup, failed.name))
        startResolution(identity, includeFallbacks = true)
    } else {
        _activeServer.value = null
        setActiveId(null)
        _playerEvents.tryEmit(context.getString(R.string.player_no_healthy_action))
    }
}

internal fun PlayerViewModel.startResolution(identity: MediaIdentity, includeFallbacks: Boolean = false) {
    resolutionJob?.cancel()
    resolutionJob = viewModelScope.launch {
        streamingRepository.resolveServers(
            identity,
            includeFallbacks,
            preferLastWorking = !includeFallbacks
        ).catch { error ->
            Log.w("PlayerViewModel", "Source search failed", error)
            _serversState.value = ServersState.Empty(emptyList())
        }.collect { progress ->
            // Ignore remembered/chosen servers once playback starts so the video doesn't restart.
            val rememberedId = currentIdentity?.let { streamingRepository.getRememberedServerId(it) }
            val targetServerId = (userChosenServerId ?: rememberedId).takeUnless { playbackStarted }
            val candidates = adoptedServer?.let { adopted ->
                buildList { add(adopted); addAll(progress.servers.filterNot { it.id == adopted.id }) }
            } ?: progress.servers
            // Sort dead links last while keeping them as a fallback.
            val healthyServers = candidates.filterNot { it.id in failedServerIds }
                .sortedWith(
                    compareBy(
                        { it.id != adoptedServer?.id && deadLinks.isDead(it.url) },
                        { server -> audioToKeep?.let { ServerChoice.audioFit(it, server) } ?: 0 }
                    )
                )
            val active = healthyServers.firstOrNull { it.id == targetServerId }
                ?: _activeServer.value?.takeIf { current -> healthyServers.any { it.id == current.id } }
                ?: healthyServers.firstOrNull()
            _activeServer.value = active
            if (active != null && !playbackStarted && targetServerId == null && active.id != adoptedServer?.id) {
                checkFirstPick(active)
            }

            _serversState.value = when {
                progress.isComplete && healthyServers.isEmpty() ->
                    ServersState.Empty(progress.failedProviders)
                progress.isComplete ->
                    ServersState.Ready(healthyServers, active?.id, progress.failedProviders)
                else ->
                    ServersState.Resolving(
                        servers = healthyServers,
                        activeId = active?.id,
                        completedProviders = progress.completedProviders,
                        totalProviders = progress.totalProviders,
                        failedProviders = progress.failedProviders
                    )
            }
        }
    }
}

internal fun PlayerViewModel.availableServers(): List<VideoServer> = when (val state = _serversState.value) {
    is ServersState.Resolving -> state.servers
    is ServersState.Ready -> state.servers
    else -> emptyList()
}

internal fun PlayerViewModel.setActiveId(activeId: String?) {
    _serversState.value = when (val state = _serversState.value) {
        is ServersState.Resolving -> state.copy(activeId = activeId)
        is ServersState.Ready -> state.copy(activeId = activeId)
        else -> state
    }
}
