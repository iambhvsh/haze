@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.player.components.touch

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.settings.CaptionEdge
import `in`.iambhvsh.haze.data.settings.CaptionFont
import `in`.iambhvsh.haze.data.settings.CaptionPlacement
import `in`.iambhvsh.haze.data.settings.CaptionStyleSettings
import `in`.iambhvsh.haze.data.settings.CaptionTextColor
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import kotlin.math.roundToInt
import `in`.iambhvsh.haze.presentation.player.components.CaptionText
import `in`.iambhvsh.haze.presentation.player.components.ScrollingPage
import `in`.iambhvsh.haze.presentation.player.components.captionPositionLabel
import `in`.iambhvsh.haze.presentation.player.components.settings.LabeledSlider

/** Something with light and dark in it to judge a subtitle on. */
@Composable
internal fun scene(): Brush = Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.scrim))

@Composable
internal fun SubtitleLookPage(settings: CaptionStyleSettings, onChange: (CaptionStyleSettings) -> Unit) = Column {
    // Stays in sight while the choices scroll under it.
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp).fillMaxWidth().height(124.dp).clip(RoundedCornerShape(28.dp)).background(scene()).padding(12.dp)
    ) { CaptionText(text = stringResource(R.string.pf_where_going), style = settings, fontSize = settings.textSizeSp.sp) }
    ScrollingPage(spacing = 4) {
        LabeledSlider(
            label = stringResource(R.string.sheet_text_size),
            valueLabel = "${(settings.textSizeSp / CaptionStyleSettings.DEFAULT_TEXT_SIZE_SP * 100).roundToInt()}%",
            value = settings.textSizeSp,
            range = CaptionStyleSettings.MIN_TEXT_SIZE_SP..CaptionStyleSettings.MAX_TEXT_SIZE_SP,
            onChange = { onChange(settings.copy(textSizeSp = it)) }
        )
        PageHeading(stringResource(R.string.sheet_caption_color))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(horizontal = 8.dp).selectableGroup()) {
            CaptionTextColor.entries.forEach { option ->
                val chosen = option == settings.textColor
                val name = stringResource(option.labelRes)
                val ring = if (chosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .selectable(chosen, role = Role.RadioButton) { onChange(settings.copy(textColor = option)) }
                        .border(if (chosen) 4.dp else 1.dp, ring, CircleShape)
                        .padding(8.dp)
                        .background(Color(option.argb), CircleShape)
                        .semantics { contentDescription = name }
                ) { if (chosen) Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.scrim) }
            }
        }
        Segments(stringResource(R.string.caption_font), CaptionFont.entries, settings.font, { stringResource(it.labelRes) }, family = {
            when (it) {
                CaptionFont.DEFAULT -> FontFamily.Default
                CaptionFont.SERIF -> FontFamily.Serif
                CaptionFont.MONOSPACE -> FontFamily.Monospace
            }
        }) { onChange(settings.copy(font = it)) }
        Segments(stringResource(R.string.caption_weight), listOf(false, true), settings.bold, { stringResource(if (it) R.string.caption_weight_bold else R.string.caption_weight_regular) }) {
            onChange(settings.copy(bold = it))
        }
        Segments(stringResource(R.string.caption_edge), CaptionEdge.entries, settings.edge, { stringResource(it.labelRes) }) { onChange(settings.copy(edge = it)) }
        Segments(stringResource(R.string.caption_placement), CaptionPlacement.entries, settings.placement, { stringResource(it.labelRes) }) { onChange(settings.copy(placement = it)) }
        Spacer(Modifier.height(8.dp))
        LabeledSlider(
            label = stringResource(R.string.sheet_background),
            valueLabel = "${(settings.backgroundOpacity * 100).roundToInt()}%",
            value = settings.backgroundOpacity,
            range = 0f..1f,
            onChange = { onChange(settings.copy(backgroundOpacity = it)) }
        )
        LabeledSlider(
            label = stringResource(R.string.sheet_caption_position),
            valueLabel = captionPositionLabel(settings.verticalOffset, settings.placement),
            value = settings.verticalOffset,
            range = CaptionStyleSettings.MIN_VERTICAL_OFFSET..CaptionStyleSettings.MAX_VERTICAL_OFFSET,
            steps = CaptionStyleSettings.VERTICAL_OFFSET_STEPS,
            onChange = { onChange(settings.copy(verticalOffset = it)) }
        )
        FilledTonalButton(
            onClick = { onChange(CaptionStyleSettings()) },
            enabled = settings != CaptionStyleSettings(),
            shapes = ButtonDefaults.shapes(),
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp).heightIn(min = 48.dp)
        ) { Text(stringResource(R.string.set_back_to_normal)) }
    }
}

/** A few short answers side by side, as one shape. */
@Composable
internal fun <T> Segments(
    title: String,
    options: List<T>,
    chosen: T,
    label: @Composable (T) -> String,
    family: (T) -> FontFamily? = { null },
    onPick: (T) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val colors = MaterialTheme.colorScheme
    PageHeading(title)
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.fillMaxWidth().selectableGroup()) {
        options.forEachIndexed { index, option ->
            val picked = option == chosen
            val inner by animateDpAsState(if (picked) 26.dp else 6.dp, ExpressiveMotion.spatialSpec(), label = "Segment")
            val start = if (index == 0) 26.dp else inner.coerceAtLeast(0.dp)
            val end = if (index == options.lastIndex) 26.dp else inner.coerceAtLeast(0.dp)
            Surface(
                selected = picked,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    onPick(option)
                },
                shape = RoundedCornerShape(topStart = start, bottomStart = start, topEnd = end, bottomEnd = end),
                color = if (picked) colors.primary else colors.surfaceContainerHighest,
                contentColor = if (picked) colors.onPrimary else colors.onSurface,
                modifier = Modifier.weight(1f).heightIn(min = 52.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)) {
                    Text(label(option), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, fontFamily = family(option), textAlign = TextAlign.Center, maxLines = 2)
                }
            }
        }
    }
}

// endregion
