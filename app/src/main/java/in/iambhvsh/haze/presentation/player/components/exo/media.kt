package `in`.iambhvsh.haze.presentation.player.components.exo

import android.net.Uri
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.exoplayer.ExoPlayer
import `in`.iambhvsh.haze.data.remote.model.SubtitleDto
import `in`.iambhvsh.haze.data.subtitles.isStoryboardSubtitleTrack

internal fun buildSubtitleConfigurations(subs: List<SubtitleDto>): List<MediaItem.SubtitleConfiguration> =
    subs.filterNot {
        it.isSideloadOnly() || isStoryboardSubtitleTrack(it.url, it.display, it.id)
    }.map { sub ->
        val isSrt = sub.url.lowercase().contains("srt") || sub.url.lowercase().contains("subrip")
        val format = if (isSrt) "application/x-subrip" else "text/vtt"
        MediaItem.SubtitleConfiguration.Builder(Uri.parse(sub.url))
            .setMimeType(format)
            .setLanguage(sub.language ?: "en")
            .setLabel(sub.display ?: displayLanguageOrNull("en").orEmpty())
            .setId(sub.id)
            .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
            .setRoleFlags(C.ROLE_FLAG_SUBTITLE)
            .build()
    }

@Composable
internal fun rememberPlayerMediaMetadata(
    title: String,
    subtitle: String,
    artworkUri: String?
): MediaMetadata = remember(title, subtitle, artworkUri) {
    val cleanSubtitle = subtitle.takeIf { it.isNotBlank() }
    MediaMetadata.Builder()
        .setTitle(title)
        .setDisplayTitle(title)
        .setArtist(cleanSubtitle ?: "Haze")
        .setSubtitle(cleanSubtitle)
        .setAlbumTitle("Haze")
        .setMediaType(
            if (cleanSubtitle != null) MediaMetadata.MEDIA_TYPE_TV_SHOW
            else MediaMetadata.MEDIA_TYPE_MOVIE
        )
        .setArtworkUri(artworkUri?.let(Uri::parse))
        .build()
}

@Composable
internal fun PlayerSourceEffect(
    exoPlayer: ExoPlayer,
    videoUrl: String,
    mimeType: String?,
    mediaMetadata: MediaMetadata,
    remoteSubtitles: List<SubtitleDto>,
    requestHeaders: Map<String, String>,
    initialPositionMs: Long,
    applyRequestHeaders: (headers: Map<String, String>, streamUrl: String) -> Unit,
    onBufferingStart: () -> Unit
) {
    fun buildMediaItem(): MediaItem.Builder =
        MediaItem.Builder()
            .setUri(videoUrl)
            .setMimeType(mimeType)
            .setMediaMetadata(mediaMetadata)

    var appliedHeaders by remember(videoUrl) { mutableStateOf(requestHeaders) }
    LaunchedEffect(exoPlayer, videoUrl, remoteSubtitles, requestHeaders) {
        val currentMediaItem = exoPlayer.currentMediaItem
        val currentUri = currentMediaItem?.localConfiguration?.uri
        val newUri = Uri.parse(videoUrl)

        val embeddable = remoteSubtitles.filterNot {
            it.isSideloadOnly() || isStoryboardSubtitleTrack(it.url, it.display, it.id)
        }

        if (currentUri != newUri || appliedHeaders != requestHeaders) {
            applyRequestHeaders(requestHeaders, videoUrl)
            appliedHeaders = requestHeaders
            val mediaItemBuilder = buildMediaItem()
            val configs = buildSubtitleConfigurations(remoteSubtitles)
            if (configs.isNotEmpty()) {
                mediaItemBuilder.setSubtitleConfigurations(configs)
            }
            exoPlayer.setMediaItem(mediaItemBuilder.build(), initialPositionMs.coerceAtLeast(0L))
            exoPlayer.prepare()
            exoPlayer.play()
            onBufferingStart()
        } else if (embeddable.isNotEmpty() &&
            currentMediaItem.localConfiguration?.subtitleConfigurations?.size != embeddable.size
        ) {
            val wasPlaying = exoPlayer.isPlaying
            val mediaItemBuilder = buildMediaItem()
            val configs = buildSubtitleConfigurations(remoteSubtitles)
            mediaItemBuilder.setSubtitleConfigurations(configs)
            exoPlayer.setMediaItem(mediaItemBuilder.build(), false)
            exoPlayer.prepare()
            if (wasPlaying) exoPlayer.play()
            Log.i("PlayerSubtitles", "Sideloaded ${configs.size} subtitles successfully")
        }
    }
}
