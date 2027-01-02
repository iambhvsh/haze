@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.player.components.settings

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.presentation.player.sourceSummary
import `in`.iambhvsh.haze.presentation.player.components.SourcesPageActions

internal fun LazyListScope.audioPage(
    model: PlayerSettingsModel,
    actions: PlayerSettingsActions,
    sourceActions: SourcesPageActions,
    onDone: () -> Unit
) {
    val options = model.audioOptions
    if (options.isNotEmpty()) {
        item(key = "audio-this-stream") { AudioGroupLabel(stringResource(R.string.audio_in_stream)) }
    }
    itemsIndexed(options, key = { _, option -> "${option.groupIndex}:${option.trackIndex}" }) { index, option ->
        val kind = option.kind(model.originalLanguage)
        SelectableRow(
            selected = option.isSelected,
            index = index,
            count = options.size,
            title = option.label,
            supporting = listOfNotNull(
                when (kind) {
                    AudioKind.ORIGINAL -> stringResource(R.string.player_original_audio)
                    AudioKind.DUB -> stringResource(R.string.player_dub)
                    null -> null
                },
                option.detail
            ).joinToString(" · ").ifEmpty { null },
            onClick = {
                actions.onAudioSelected(option)
                onDone()
            }
        )
    }
    // Dubs usually come from a separate route rather than as a track in the same stream.
    val others = model.serversState.otherLanguageServers()
    if (others.isNotEmpty()) {
        item(key = "audio-other-sources") { AudioGroupLabel(stringResource(R.string.audio_from_other)) }
        itemsIndexed(others, key = { _, server -> "server:${server.id}" }) { index, server ->
            val haptics = LocalHapticFeedback.current
            SelectableRow(
                selected = false,
                index = index,
                count = others.size,
                title = server.audioLanguage.orEmpty(),
                supporting = listOfNotNull(
                    if (server.audioLanguage.equals(model.originalLanguageName(), ignoreCase = true)) {
                        stringResource(R.string.player_original_audio)
                    } else {
                        stringResource(R.string.player_dub)
                    },
                    stringResource(R.string.audio_from_server, server.name),
                    server.sourceSummary(LocalContext.current)
                ).joinToString(" · "),
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                    sourceActions.onSelect(server)
                }
            )
        }
    }
    item(key = "audio-note") {
        Text(
            text = stringResource(R.string.player_remember_choice),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp)
        )
    }
}

// endregion

// region Speed

@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.speedPage(
    model: PlayerSettingsModel,
    actions: PlayerSettingsActions
) {
    item(key = "speed-value") {
        Text(
            text = if (model.currentSpeed == 1f) "1×" else "${formatSpeed(model.currentSpeed)}×",
            style = MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.Black,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        )
    }
    item(key = "speed-options") {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            maxItemsInEachRow = 4
        ) {
            SPEED_OPTIONS.forEach { speed ->
                ToggleButton(
                    checked = speed == model.currentSpeed,
                    onCheckedChange = { actions.onSpeedSelected(speed) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (speed == 1f) stringResource(R.string.speed_normal) else "${formatSpeed(speed)}×", maxLines = 1)
                }
            }
        }
    }
}

// endregion

// region Subtitles
