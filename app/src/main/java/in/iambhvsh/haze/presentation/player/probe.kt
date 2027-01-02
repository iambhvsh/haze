package `in`.iambhvsh.haze.presentation.player

import androidx.lifecycle.viewModelScope
import `in`.iambhvsh.haze.data.streaming.ProbeVerdict
import `in`.iambhvsh.haze.domain.model.VideoServer
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

internal suspend fun PlayerViewModel.checkLinks(servers: List<VideoServer>) = coroutineScope {
    val gate = Semaphore(2)
    servers.filterNot { deadLinks.isDead(it.url) }.map { server ->
        launch {
            gate.withPermit {
                if (streamProbe.verdict(server) == ProbeVerdict.DEAD) deadLinks.markDead(server.url)
            }
        }
    }.joinAll()
}

/** Probes the initial auto-picked server and skips it silently if dead before playback starts. */
internal fun PlayerViewModel.checkFirstPick(server: VideoServer) {
    if (server.id == probedFirstPickId) return
    probedFirstPickId = server.id
    // Server ids repeat across episodes; guard against stale probe results.
    val askedFor = currentIdentity
    viewModelScope.launch {
        if (streamProbe.verdict(server) != ProbeVerdict.DEAD) return@launch
        deadLinks.markDead(server.url)
        if (currentIdentity !== askedFor || playbackStarted || userChosenServerId != null ||
            _activeServer.value?.id != server.id
        ) return@launch
        failedServerIds += server.id
        val next = availableServers().firstOrNull { it.id !in failedServerIds }
        _activeServer.value = next
        setActiveId(next?.id)
        next?.let(::checkFirstPick)
    }
}
