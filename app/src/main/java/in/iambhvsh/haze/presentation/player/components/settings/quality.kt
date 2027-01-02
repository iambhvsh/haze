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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.key
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.playback.VolumeBooster
import `in`.iambhvsh.haze.presentation.player.components.PanelNotice

internal fun LazyListScope.qualityPage(
    model: PlayerSettingsModel,
    actions: PlayerSettingsActions,
    onDone: () -> Unit,
    onOpenSources: () -> Unit
) {
    val options = model.qualityOptions
    if (options.none { !it.isAuto }) {
        item(key = "waiting") {
            PanelNotice(
                title = stringResource(R.string.player_waiting_tracks),
                body = stringResource(R.string.player_quality_once_started)
            )
        }
    }

    itemsIndexed(options, key = { _, option -> option.label }) { index, option ->
        val selected = if (option.isAuto) {
            model.selectedQuality?.isAuto != false
        } else {
            model.selectedQuality?.label == option.label
        }
        SelectableRow(
            selected = selected,
            index = index,
            count = options.size,
            title = option.label,
            supporting = qualityOptionDescription(option, model.activeVideoHeight),
            onClick = {
                actions.onQualitySelected(option)
                onDone()
            }
        )
    }

    if (options.count { !it.isAuto } == 1) {
        item(key = "single-track") {
            PanelNotice(
                title = stringResource(R.string.player_fixed_quality),
                body = stringResource(R.string.player_pick_resolution),
                actionLabel = if (model.canChangeSource) stringResource(R.string.sheet_sources) else null,
                onAction = onOpenSources,
                modifier = Modifier.padding(top = 12.dp)
            )
        }
    }
}

// endregion

// region Volume Boost

@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.volumeBoostPage(
    model: PlayerSettingsModel,
    actions: PlayerSettingsActions
) {
    item(key = "boost-value") {
        Text(
            text = "${model.volumeBoostPercent}%",
            style = MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.Black,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        )
    }
    item(key = "boost-options") {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            maxItemsInEachRow = 3
        ) {
            VolumeBooster.BOOST_PRESETS.forEach { percent ->
                ToggleButton(
                    checked = percent == model.volumeBoostPercent,
                    onCheckedChange = { actions.onVolumeBoostChange(percent) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        if (percent == 100) stringResource(R.string.speed_normal) else "${percent}%",
                        maxLines = 1
                    )
                }
            }
        }
    }
    item(key = "boost-description") {
        Text(
            text = stringResource(R.string.sheet_volume_boost_desc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp)
        )
    }
}

// endregion

// region Audio
