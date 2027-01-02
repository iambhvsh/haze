@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.player.components.settings

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.presentation.player.ServersState
import `in`.iambhvsh.haze.presentation.player.session.SleepTimer
import `in`.iambhvsh.haze.presentation.player.sourceSummary
import io.github.ivorisnoob.smoothmotion.media3.describe

internal fun LazyListScope.mainPage(
    model: PlayerSettingsModel,
    actions: PlayerSettingsActions,
    onNavigate: (PlayerSettingsPage) -> Unit
) {
    val isResolving = model.serversState is ServersState.Resolving
    val hasSubtitles = model.subtitleOptions.isNotEmpty()
    val rows = buildList {
        if (model.episodes.isNotEmpty()) {
            add(
                MainRow(
                    icon = Icons.Default.VideoLibrary,
                    key = "episodes",
                    group = MainGroup.STREAM,
                    title = { stringResource(R.string.details_episodes) },
                    value = { stringResource(R.string.misc_episode_number, model.currentEpisode) },
                    onClick = { onNavigate(PlayerSettingsPage.EPISODES) }
                )
            )
        }
        add(
            MainRow(
                icon = Icons.Default.Dns,
                key = "source",
                group = MainGroup.STREAM,
                title = { stringResource(R.string.sheet_source) },
                value = {
                    model.sourceLabel ?: if (isResolving) stringResource(R.string.sheet_searching)
                    else stringResource(R.string.sheet_offline_source)
                },
                supporting = { model.sourceSummary },
                enabled = model.canChangeSource,
                busy = isResolving,
                onClick = { onNavigate(PlayerSettingsPage.SOURCES) }
            )
        )
        val selectedAudio = model.audioOptions.firstOrNull { it.isSelected }
        val otherLanguages = model.serversState.otherLanguageServers()
        add(
            MainRow(
                icon = Icons.Default.RecordVoiceOver,
                key = "audio",
                group = MainGroup.SOUND,
                title = { stringResource(R.string.sheet_audio) },
                value = {
                    selectedAudio?.let { audio ->
                        listOfNotNull(
                            audio.label,
                            audio.kind(model.originalLanguage)?.labelRes?.let { stringResource(it) }
                        ).joinToString(" · ")
                    } ?: stringResource(R.string.sheet_default)
                },
                supporting = {
                    when {
                        otherLanguages.isNotEmpty() -> stringResource(R.string.audio_more_sources, otherLanguages.size)
                        model.audioOptions.size > 1 -> stringResource(R.string.audio_languages_count, model.audioOptions.size)
                        else -> null
                    }
                },
                enabled = model.audioOptions.size > 1 || otherLanguages.isNotEmpty(),
                onClick = { onNavigate(PlayerSettingsPage.AUDIO) }
            )
        )
        add(
            MainRow(
                icon = Icons.AutoMirrored.Filled.VolumeUp,
                key = "volume-boost",
                group = MainGroup.SOUND,
                title = { stringResource(R.string.sheet_volume_boost) },
                value = { "${model.volumeBoostPercent}%" },
                onClick = { onNavigate(PlayerSettingsPage.VOLUME_BOOST) }
            )
        )
        add(
            MainRow(
                icon = Icons.Default.HighQuality,
                key = "quality",
                group = MainGroup.STREAM,
                title = { stringResource(R.string.sheet_quality) },
                value = { qualityDisplayLabel(model.selectedQuality, model.activeVideoHeight) },
                onClick = { onNavigate(PlayerSettingsPage.QUALITY) }
            )
        )
        // Only where the GPU can run it: elsewhere the switch would read "on" and do nothing.
        if (model.smoothMotion?.isSupported == true) {
            val sm = model.smoothMotion
            add(
                MainRow(
                    icon = Icons.Default.SlowMotionVideo,
                    key = "smooth-motion",
                    group = MainGroup.PICTURE,
                    title = { stringResource(R.string.st_smooth_motion) },
                    value = {
                        if (sm.enabled) sm.status.collectAsState().value.describe()
                        else stringResource(R.string.misc_off)
                    },
                    kind = MainRowKind.Toggle(sm.enabled),
                    onClick = { actions.onSmoothMotionToggle?.invoke(!sm.enabled) }
                )
            )
        }
        if (model.zoomToFillAvailable) {
            add(
                MainRow(
                    icon = Icons.Default.CropFree,
                    key = "zoom-to-fill",
                    group = MainGroup.PICTURE,
                    title = { stringResource(R.string.vp_zoom_to_fill) },
                    value = {
                        stringResource(if (model.zoomToFill) R.string.misc_on else R.string.misc_off)
                    },
                    kind = MainRowKind.Toggle(model.zoomToFill),
                    onClick = { actions.onZoomToFillChange(!model.zoomToFill) }
                )
            )
        }
        add(
            MainRow(
                icon = Icons.Default.Speed,
                key = "speed",
                group = MainGroup.STREAM,
                title = { stringResource(R.string.sheet_speed) },
                value = { formatSpeedLabel(model.currentSpeed) },
                onClick = { onNavigate(PlayerSettingsPage.SPEED) }
            )
        )
        add(
            MainRow(
                icon = Icons.Default.ClosedCaption,
                key = "subtitles",
                group = MainGroup.SOUND,
                title = { stringResource(R.string.sheet_subtitles) },
                value = {
                    when {
                        !hasSubtitles -> stringResource(R.string.misc_none_available)
                        model.selectedSubtitle == null || model.selectedSubtitle.isDisabled ->
                            stringResource(R.string.misc_off)
                        else -> model.selectedSubtitle.label
                    }
                },
                enabled = hasSubtitles,
                onClick = { onNavigate(PlayerSettingsPage.SUBTITLES) }
            )
        )
        add(
            MainRow(
                icon = Icons.Default.FormatSize,
                key = "caption-style",
                group = MainGroup.SOUND,
                title = { stringResource(R.string.sheet_caption_style) },
                value = { "${model.captionSettings.textSizeSp.toInt()} sp" },
                onClick = { onNavigate(PlayerSettingsPage.CAPTIONS) }
            )
        )
        add(
            MainRow(
                icon = Icons.Default.Bedtime,
                key = "sleep",
                group = MainGroup.TOOLS,
                title = { stringResource(R.string.sheet_sleep_timer) },
                value = {
                    when (val timer = model.sleepTimer) {
                        null -> stringResource(R.string.misc_off)
                        is SleepTimer.EndOfEpisode -> stringResource(R.string.player_end_of_episode)
                        is SleepTimer.After -> timer.remainingLabel()
                    }
                },
                onClick = { onNavigate(PlayerSettingsPage.SLEEP) }
            )
        )
    }

    // Four short groups instead of one long list of thirteen rows: what is playing, what it
    // sounds and reads like, how the picture looks, and tools. A group with nothing available
    // (no episodes, no Smooth motion on this GPU) is left out rather than shown empty.
    for (group in MainGroup.entries) {
        val groupRows = rows.filter { it.group == group }
        if (groupRows.isEmpty()) continue
        item(key = "group:${group.name}") {
            Text(
                text = stringResource(group.titleRes),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .padding(start = 24.dp, end = 24.dp, top = if (group.ordinal == 0) 4.dp else 16.dp, bottom = 8.dp)
                    .semantics { heading() }
            )
        }
        itemsIndexed(groupRows, key = { _, row -> row.key }) { index, row ->
            MainRowItem(row, index, groupRows.size)
        }
    }
}
