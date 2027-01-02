@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package `in`.iambhvsh.haze.presentation.player.session

import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaSession
import `in`.iambhvsh.haze.MainActivity
import `in`.iambhvsh.haze.presentation.player.PlaybackService
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
internal fun PlaybackSession.startObservers() {
    // Follow the network so a cap set for mobile data applies as soon as one is joined.
    scope.launch {
        streamDataGuard.isMetered.collect { applyNetworkConstraints() }
    }
    scope.launch {
        appSettingsStore.settings.collect { settings ->
            smoothMotion?.enabled = settings.smoothMotionEnabled
            smoothMotion?.maxFps = settings.smoothMotionMaxFps
            volumeBooster.setBoostPercentage(settings.volumeBoostPercent)
        }
    }
    // Saves progress every few seconds, and remembers where the TV is (its state is gone once
    // the session ends).
    scope.launch {
        while (true) {
            delay(SessionConstants.PROGRESS_TICK_MS)
            val remote = castPlayer?.takeIf { castConnected }
            if (remote != null) {
                if (remote.currentMediaItem?.mediaId == castRequestedKey) {
                    lastCastPositionMs = remote.currentPosition
                    remote.duration.takeIf { it != C.TIME_UNSET && it > 0 }?.let { lastCastDurationMs = it }
                }
                if (remote.isPlaying) recordProgress(force = false)
            } else if (localPlayerCreated && player.isPlaying) {
                recordProgress(force = false)
            }
        }
    }
}

@OptIn(UnstableApi::class)
internal fun PlaybackSession.startPlaybackServiceImpl() {
    if (notificationServiceStarted) return
    notificationServiceStarted = true
    val intent = Intent(context, PlaybackService::class.java)
    runCatching { context.startService(intent) }
        .onFailure { notificationServiceStarted = false }
}

/** Tapping the notification opens the title that is playing. */
internal fun PlaybackSession.refreshSessionActivity() {
    if (_nowPlaying.value == null) return
    val session = mediaSessionInstance ?: return
    runCatching { session.setSessionActivity(sessionActivity()) }
}

/**
 * Opens the playing title's page, or just the app when nothing is playing. The session is
 * built after the first title is set, so this has to read the title itself.
 */
internal fun PlaybackSession.sessionActivity(): PendingIntent {
    val item = _nowPlaying.value
    val intent = if (item != null) {
        val kind = if (item.isMovie) "movie" else "tv"
        Intent(Intent.ACTION_VIEW, Uri.parse("https://www.themoviedb.org/$kind/${item.tmdbId}"))
            .setPackage(context.packageName)
    } else {
        Intent(context, MainActivity::class.java)
    }
    return PendingIntent.getActivity(
        context,
        SessionConstants.SESSION_REQUEST_CODE,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}

internal fun PlaybackSession.updateImpl(nowPlaying: NowPlaying) {
    val previous = _nowPlaying.value
    if (previous == null || !previous.matches(nowPlaying.mediaType, nowPlaying.tmdbId, nowPlaying.season, nowPlaying.episode)) {
        lastSavedPositionMs = -1L
        completionRecordedFor = null
        endedBySleepTimer = false
    }
    _nowPlaying.value = nowPlaying
    refreshSessionActivity()
    if (castConnected) syncCast()
}

internal fun PlaybackSession.setSleepTimerImpl(timer: SleepTimer?) {
    sleepJob?.cancel()
    sleepJob = null
    _sleepTimer.value = timer
    if (timer is SleepTimer.After) {
        sleepJob = scope.launch {
            delay((timer.endsAtMs - System.currentTimeMillis()).coerceAtLeast(0L))
            activePlayer.pause()
            _sleepTimer.value = null
        }
    }
}

@OptIn(UnstableApi::class)
internal fun PlaybackSession.getOrCreateMediaSession(): MediaSession =
    mediaSessionInstance ?: synchronized(SessionConstants.sessionLock) {
        mediaSessionInstance ?: MediaSession.Builder(context, player)
            .setId(SessionConstants.SESSION_ID)
            .setSessionActivity(sessionActivity())
            .build()
            .also { mediaSessionInstance = it }
    }
