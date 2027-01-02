@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.player.components.touch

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.settings.CaptionStyleSettings
import `in`.iambhvsh.haze.presentation.player.components.CaptionText
import `in`.iambhvsh.haze.presentation.player.components.PagePadding
import `in`.iambhvsh.haze.presentation.player.components.ScrollingPage
import `in`.iambhvsh.haze.presentation.player.components.SourcesPageActions
import `in`.iambhvsh.haze.presentation.player.components.settings.PlayerSettingsActions
import `in`.iambhvsh.haze.presentation.player.components.settings.PlayerSettingsModel
import `in`.iambhvsh.haze.presentation.player.components.settings.SUBTITLE_OFFSET_STEP_MS
import `in`.iambhvsh.haze.presentation.player.components.settings.SubtitleLoadingState
import `in`.iambhvsh.haze.presentation.player.components.settings.SubtitleOption
import `in`.iambhvsh.haze.presentation.player.components.settings.formatOffset
import `in`.iambhvsh.haze.presentation.player.components.settings.kind
import `in`.iambhvsh.haze.presentation.player.components.settings.originalLanguageName
import `in`.iambhvsh.haze.presentation.player.components.settings.otherLanguageServers

@Composable
internal fun LanguagePage(model: PlayerSettingsModel, actions: PlayerSettingsActions, sources: SourcesPageActions, onDone: () -> Unit) = ScrollingPage(spacing = 2) {
    val haptics = LocalHapticFeedback.current
    val options = model.audioOptions
    // Dubs usually come from a separate route rather than as a track in the same stream.
    val others = model.serversState.otherLanguageServers()
    if (options.isNotEmpty() && others.isNotEmpty()) PageHeading(stringResource(R.string.set_audio_here))
    options.forEachIndexed { index, option ->
        ChoiceCard(
            title = option.label,
            selected = option.isSelected,
            first = index == 0,
            last = index == options.lastIndex,
            detail = option.detail,
            tag = option.kind(model.originalLanguage)?.let { stringResource(it.labelRes) },
            onClick = {
                actions.onAudioSelected(option)
                onDone()
            }
        )
    }
    if (others.isNotEmpty()) {
        PageHeading(stringResource(R.string.audio_from_other))
        others.forEachIndexed { index, server ->
            ChoiceCard(
                title = server.audioLanguage.orEmpty(),
                selected = false,
                first = index == 0,
                last = index == others.lastIndex,
                detail = stringResource(R.string.audio_from_server, server.name),
                tag = stringResource(if (server.audioLanguage.equals(model.originalLanguageName(), ignoreCase = true)) R.string.player_original else R.string.player_dub),
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                    sources.onSelect(server)
                }
            )
        }
    }
    Text(
        stringResource(R.string.player_remember_choice),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp)
    )
}

// region Subtitles

@Composable
internal fun SubtitlesPage(model: PlayerSettingsModel, actions: PlayerSettingsActions, onOpenLook: () -> Unit) {
    val active = model.selectedSubtitle?.takeUnless { it.isDisabled }
    // The one in use comes first when the page opens, and nothing moves while it is open.
    val sorted = remember(model.subtitleOptions) {
        model.subtitleOptions.filter { !it.isDisabled }.sortedWith(
            compareByDescending<SubtitleOption> { it == active }
                .thenByDescending { it.label.contains("English", ignoreCase = true) }
                .thenBy { it.label }
        )
    }
    var query by remember { mutableStateOf("") }
    val shown = if (query.isBlank()) sorted else sorted.filter { it.label.contains(query, ignoreCase = true) }
    val entries: List<SubtitleOption?> = listOf<SubtitleOption?>(null).takeIf { query.isBlank() }.orEmpty() + shown
    LazyColumn(contentPadding = PagePadding, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        // Only files are timed by the app; tracks inside the video are drawn by the player.
        if (active?.url != null) item(key = "sync") { TimingCard(model.subtitleOffsetMs, actions.onSubtitleOffsetChange, Modifier.padding(bottom = 6.dp)) }
        item(key = "look") { LookCard(model.captionSettings, onOpenLook, Modifier.padding(bottom = 6.dp)) }
        if (sorted.isEmpty()) {
            item(key = "none") { PageNote(stringResource(R.string.set_no_subtitles), stringResource(R.string.set_no_subtitles_hint)) }
            return@LazyColumn
        }
        if (sorted.size > 8) item(key = "search") {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(stringResource(R.string.dl_search_languages)) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
            )
        }
        itemsIndexed(entries) { index, option ->
            val selected = option == active
            ChoiceCard(
                title = option?.label ?: stringResource(R.string.misc_off),
                selected = selected,
                first = index == 0,
                last = index == entries.lastIndex,
                detail = option?.subLabel,
                onClick = { actions.onSubtitleSelected(option) },
                trailing = when (model.subtitleLoadingState.takeIf { selected && option != null }) {
                    SubtitleLoadingState.LOADING -> {
                        { LoadingIndicator(modifier = Modifier.size(28.dp)) }
                    }
                    SubtitleLoadingState.ERROR -> {
                        { Icon(Icons.Default.Error, contentDescription = stringResource(R.string.cd_could_not_load), tint = MaterialTheme.colorScheme.error) }
                    }
                    else -> null
                }
            )
        }
        if (shown.isEmpty() && query.isNotBlank()) item(key = "no-match") {
            Text(stringResource(R.string.dl_no_language_match, query), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(16.dp))
        }
    }
}

/** For subtitles that don't match the voices. */
@Composable
private fun TimingCard(offsetMs: Long, onChange: (Long) -> Unit, modifier: Modifier) {
    val haptics = LocalHapticFeedback.current
    fun move(to: Long) {
        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        onChange(to)
    }
    Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainerHighest, modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp)) {
                Text(stringResource(R.string.sheet_sync_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text(
                    when {
                        offsetMs == 0L -> stringResource(R.string.player_in_time)
                        offsetMs > 0L -> stringResource(R.string.sync_later, formatOffset(offsetMs))
                        else -> stringResource(R.string.sync_earlier, formatOffset(-offsetMs))
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 12.dp)) {
                FilledTonalButton(onClick = { move(offsetMs - SUBTITLE_OFFSET_STEP_MS) }, shapes = ButtonDefaults.shapes(), modifier = Modifier.weight(1f).heightIn(min = 52.dp)) {
                    Text(stringResource(R.string.set_sooner), maxLines = 1)
                }
                FilledTonalButton(onClick = { move(offsetMs + SUBTITLE_OFFSET_STEP_MS) }, shapes = ButtonDefaults.shapes(), modifier = Modifier.weight(1f).heightIn(min = 52.dp)) {
                    Text(stringResource(R.string.set_later), maxLines = 1)
                }
            }
            if (offsetMs != 0L) FilledTonalButton(onClick = { move(0L) }, shapes = ButtonDefaults.shapes(), modifier = Modifier.fillMaxWidth().padding(top = 4.dp).heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_reset))
            }
        }
    }
}

@Composable
private fun LookCard(style: CaptionStyleSettings, onClick: () -> Unit, modifier: Modifier) {
    Surface(onClick = onClick, shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainerHighest, modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(10.dp)) {
            Box(Modifier.size(96.dp, 60.dp).clip(RoundedCornerShape(20.dp)).background(scene()), contentAlignment = Alignment.Center) {
                CaptionText(text = "Aa", style = style, fontSize = 20.sp)
            }
            Text(stringResource(R.string.sheet_caption_style), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 16.dp))
        }
    }
}
