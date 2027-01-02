package `in`.iambhvsh.haze.presentation.player.session

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import `in`.iambhvsh.haze.data.local.entity.LOCAL_MEDIA_TYPE
import `in`.iambhvsh.haze.domain.model.WatchProgress
import kotlinx.coroutines.launch
import kotlin.math.abs

@OptIn(UnstableApi::class)
internal fun PlaybackSession.recordProgress(force: Boolean, ended: Boolean = false) {
    val item = _nowPlaying.value ?: return
    val active: Player = if (castConnected) {
        val remote = castPlayer ?: return
        // The screen may already describe the next item while the TV still plays the last one.
        if (remote.currentMediaItem?.mediaId != item.key) return
        remote
    } else {
        if (!localPlayerCreated) return
        val playingUri = player.currentMediaItem?.localConfiguration?.uri ?: return
        // The screen may already describe the next item while the player still plays the last one.
        if (playingUri != Uri.parse(item.mediaUri)) return
        player
    }
    val duration = active.duration.takeIf { it != C.TIME_UNSET && it > 0 } ?: return
    val position = if (ended) duration else active.currentPosition.coerceAtLeast(0L)
    saveProgress(item, position, duration, force)
}

/** Saves the TV's last known position when the session ends (its player is empty by then). */
internal fun PlaybackSession.recordProgressAt(position: Long, duration: Long) {
    val item = _nowPlaying.value ?: return
    if (castRequestedKey != item.key || duration <= 0L) return
    saveProgress(item, position, duration, force = true)
}

private fun PlaybackSession.saveProgress(item: NowPlaying, position: Long, duration: Long, force: Boolean) {
    if (position < WatchProgress.MIN_SAVED_POSITION_MS) return
    // An imported file is not a title: it would show up in Continue Watching and History with
    // nothing to open.
    if (item.mediaType == LOCAL_MEDIA_TYPE) return
    // Watch history is paused: nothing is recorded, so nothing is queued next either.
    if (appSettingsStore.current.pauseWatchHistory) return

    val key = item.key
    val completed = position.toFloat() / duration >= WatchProgress.COMPLETION_FRACTION
    if (completed && completionRecordedFor == key) return
    if (!force && !completed && abs(position - lastSavedPositionMs) < SessionConstants.PROGRESS_SAVE_INTERVAL_MS) return

    lastSavedPositionMs = position
    watchProgressRepository.record(
        WatchProgress(
            tmdbId = item.tmdbId,
            mediaType = item.mediaType,
            season = item.season,
            episode = item.episode,
            title = item.title,
            episodeTitle = item.episodeTitle,
            posterPath = item.posterPath,
            backdropPath = item.backdropPath,
            stillPath = item.stillPath,
            positionMs = position,
            durationMs = duration,
            completed = completed
        )
    )
    if (completed) {
        completionRecordedFor = key
        queueNext(item)
    }
}

/** Surfaces the following episode in Continue Watching once this one is finished. */
private fun PlaybackSession.queueNext(item: NowPlaying) {
    val next = item.next ?: return
    scope.launch {
        val existing = watchProgressRepository.get(item.mediaType, item.tmdbId, next.season, next.episode)
        if (existing?.completed == true) return@launch
        val queuedAt = System.currentTimeMillis() + 1
        watchProgressRepository.record(
            existing?.copy(updatedAt = queuedAt) ?: WatchProgress(
                tmdbId = item.tmdbId,
                mediaType = item.mediaType,
                season = next.season,
                episode = next.episode,
                title = item.title,
                episodeTitle = next.title,
                posterPath = item.posterPath,
                backdropPath = item.backdropPath,
                stillPath = next.stillPath,
                updatedAt = queuedAt
            )
        )
    }
}
