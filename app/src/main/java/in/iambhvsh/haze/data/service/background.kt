package `in`.iambhvsh.haze.data.service

import androidx.annotation.OptIn
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.offline.DownloadManager
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Prevents Android 12+ background foreground-service crashes in Media3 when downloads wait for
 * Wi-Fi or the sticky service restarts; pauses until the app returns to foreground.
 */
@OptIn(UnstableApi::class)
@Singleton
class DownloadBackgroundGate @Inject constructor(
    private val downloadManager: DownloadManager
) : DefaultLifecycleObserver {

    private var observing = false
    private var holding = false

    /** Main thread, from the service's onCreate. */
    fun onServiceCreated() {
        val lifecycle = ProcessLifecycleOwner.get().lifecycle
        if (!observing) {
            observing = true
            lifecycle.addObserver(this)
        }
        if (!lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) hold()
    }

    override fun onStart(owner: LifecycleOwner) {
        if (holding) {
            holding = false
            downloadManager.resumeDownloads()
        }
    }

    override fun onStop(owner: LifecycleOwner) {
        if (downloadManager.isWaitingForRequirements) hold()
    }

    private fun hold() {
        holding = true
        downloadManager.pauseDownloads()
    }
}
