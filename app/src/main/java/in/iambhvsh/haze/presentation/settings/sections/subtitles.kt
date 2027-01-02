package `in`.iambhvsh.haze.presentation.settings.sections

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BorderStyle
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatColorText
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material.icons.filled.VerticalAlignCenter
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.settings.CaptionEdge
import `in`.iambhvsh.haze.data.settings.CaptionFont
import `in`.iambhvsh.haze.data.settings.CaptionPlacement
import `in`.iambhvsh.haze.data.settings.CaptionStyleSettings
import `in`.iambhvsh.haze.data.settings.CaptionTextColor
import `in`.iambhvsh.haze.data.settings.PlayerPreferences
import `in`.iambhvsh.haze.presentation.player.components.captionPositionLabel
import `in`.iambhvsh.haze.presentation.settings.EntryFactory
import `in`.iambhvsh.haze.presentation.settings.SettingEntry
import `in`.iambhvsh.haze.presentation.settings.SettingsCategory
import `in`.iambhvsh.haze.presentation.settings.SettingsGroupSpec
import `in`.iambhvsh.haze.presentation.settings.components.CaptionPreviewRow
import `in`.iambhvsh.haze.presentation.settings.components.SliderRow
import `in`.iambhvsh.haze.presentation.settings.components.languageName

@Composable
internal fun subtitlesCategory(
    subtitleLanguage: String?,
    audioLanguage: String?,
    captionStyle: CaptionStyleSettings,
    entry: EntryFactory,
    onPickSubtitleLanguage: () -> Unit,
    onPickAudioLanguage: () -> Unit,
    onCaptionStyleChange: (CaptionStyleSettings) -> Unit
): SettingsCategory = SettingsCategory(
    key = "subtitles",
    title = stringResource(R.string.st_cat_subtitles),
    icon = Icons.Default.ClosedCaption,
    cluster = 1,
    status = when (subtitleLanguage) {
        null -> stringResource(R.string.st_lang_auto)
        PlayerPreferences.SUBTITLES_OFF -> stringResource(R.string.set_stat_subtitles_off)
        else -> languageName(subtitleLanguage)
    },
    groups = listOf(
        SettingsGroupSpec(
            key = "languages",
            title = stringResource(R.string.st_group_languages),
            entries = listOf(
                entry.navigation(
                    key = "subtitle-language",
                    icon = Icons.Default.Subtitles,
                    title = stringResource(R.string.st_preferred_subtitles),
                    summary = when (subtitleLanguage) {
                        null -> stringResource(R.string.st_lang_auto)
                        PlayerPreferences.SUBTITLES_OFF -> stringResource(R.string.misc_off)
                        else -> languageName(subtitleLanguage)
                    },
                    terms = listOf(stringResource(R.string.st_preferred_subtitles_hint)),
                    onClick = onPickSubtitleLanguage
                ),
                entry.navigation(
                    key = "audio-language",
                    icon = Icons.Default.RecordVoiceOver,
                    title = stringResource(R.string.st_preferred_audio),
                    summary = audioLanguage?.let(::languageName) ?: stringResource(R.string.st_lang_auto),
                    terms = listOf(stringResource(R.string.st_preferred_audio_hint), "dub"),
                    onClick = onPickAudioLanguage
                )
            )
        ),
        SettingsGroupSpec(
            key = "caption-style",
            title = stringResource(R.string.st_group_caption_style),
            entries = captionEntries(captionStyle, onCaptionStyleChange, entry)
        )
    )
)

/** The caption look: a live preview, then size, plate, colour, edge, font, weight, placement and position, and a reset. */
@Composable
private fun captionEntries(
    style: CaptionStyleSettings,
    onChange: (CaptionStyleSettings) -> Unit,
    entry: EntryFactory
): List<SettingEntry> {
    val sizeTitle = stringResource(R.string.st_caption_size)
    val backgroundTitle = stringResource(R.string.st_caption_background)
    val positionTitle = stringResource(R.string.st_caption_position)
    val sizeLabel = stringResource(R.string.st_caption_size_value, style.textSizeSp.toInt())
    val backgroundLabel = stringResource(R.string.st_caption_background_value, (style.backgroundOpacity * 100).toInt())
    val positionLabel = captionPositionLabel(style.verticalOffset, style.placement)
    return listOf(
        SettingEntry(
            key = "caption-preview",
            icon = Icons.Default.ClosedCaption,
            title = stringResource(R.string.sheet_caption_style),
            summary = stringResource(R.string.st_caption_preview)
        ) { index, count, modifier, highlight ->
            CaptionPreviewRow(style, index, count, modifier, highlight)
        },
        SettingEntry(key = "caption-size", icon = Icons.Default.FormatSize, title = sizeTitle, summary = null, value = sizeLabel) { index, count, modifier, highlight ->
            SliderRow(
                index = index, count = count, icon = Icons.Default.FormatSize, title = sizeTitle, valueLabel = sizeLabel,
                value = style.textSizeSp,
                range = CaptionStyleSettings.MIN_TEXT_SIZE_SP..CaptionStyleSettings.MAX_TEXT_SIZE_SP,
                steps = ((CaptionStyleSettings.MAX_TEXT_SIZE_SP - CaptionStyleSettings.MIN_TEXT_SIZE_SP) / 2f).toInt() - 1,
                onChange = { onChange(style.copy(textSizeSp = it)) },
                modifier = modifier, highlight = highlight
            )
        },
        SettingEntry(key = "caption-background", icon = Icons.Default.Opacity, title = backgroundTitle, summary = null, value = backgroundLabel) { index, count, modifier, highlight ->
            SliderRow(
                index = index, count = count, icon = Icons.Default.Opacity, title = backgroundTitle, valueLabel = backgroundLabel,
                value = style.backgroundOpacity, range = 0f..1f, steps = 9,
                onChange = { onChange(style.copy(backgroundOpacity = it)) },
                modifier = modifier, highlight = highlight
            )
        },
        entry.choice(
            key = "caption-color", icon = Icons.Default.FormatColorText, title = stringResource(R.string.sheet_caption_color),
            options = CaptionTextColor.entries.map { it to stringResource(it.labelRes) },
            selected = style.textColor, onSelect = { onChange(style.copy(textColor = it)) }
        ),
        entry.choice(
            key = "caption-placement", icon = Icons.Default.VerticalAlignCenter, title = stringResource(R.string.caption_placement),
            options = CaptionPlacement.entries.map { it to stringResource(it.labelRes) },
            selected = style.placement, onSelect = { onChange(style.copy(placement = it)) }
        ),
        entry.choice(
            key = "caption-edge", icon = Icons.Default.BorderStyle, title = stringResource(R.string.caption_edge),
            options = CaptionEdge.entries.map { it to stringResource(it.labelRes) },
            selected = style.edge, onSelect = { onChange(style.copy(edge = it)) }
        ),
        entry.choice(
            key = "caption-font", icon = Icons.Default.FontDownload, title = stringResource(R.string.caption_font),
            options = CaptionFont.entries.map { it to stringResource(it.labelRes) },
            selected = style.font, onSelect = { onChange(style.copy(font = it)) }
        ),
        entry.choice(
            key = "caption-weight", icon = Icons.Default.FormatBold, title = stringResource(R.string.caption_weight),
            options = listOf(false to stringResource(R.string.caption_weight_regular), true to stringResource(R.string.caption_weight_bold)),
            selected = style.bold, onSelect = { onChange(style.copy(bold = it)) }
        ),
        SettingEntry(key = "caption-position", icon = Icons.Default.UnfoldMore, title = positionTitle, summary = null, value = positionLabel) { index, count, modifier, highlight ->
            SliderRow(
                index = index, count = count, icon = Icons.Default.UnfoldMore, title = positionTitle, valueLabel = positionLabel,
                value = style.verticalOffset,
                range = CaptionStyleSettings.MIN_VERTICAL_OFFSET..CaptionStyleSettings.MAX_VERTICAL_OFFSET,
                steps = CaptionStyleSettings.VERTICAL_OFFSET_STEPS,
                onChange = { onChange(style.copy(verticalOffset = it)) },
                modifier = modifier, highlight = highlight
            )
        },
        entry.navigation(
            key = "caption-reset", icon = Icons.Default.RestartAlt, title = stringResource(R.string.st_caption_reset),
            summary = stringResource(R.string.st_caption_reset_hint), onClick = { onChange(CaptionStyleSettings()) }
        )
    )
}
