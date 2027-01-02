@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.player.components.settings

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.key
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.settings.CaptionEdge
import `in`.iambhvsh.haze.data.settings.CaptionFont
import `in`.iambhvsh.haze.data.settings.CaptionPlacement
import `in`.iambhvsh.haze.data.settings.CaptionStyleSettings
import `in`.iambhvsh.haze.data.settings.CaptionTextColor
import `in`.iambhvsh.haze.ui.theme.ExpressiveShapes
import `in`.iambhvsh.haze.presentation.player.components.CaptionText
import `in`.iambhvsh.haze.presentation.player.components.captionPositionLabel

internal fun LazyListScope.captionsPage(
    model: PlayerSettingsModel,
    actions: PlayerSettingsActions
) {
    val settings = model.captionSettings
    val change = actions.onCaptionSettingsChange
    item(key = "caption-preview") {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
                .background(MaterialTheme.colorScheme.scrim, ExpressiveShapes.large)
                .padding(vertical = 28.dp, horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            CaptionText(
                text = stringResource(R.string.pf_where_going),
                style = settings,
                fontSize = settings.textSizeSp.sp
            )
        }
    }
    item(key = "caption-color") {
        CaptionChipRow(
            title = stringResource(R.string.sheet_caption_color),
            options = CaptionTextColor.entries,
            selected = settings.textColor,
            label = { stringResource(it.labelRes) },
            onSelect = { change(settings.copy(textColor = it)) }
        )
    }
    item(key = "caption-edge") {
        CaptionChipRow(
            title = stringResource(R.string.caption_edge),
            options = CaptionEdge.entries,
            selected = settings.edge,
            label = { stringResource(it.labelRes) },
            onSelect = { change(settings.copy(edge = it)) }
        )
    }
    item(key = "caption-font") {
        CaptionChipRow(
            title = stringResource(R.string.caption_font),
            options = CaptionFont.entries,
            selected = settings.font,
            label = { stringResource(it.labelRes) },
            onSelect = { change(settings.copy(font = it)) }
        )
    }
    item(key = "caption-weight") {
        CaptionChipRow(
            title = stringResource(R.string.caption_weight),
            options = listOf(false, true),
            selected = settings.bold,
            label = { stringResource(if (it) R.string.caption_weight_bold else R.string.caption_weight_regular) },
            onSelect = { change(settings.copy(bold = it)) }
        )
    }
    item(key = "caption-placement") {
        CaptionChipRow(
            title = stringResource(R.string.caption_placement),
            options = CaptionPlacement.entries,
            selected = settings.placement,
            label = { stringResource(it.labelRes) },
            onSelect = { change(settings.copy(placement = it)) }
        )
    }
    item(key = "caption-size") {
        LabeledSlider(
            label = stringResource(R.string.sheet_text_size),
            valueLabel = "${settings.textSizeSp.toInt()} sp",
            value = settings.textSizeSp,
            range = CaptionStyleSettings.MIN_TEXT_SIZE_SP..CaptionStyleSettings.MAX_TEXT_SIZE_SP,
            onChange = { change(settings.copy(textSizeSp = it)) }
        )
    }
    item(key = "caption-background") {
        LabeledSlider(
            label = stringResource(R.string.sheet_background),
            valueLabel = "${(settings.backgroundOpacity * 100).toInt()}%",
            value = settings.backgroundOpacity,
            range = 0f..1f,
            onChange = { change(settings.copy(backgroundOpacity = it)) }
        )
    }
    item(key = "caption-position") {
        LabeledSlider(
            label = stringResource(R.string.sheet_caption_position),
            valueLabel = captionPositionLabel(settings.verticalOffset, settings.placement),
            value = settings.verticalOffset,
            range = CaptionStyleSettings.MIN_VERTICAL_OFFSET..CaptionStyleSettings.MAX_VERTICAL_OFFSET,
            steps = CaptionStyleSettings.VERTICAL_OFFSET_STEPS,
            onChange = { change(settings.copy(verticalOffset = it)) }
        )
    }
}

@Composable
private fun <T> CaptionChipRow(
    title: String,
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit
) {
    Column(modifier = Modifier.padding(bottom = 8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .padding(start = 4.dp, bottom = 8.dp)
                .semantics { heading() }
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { option ->
                val isSelected = option == selected
                Surface(
                    selected = isSelected,
                    onClick = { onSelect(option) },
                    shape = ExpressiveShapes.medium,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = label(option),
                            style = MaterialTheme.typography.labelLarge,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }
    }
}
