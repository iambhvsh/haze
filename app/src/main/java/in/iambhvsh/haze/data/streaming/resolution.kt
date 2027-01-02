package `in`.iambhvsh.haze.data.streaming

import `in`.iambhvsh.haze.data.playback.StreamDataGuard
import `in`.iambhvsh.haze.data.settings.AppSettingsStore
import `in`.iambhvsh.haze.domain.model.MediaIdentity
import `in`.iambhvsh.haze.domain.model.ServerResolution
import `in`.iambhvsh.haze.domain.model.VideoServer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import kotlin.time.Duration.Companion.milliseconds

internal sealed interface ResolutionEvent {
    data class Outcome(val provider: ExtensionStreamProvider, val result: Result<List<VideoServer>>) : ResolutionEvent
    data object FallbackDeadline : ResolutionEvent
    data object RememberedDeadline : ResolutionEvent
}

internal suspend fun runProviderWithTimeout(
    scope: CoroutineScope,
    provider: ExtensionStreamProvider,
    identity: MediaIdentity,
    timeoutMs: Long
): ResolutionEvent.Outcome {
    val work = scope.async {
        try {
            provider.resolve(identity)
        } catch (cancelled: CancellationException) {
            if (!isActive) throw cancelled
            Result.failure(IOException("Timed out", cancelled))
        } catch (error: Throwable) {
            Result.failure(error)
        }
    }
    try {
        val result = try {
            withTimeoutOrNull(timeoutMs.milliseconds) { work.await() }
                ?: Result.failure(IOException("No answer within ${timeoutMs / 1000} s"))
        } catch (cancelled: CancellationException) {
            currentCoroutineContext().ensureActive()
            Result.failure(IOException("Cancelled", cancelled))
        }
        return ResolutionEvent.Outcome(provider, result)
    } finally {
        work.cancel()
    }
}

internal fun resolveProgress(
    servers: List<VideoServer>,
    completed: Int,
    total: Int,
    failedProviders: List<String>,
    isComplete: Boolean
): ServerResolution = ServerResolution(servers, completed, total, failedProviders.toList(), isComplete)

internal fun sourcesFingerprint(providers: List<ExtensionStreamProvider>, inOrder: Boolean): String =
    providers.joinToString(separator = "|", postfix = if (inOrder) "#ordered" else "#all") { provider ->
        "${provider.id}@${provider.versionCode}@${provider.priority}@${provider.isEnabled}@${provider.isFallback}"
    }

internal fun effectiveHeightCap(appSettings: AppSettingsStore, dataGuard: StreamDataGuard): Int {
    val settings = appSettings.current
    val metered = if (dataGuard.meteredNow) settings.meteredMaxHeight else 0
    return listOf(settings.streamMaxHeight, metered).filter { it > 0 }.minOrNull() ?: 0
}
