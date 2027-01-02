package `in`.iambhvsh.haze.presentation.player

import android.content.Intent
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import `in`.iambhvsh.haze.presentation.player.session.PlaybackSession
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/** Hosts the singleton [PlaybackSession] as a foreground service for background playback and notifications. */
@AndroidEntryPoint
class PlaybackService : MediaSessionService() {

    @Inject lateinit var playbackSession: PlaybackSession

    override fun onCreate() {
        super.onCreate()
        // Plain start intents don't trigger onGetSession; register explicitly so the notification posts.
        addSession(playbackSession.mediaSession)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession =
        playbackSession.mediaSession

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        // Queue lives only in memory, so restarting an empty background process has no value.
        return START_NOT_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = playbackSession.player
        if (!player.playWhenReady || player.mediaItemCount == 0) stopSelf()
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        // Media3 doesn't detach a surviving session on destroy.
        sessions.forEach { removeSession(it) }
        playbackSession.notificationServiceStopped()
        super.onDestroy()
    }
}
