package `in`.iambhvsh.haze.presentation.player.components.exo

import android.content.Context
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.media3.exoplayer.ExoPlayer
import `in`.iambhvsh.haze.data.remote.model.SubtitleDto
import `in`.iambhvsh.haze.data.subtitles.isStoryboardCue
import `in`.iambhvsh.haze.data.subtitles.isSubtitleAd
import `in`.iambhvsh.haze.data.subtitles.parseSubtitles
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.time.Duration.Companion.milliseconds
import `in`.iambhvsh.haze.presentation.player.components.CaptionReplay
import `in`.iambhvsh.haze.presentation.player.components.settings.SUBTITLES_OFF
import `in`.iambhvsh.haze.presentation.player.components.settings.SubtitleLoadingState
import `in`.iambhvsh.haze.presentation.player.components.settings.sameLanguage

@Composable
internal fun PlayerSubtitleEffects(
    state: PlayerState,
    exoPlayer: ExoPlayer,
    context: Context,
    videoUrl: String,
    requestHeaders: Map<String, String>,
    remoteSubtitles: List<SubtitleDto>,
    preferredSubtitleLanguage: String?,
    autoQualityLabel: String,
    externalSourceLabel: String,
    loadSubtitleText: suspend (url: String, headers: Map<String, String>, language: String?) -> String
) {
    LaunchedEffect(videoUrl) {
        state.activeVideoHeight = 0
        state.videoAspect = null
        state.subtitleChoiceMade = false
        state.captionReplay = null
        state.selectedSubtitle = null
        state.manualCues = emptyList()
        state.currentSubtitleText = ""
        state.subtitleLoadingState = SubtitleLoadingState.IDLE
        state.manualSkipUsed = false
    }

    LaunchedEffect(state.selectedSubtitle) { state.subtitleOffsetMs = 0L }

    LaunchedEffect(state.selectedSubtitle, requestHeaders) {
        val sub = state.selectedSubtitle
        val urlStr = sub?.url
        if (urlStr != null) {
            state.subtitleLoadingState = SubtitleLoadingState.LOADING
            try {
                val raw = loadSubtitleText(urlStr, sub.headers.ifEmpty { requestHeaders }, sub.language)
                state.manualCues = withContext(Dispatchers.Default) {
                    parseSubtitles(raw).filterNot { it.text.isSubtitleAd() || it.text.isStoryboardCue() }
                }
                state.subtitleLoadingState = if (state.manualCues.isNotEmpty()) SubtitleLoadingState.SUCCESS else SubtitleLoadingState.ERROR
                Log.i("PlayerSubtitles", "Parsed ${state.manualCues.size} cues for manual sync")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("PlayerSubtitles", "Failed to load sideloaded subtitles: ${e.message}")
                state.manualCues = emptyList()
                state.subtitleLoadingState = SubtitleLoadingState.ERROR
            }
        } else {
            state.manualCues = emptyList()
            state.subtitleLoadingState = SubtitleLoadingState.IDLE
        }
    }

    LaunchedEffect(state.captionReplay != null) {
        val option = state.captionReplay?.option ?: return@LaunchedEffect
        if (option.trackIndex == -1) {
            exoPlayer.pause()
            withTimeoutOrNull(CaptionReplay.WAIT_MS.milliseconds) {
                snapshotFlow { state.subtitleLoadingState }.first {
                    it == SubtitleLoadingState.SUCCESS || it == SubtitleLoadingState.ERROR
                }
            }
            exoPlayer.play()
        }
        while (true) {
            val running = state.captionReplay ?: return@LaunchedEffect
            if (running.isOver(exoPlayer.currentPosition)) break
            delay(200.milliseconds)
        }
        state.captionReplay = null
        state.applySubtitle(exoPlayer, null)
    }

    LaunchedEffect(remoteSubtitles) {
        state.parseTracksFromPlayer(exoPlayer, exoPlayer.currentTracks, remoteSubtitles, preferredSubtitleLanguage, context, autoQualityLabel, externalSourceLabel)
    }

    LaunchedEffect(state.subtitleOptions, state.audioOptions, preferredSubtitleLanguage) {
        if (state.subtitleChoiceMade) return@LaunchedEffect
        if (preferredSubtitleLanguage == SUBTITLES_OFF) {
            state.subtitleChoiceMade = true
            state.applySubtitle(exoPlayer, null)
            return@LaunchedEffect
        }
        val appLanguage = Locale.getDefault().language.takeIf { it.isNotBlank() } ?: "en"
        val targetLanguage = preferredSubtitleLanguage ?: run {
            val activeAudio = state.audioOptions.firstOrNull { it.isSelected }?.language
            if (sameLanguage(activeAudio, appLanguage)) return@LaunchedEffect
            appLanguage
        }
        val match = state.subtitleOptions
            .filter { !it.isDisabled && sameLanguage(it.language, targetLanguage) }
            .minByOrNull { if (it.trackIndex != -1) 0 else 1 }
            ?: return@LaunchedEffect
        state.subtitleChoiceMade = true
        state.captionReplay = null
        state.applySubtitle(exoPlayer, match)
    }
}
