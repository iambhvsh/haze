package `in`.iambhvsh.haze.presentation.player.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CastConnected
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.ClosedCaptionDisabled
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.media3.common.C
import androidx.media3.common.Player
import coil3.compose.AsyncImage
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import `in`.iambhvsh.haze.presentation.player.session.CastAudioOption
import `in`.iambhvsh.haze.presentation.player.session.CastError
import `in`.iambhvsh.haze.presentation.player.session.CastStreamOptions
import `in`.iambhvsh.haze.presentation.player.session.CastSubtitleOption
import `in`.iambhvsh.haze.presentation.player.session.CastSubtitles
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds
import `in`.iambhvsh.haze.presentation.player.components.cast.CastProblem
import `in`.iambhvsh.haze.presentation.player.components.cast.CastRemoteSheets
import `in`.iambhvsh.haze.presentation.player.components.cast.LittleTv
import `in`.iambhvsh.haze.presentation.player.components.controls.EndsAtLabel
import `in`.iambhvsh.haze.presentation.player.components.controls.Timeline
import `in`.iambhvsh.haze.presentation.player.components.touch.HudAction
import `in`.iambhvsh.haze.presentation.player.components.touch.HudGroup
import `in`.iambhvsh.haze.presentation.player.components.touch.TimelineLook
import `in`.iambhvsh.haze.presentation.player.components.touch.TransportGroup
import `in`.iambhvsh.haze.presentation.player.components.touch.VideoTheme

/**
 * Stands in for the video while it plays on a TV: the phone is the remote. A small TV shows what is
 * on and glows while it plays, over the same controls the player has. In a slot too short for the
 * TV, only the controls are left.
 */
@Composable
fun CastPlaybackView(
    castPlayer: Player,
    deviceName: String,
    artworkUrl: String?,
    isLoading: Boolean,
    error: CastError?,
    subtitles: CastSubtitles,
    streamOptions: CastStreamOptions,
    seekStepSeconds: Int,
    onSelectSubtitle: (CastSubtitleOption?) -> Unit,
    onSelectQuality: (Int) -> Unit,
    onSelectAudio: (CastAudioOption) -> Unit,
    onRetry: () -> Unit,
    onChooseSource: (() -> Unit)?,
    onNextClick: (() -> Unit)?,
    onBackClick: () -> Unit,
    onCastClick: (() -> Unit)?,
    onPlaybackEnded: () -> Unit,
    onPlaybackReady: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isPlaying by remember { mutableStateOf(castPlayer.isPlaying) }
    var playWhenReady by remember { mutableStateOf(castPlayer.playWhenReady) }
    var isBuffering by remember { mutableStateOf(castPlayer.playbackState == Player.STATE_BUFFERING) }
    var position by remember { mutableLongStateOf(castPlayer.currentPosition) }
    var duration by remember { mutableLongStateOf(0L) }
    var scrubbing by remember { mutableStateOf(false) }
    var showSubtitles by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }

    val latestEnded by rememberUpdatedState(onPlaybackEnded)
    val latestReady by rememberUpdatedState(onPlaybackReady)
    DisposableEffect(castPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlayWhenReadyChanged(ready: Boolean, reason: Int) {
                playWhenReady = ready
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                when (playbackState) {
                    Player.STATE_READY -> latestReady()
                    Player.STATE_ENDED -> latestEnded()
                }
            }
        }
        castPlayer.addListener(listener)
        onDispose { castPlayer.removeListener(listener) }
    }
    LaunchedEffect(castPlayer) {
        while (true) {
            if (!scrubbing) position = castPlayer.currentPosition.coerceAtLeast(0L)
            duration = castPlayer.duration.takeIf { it != C.TIME_UNSET && it > 0 } ?: 0L
            delay(500.milliseconds)
        }
    }

    fun seekTo(target: Long) {
        val inside = if (duration > 0) target.coerceIn(0L, duration) else target.coerceAtLeast(0L)
        castPlayer.seekTo(inside)
        position = inside
    }

    val hasSettings = onChooseSource != null || streamOptions.qualities.size > 1 || streamOptions.audios.size > 1
    val problem = error?.takeIf { !isLoading }

    VideoTheme(enabled = true) {
        val colors = MaterialTheme.colorScheme
        BoxWithConstraints(modifier.background(colors.scrim)) {
            val roomy = maxHeight >= 300.dp
            val beside = roomy && maxWidth >= 560.dp
            val edge = if (roomy) 12.dp else 10.dp
            if (artworkUrl != null) AsyncImage(
                model = artworkUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.5f,
                modifier = Modifier.fillMaxSize().blur(28.dp)
            )
            Box(Modifier.fillMaxSize().background(colors.scrim.copy(alpha = 0.45f)))

            val subtitlesOnTv = stringResource(R.string.player_subtitles_on_tv)
            val captions = if (subtitles.options.isEmpty()) null else HudAction(
                if (subtitles.activeId != null) Icons.Default.ClosedCaption else Icons.Default.ClosedCaptionDisabled,
                if (roomy) stringResource(R.string.player_subtitles) else subtitlesOnTv,
                inWords = roomy,
                lit = subtitles.activeId != null
            ) { showSubtitles = true }
            val settings = if (!hasSettings) null
            else HudAction(Icons.Default.Settings, stringResource(R.string.player_playback_settings)) { showSettings = true }

            Column(Modifier.fillMaxSize()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(start = edge, end = edge, top = 8.dp)
                ) {
                    HudGroup(listOf(HudAction(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.cd_back), onClick = onBackClick)))
                    Spacer(Modifier.weight(1f))
                    HudGroup(
                        buildList {
                            if (!roomy) {
                                captions?.let(::add)
                                settings?.let(::add)
                            }
                            onCastClick?.let { add(HudAction(Icons.Default.CastConnected, deviceName, inWords = true, onClick = it)) }
                        }
                    )
                }

                val transport: @Composable () -> Unit = {
                    if (problem != null) CastProblem(problem, onRetry, onChooseSource)
                    else {
                        val aside by animateFloatAsState(if (scrubbing) 0f else 1f, ExpressiveMotion.effectsSpec(), label = "Step aside")
                        TransportGroup(
                            tall = 72.dp,
                            seekStepSeconds = seekStepSeconds,
                            isPlaying = playWhenReady,
                            isBuffering = isLoading || isBuffering,
                            onRewind = { seekTo(castPlayer.currentPosition - seekStepSeconds * 1_000L) },
                            onPauseToggle = { if (playWhenReady) castPlayer.pause() else castPlayer.play() },
                            onForward = { seekTo(castPlayer.currentPosition + seekStepSeconds * 1_000L) },
                            playLabel = stringResource(R.string.player_play_on_tv),
                            pauseLabel = stringResource(R.string.player_pause_on_tv),
                            modifier = Modifier.graphicsLayer { alpha = aside }
                        )
                    }
                }
                val tv: @Composable (Modifier) -> Unit = { place ->
                    Box(place, contentAlignment = Alignment.Center) { LittleTv(artworkUrl, on = isPlaying && problem == null) }
                }
                when {
                    beside -> Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp)
                    ) {
                        tv(Modifier.weight(1f).fillMaxHeight())
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { transport() }
                    }
                    roomy -> Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 24.dp)
                    ) {
                        tv(Modifier.weight(1f).fillMaxWidth().padding(top = 4.dp, bottom = 12.dp))
                        transport()
                    }
                    else -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { transport() }
                }

                Column(Modifier.fillMaxWidth().padding(start = edge, end = edge, bottom = if (roomy) 12.dp else 2.dp)) {
                    Timeline(
                        roomy = roomy,
                        currentTime = position,
                        totalTime = duration,
                        onSeek = ::seekTo,
                        onTimelineDrag = { scrubbing = it },
                        onScrub = {},
                        look = TimelineLook(buffered = 0f, segments = emptyList())
                    ) {
                        if (!roomy) onNextClick?.let { HudGroup(listOf(HudAction(Icons.Default.SkipNext, stringResource(R.string.action_next_episode), onClick = it)), small = true) }
                    }
                    if (roomy) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        HudGroup(listOfNotNull(captions, settings))
                        Spacer(Modifier.weight(1f))
                        if (beside) EndsAtLabel(position, duration, speed = 1f)
                        onNextClick?.let { HudGroup(listOf(HudAction(Icons.Default.SkipNext, stringResource(R.string.action_next_episode), inWords = true, onClick = it))) }
                    }
                }
            }
        }
    }

    CastRemoteSheets(
        showSubtitles = showSubtitles,
        showSettings = showSettings,
        subtitles = subtitles,
        streamOptions = streamOptions,
        onSelectSubtitle = onSelectSubtitle,
        onSelectQuality = onSelectQuality,
        onSelectAudio = onSelectAudio,
        onChooseSource = onChooseSource,
        onDismissSubtitles = { showSubtitles = false },
        onDismissSettings = { showSettings = false }
    )
}
