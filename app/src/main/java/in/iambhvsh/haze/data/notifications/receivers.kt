package `in`.iambhvsh.haze.data.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds

/** Fires the daily episode check off the main thread; AlarmManager holds a wake window. */
@AndroidEntryPoint
class EpisodeCheckReceiver : BroadcastReceiver() {

    @Inject
    lateinit var notifier: EpisodeNotifier

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != EpisodeAlarm.ACTION_CHECK) return
        val pending = goAsync()
        scope.launch {
            try {
                // Bound runtime under the broadcast ANR window.
                try {
                    withTimeoutOrNull(CHECK_BUDGET) { notifier.checkOnce() }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // Unreached shows are picked up on the next run.
                }
            } finally {
                pending.finish()
            }
        }
    }

    private companion object {
        val CHECK_BUDGET = 45.seconds
    }
}

/** Re-arms the daily check after a reboot; alarms don't survive power cycles. */
@AndroidEntryPoint
class BootReceiver : BroadcastReceiver() {

    @Inject
    lateinit var settings: `in`.iambhvsh.haze.data.settings.AppSettingsStore

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        if (settings.current.episodeNotifications) {
            EpisodeAlarm.schedule(context.applicationContext)
        }
    }
}
