package `in`.iambhvsh.haze.data.streaming

import android.content.SharedPreferences
import android.util.Log
import `in`.iambhvsh.haze.data.playback.StreamDataGuard
import `in`.iambhvsh.haze.data.settings.AppSettingsStore
import `in`.iambhvsh.haze.data.settings.SourceSearchMode
import `in`.iambhvsh.haze.domain.model.MediaIdentity
import `in`.iambhvsh.haze.domain.model.ServerResolution
import `in`.iambhvsh.haze.domain.model.VideoServer
import `in`.iambhvsh.haze.domain.repository.StreamingRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton
import kotlin.time.Duration.Companion.milliseconds

@Singleton
class StreamingRepositoryImpl @Inject constructor(
    private val providerRegistry: ExtensionProviderRegistry,
    private val idMappingService: IdMappingService,
    @Named("StreamingClient") private val client: OkHttpClient,
    preferences: SharedPreferences,
    private val appSettings: AppSettingsStore,
    private val streamCache: ResolvedStreamCache,
    private val dataGuard: StreamDataGuard
) : StreamingRepository {
    private val breaker = SourceBreaker(preferences)
    private val providerScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun resolveServers(
        identity: MediaIdentity,
        includeFallbacks: Boolean,
        preferLastWorking: Boolean
    ): Flow<ServerResolution> = channelFlow {
        val installedProviders = withContext(Dispatchers.IO) { providerRegistry.activeProviders() }
        val providerPriorities = installedProviders.associate { it.id to it.priority }
        val inOrder = appSettings.current.sourceSearchMode == SourceSearchMode.IN_ORDER
        val cacheable = preferLastWorking && !includeFallbacks
        val sources = sourcesFingerprint(installedProviders, inOrder)
        if (cacheable) {
            streamCache.get(identity, sources)?.let { cached ->
                send(
                    cached.copy(
                        servers = ServerRanker.mergeAndRank(
                            emptyList(), cached.servers, providerPriorities,
                            breaker.getRememberedServerId(identity), inOrder, appSettings.current.streamMaxHeight,
                            java.util.Locale.getDefault().language.takeIf { it.isNotBlank() }
                        )
                    )
                )
                return@channelFlow
            }
        }

        suspend fun publish(resolution: ServerResolution) {
            if (cacheable) streamCache.put(identity, sources, resolution)
            send(resolution)
        }

        val installedEnabled = installedProviders.filter { it.isEnabled }
        val enabledProviders = installedEnabled.filterNot { breaker.isOpen(it.id) }.ifEmpty { installedEnabled }
        val remembered = if (preferLastWorking && !includeFallbacks) {
            breaker.lastWorkingSourceId(identity)?.let { id -> enabledProviders.firstOrNull { it.id == id } }
        } else null
        val otherProviders = if (remembered == null) enabledProviders else enabledProviders.filterNot { it.id == remembered.id }
        val directProviders = if (includeFallbacks) otherProviders else otherProviders.filterNot(ExtensionStreamProvider::isFallback)
        val fallbackProviders = if (includeFallbacks) emptyList() else otherProviders.filter(ExtensionStreamProvider::isFallback)
        val firstStageProviders = directProviders.ifEmpty { fallbackProviders }
        val deferredFallbackProviders = fallbackProviders.takeIf { directProviders.isNotEmpty() }.orEmpty()

        send(ServerResolution(totalProviders = when { inOrder -> enabledProviders.size; remembered != null -> 1; else -> firstStageProviders.size }))
        if (remembered == null && firstStageProviders.isEmpty()) {
            publish(ServerResolution(isComplete = true))
            return@channelFlow
        }

        val enrichedIdentity = withTimeoutOrNull(ID_LOOKUP_TIMEOUT_MS.milliseconds) { idMappingService.enrich(identity) } ?: identity
        val preferredServerId = breaker.getRememberedServerId(identity)
        val preferredAudioLanguage = java.util.Locale.getDefault().language.takeIf { it.isNotBlank() }
        var servers = emptyList<VideoServer>()
        val failedProviders = mutableListOf<String>()

        fun absorb(outcome: ResolutionEvent.Outcome): Boolean {
            outcome.result.fold(
                onSuccess = { incoming ->
                    breaker.recordSuccess(outcome.provider.id)
                    providerRegistry.recordOutcome(outcome.provider, incoming.isNotEmpty())
                    if (incoming.isEmpty()) failedProviders += outcome.provider.displayName
                    else servers = ServerRanker.mergeAndRank(
                        servers, incoming, providerPriorities, preferredServerId, inOrder, appSettings.current.streamMaxHeight,
                        preferredAudioLanguage
                    )
                },
                onFailure = { error ->
                    Log.w(TAG, "${outcome.provider.displayName} failed: ${error.message}")
                    breaker.recordFailure(outcome.provider.id)
                    providerRegistry.recordOutcome(outcome.provider, false)
                    failedProviders += outcome.provider.displayName
                }
            )
            return outcome.result.getOrNull().orEmpty().isNotEmpty()
        }

        fun rememberedIsEnough(): Boolean = ServerRanker.reachesQualityCap(servers, effectiveHeightCap(appSettings, dataGuard))

        if (inOrder && !includeFallbacks) {
            val ordered = listOfNotNull(remembered) + otherProviders
            ordered.forEachIndexed { index, provider ->
                val brought = absorb(runProviderWithTimeout(providerScope, provider, enrichedIdentity, PROVIDER_TIMEOUT_MS))
                val found = if (provider == remembered) brought && rememberedIsEnough() else brought
                publish(resolveProgress(servers, index + 1, ordered.size, failedProviders, found || index == ordered.lastIndex))
                if (found) return@channelFlow
            }
            return@channelFlow
        }

        val events = Channel<ResolutionEvent>(Channel.UNLIMITED)
        var pending = 0
        var total = 0
        var fallbacksStarted = false
        var headStart: Job? = null
        var searchStarted = false

        fun start(providers: List<ExtensionStreamProvider>) {
            pending += providers.size
            total += providers.size
            providers.forEach { provider -> launch { events.send(runProviderWithTimeout(providerScope, provider, enrichedIdentity, PROVIDER_TIMEOUT_MS)) } }
        }
        fun startFallbacks() {
            if (fallbacksStarted || deferredFallbackProviders.isEmpty()) return
            fallbacksStarted = true
            start(deferredFallbackProviders)
        }
        fun startSearch() {
            searchStarted = true
            start(firstStageProviders)
            if (deferredFallbackProviders.isNotEmpty()) {
                headStart = launch { delay(FALLBACK_HEAD_START_MS.milliseconds); events.send(ResolutionEvent.FallbackDeadline) }
            }
        }

        val rememberedDeadline = if (remembered != null) {
            start(listOf(remembered))
            launch { delay(REMEMBERED_HEAD_START_MS.milliseconds); events.send(ResolutionEvent.RememberedDeadline) }
        } else { startSearch(); null }

        while (pending > 0) {
            when (val event = events.receive()) {
                ResolutionEvent.RememberedDeadline -> if (!searchStarted) {
                    startSearch()
                    send(resolveProgress(servers, total - pending, total, failedProviders, false))
                }
                ResolutionEvent.FallbackDeadline -> if (servers.isEmpty()) {
                    startFallbacks()
                    send(resolveProgress(servers, total - pending, total, failedProviders, false))
                }
                is ResolutionEvent.Outcome -> {
                    pending--
                    absorb(event)
                    if (!searchStarted) {
                        rememberedDeadline?.cancel()
                        if (!rememberedIsEnough()) startSearch()
                    }
                    if (pending == 0 && servers.isEmpty()) startFallbacks()
                    publish(resolveProgress(servers, total - pending, total, failedProviders, pending == 0))
                }
            }
        }
        rememberedDeadline?.cancel()
        headStart?.cancel()
        events.close()
    }

    override suspend fun getServers(identity: MediaIdentity): List<VideoServer> = resolveServers(identity).last().servers

    override suspend fun refreshServer(server: VideoServer): Result<VideoServer> = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder().url(server.url).header("Range", "bytes=0-1")
                .apply { server.headers.forEach { (name, value) -> header(name, value) } }.build()
            client.newCall(request).execute().use { response ->
                if (response.code != 200 && response.code != 206) throw IOException("${server.name} returned HTTP ${response.code}")
            }
            server.copy(resolvedAt = System.currentTimeMillis())
        }
    }

    override fun forgetResolvedServers(identity: MediaIdentity) = streamCache.forget(identity)
    override fun clearResolvedServers() = streamCache.clear()
    override fun rememberServer(identity: MediaIdentity, server: VideoServer) = breaker.rememberServer(identity, server)
    override fun getRememberedServerId(identity: MediaIdentity): String? = breaker.getRememberedServerId(identity)
    override fun rememberWorkingSource(identity: MediaIdentity, server: VideoServer) = breaker.rememberWorkingSource(identity, server)

    private companion object {
        const val TAG = "StreamingRepository"
        const val PROVIDER_TIMEOUT_MS = 25_000L
        const val ID_LOOKUP_TIMEOUT_MS = 8_000L
        const val FALLBACK_HEAD_START_MS = 8_000L
        const val REMEMBERED_HEAD_START_MS = 10_000L
    }
}
