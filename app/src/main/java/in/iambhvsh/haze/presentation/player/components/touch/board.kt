@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.player.components.touch

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.ClosedCaptionDisabled
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.presentation.player.ServersState
import `in`.iambhvsh.haze.presentation.player.session.SleepTimer
import io.github.ivorisnoob.smoothmotion.media3.describe
import `in`.iambhvsh.haze.presentation.player.components.ScrollingPage
import `in`.iambhvsh.haze.presentation.player.components.settings.PlayerSettingsActions
import `in`.iambhvsh.haze.presentation.player.components.settings.PlayerSettingsModel
import `in`.iambhvsh.haze.presentation.player.components.settings.PlayerSettingsPage
import `in`.iambhvsh.haze.presentation.player.components.settings.SubtitleLoadingState
import `in`.iambhvsh.haze.presentation.player.components.settings.formatSpeed
import `in`.iambhvsh.haze.presentation.player.components.settings.kind
import `in`.iambhvsh.haze.presentation.player.components.settings.otherLanguageServers
import `in`.iambhvsh.haze.presentation.player.components.settings.remainingLabel

@Composable
internal fun BoardPage(model: PlayerSettingsModel, actions: PlayerSettingsActions, onOpen: (PlayerSettingsPage) -> Unit) {
    val tiles = boardTiles(model, actions, onOpen)
    // Two to a row; one left without a neighbour takes the whole row.
    val rows = buildList {
        var waiting: BoardTileData? = null
        tiles.forEach { tile ->
            val left = waiting
            when {
                tile.wide -> {
                    left?.let { add(listOf(it)) }
                    waiting = null
                    add(listOf(tile))
                }
                left != null -> {
                    add(listOf(left, tile))
                    waiting = null
                }
                else -> waiting = tile
            }
        }
        waiting?.let { add(listOf(it)) }
    }
    ScrollingPage {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { tile -> BoardTile(tile, flat = row.size == 1, Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun boardTiles(model: PlayerSettingsModel, actions: PlayerSettingsActions, onOpen: (PlayerSettingsPage) -> Unit): List<BoardTileData> = buildList {
    val off = stringResource(R.string.misc_off)
    val on = stringResource(R.string.misc_on)
    val subtitle = model.selectedSubtitle?.takeUnless { it.isDisabled }
    add(
        BoardTileData(
            if (subtitle != null) Icons.Default.ClosedCaption else Icons.Default.ClosedCaptionDisabled,
            stringResource(R.string.sheet_subtitles),
            subtitle?.label ?: if (model.subtitleOptions.isEmpty()) stringResource(R.string.misc_none_available) else off,
            lit = subtitle != null,
            busy = subtitle != null && model.subtitleLoadingState == SubtitleLoadingState.LOADING
        ) { onOpen(PlayerSettingsPage.SUBTITLES) }
    )
    val audio = model.audioOptions.firstOrNull { it.isSelected }
    val language = stringResource(R.string.sheet_audio)
    add(
        BoardTileData(
            Icons.Default.RecordVoiceOver,
            audio?.kind(model.originalLanguage)?.let { "$language · ${stringResource(it.labelRes)}" } ?: language,
            audio?.label ?: stringResource(R.string.sheet_default),
            enabled = model.audioOptions.size > 1 || model.serversState.otherLanguageServers().isNotEmpty()
        ) { onOpen(PlayerSettingsPage.AUDIO) }
    )
    val quality = stringResource(R.string.sheet_quality)
    val picked = model.selectedQuality?.takeUnless { it.isAuto }
    add(
        BoardTileData(
            Icons.Default.HighQuality,
            if (picked == null && model.activeVideoHeight > 0) stringResource(R.string.quality_active_now, quality, model.activeVideoHeight) else quality,
            picked?.label ?: stringResource(R.string.sheet_auto),
            lit = picked != null
        ) { onOpen(PlayerSettingsPage.QUALITY) }
    )
    add(
        BoardTileData(
            Icons.Default.Speed,
            stringResource(R.string.sheet_speed),
            if (model.currentSpeed == 1f) stringResource(R.string.speed_normal) else "${formatSpeed(model.currentSpeed)}×",
            lit = model.currentSpeed != 1f
        ) { onOpen(PlayerSettingsPage.SPEED) }
    )
    val looking = model.serversState is ServersState.Resolving
    add(
        BoardTileData(
            Icons.Default.Dns,
            stringResource(R.string.sheet_source),
            model.sourceLabel ?: stringResource(if (looking) R.string.sheet_searching else R.string.sheet_offline_source),
            wide = true,
            enabled = model.canChangeSource,
            busy = looking
        ) { onOpen(PlayerSettingsPage.SOURCES) }
    )
    if (model.episodes.isNotEmpty()) add(
        BoardTileData(
            Icons.Default.VideoLibrary,
            stringResource(R.string.details_episodes),
            stringResource(R.string.misc_episode_number, model.currentEpisode),
            wide = true
        ) { onOpen(PlayerSettingsPage.EPISODES) }
    )
    add(
        BoardTileData(
            Icons.AutoMirrored.Filled.VolumeUp,
            stringResource(R.string.sheet_volume_boost),
            if (model.volumeBoostPercent == 100) off else "${model.volumeBoostPercent}%",
            lit = model.volumeBoostPercent != 100
        ) { onOpen(PlayerSettingsPage.VOLUME_BOOST) }
    )
    val timer = model.sleepTimer
    add(
        BoardTileData(
            Icons.Default.Bedtime,
            stringResource(R.string.sheet_sleep_timer),
            when (timer) {
                null -> off
                is SleepTimer.EndOfEpisode -> stringResource(if (model.episodes.isEmpty()) R.string.set_sleep_end else R.string.player_end_of_episode)
                is SleepTimer.After -> timer.remainingLabel()
            },
            lit = timer != null
        ) { onOpen(PlayerSettingsPage.SLEEP) }
    )
    // Only where the GPU can run it: elsewhere the switch would read "on" and do nothing.
    model.smoothMotion?.takeIf { it.isSupported }?.let { smooth ->
        val smoothStatus by smooth.status.collectAsState()
        add(
            BoardTileData(
                Icons.Default.SlowMotionVideo,
                stringResource(R.string.st_smooth_motion),
                if (smooth.enabled) smoothStatus.describe() else off,
                lit = smooth.enabled,
                switch = smooth.enabled
            ) { actions.onSmoothMotionToggle?.invoke(!smooth.enabled) }
        )
    }
    if (model.zoomToFillAvailable) add(
        BoardTileData(
            Icons.Default.CropFree,
            stringResource(R.string.vp_zoom_to_fill),
            if (model.zoomToFill) on else off,
            lit = model.zoomToFill,
            switch = model.zoomToFill
        ) { actions.onZoomToFillChange(!model.zoomToFill) }
    )
}
