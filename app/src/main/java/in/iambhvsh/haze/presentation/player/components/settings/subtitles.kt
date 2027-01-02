@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.player.components.settings

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.key
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.ui.theme.ExpressiveShapes
import java.util.Locale

internal fun LazyListScope.subtitlesPage(
    model: PlayerSettingsModel,
    actions: PlayerSettingsActions,
    onDone: () -> Unit
) {
    val sorted = model.subtitleOptions
        .filter { !it.isDisabled }
        .sortedWith(
            compareByDescending<SubtitleOption> { it.label.contains("English", ignoreCase = true) }
                .thenBy { it.label }
        )

    val active = model.selectedSubtitle
    // Only sideloaded files are timed by the app; embedded tracks are rendered by the player.
    if (active != null && !active.isDisabled && active.url != null) {
        item(key = "subtitle-sync") {
            SubtitleSyncRow(
                offsetMs = model.subtitleOffsetMs,
                onChange = actions.onSubtitleOffsetChange
            )
        }
    }

    item(key = "subtitle-list") {
        var query by remember { mutableStateOf("") }
        val filtered = if (query.isBlank()) sorted else sorted.filter { it.label.contains(query, ignoreCase = true) }
        val showSearch = sorted.size > 8
        val entries: List<SubtitleOption?> = listOf(null) + filtered

        Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
            if (showSearch) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(stringResource(R.string.dl_search_languages)) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = ExpressiveShapes.large,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                )
            }
            entries.forEachIndexed { index, option ->
                val selected = if (option == null) {
                    model.selectedSubtitle == null || model.selectedSubtitle.isDisabled
                } else {
                    option == model.selectedSubtitle
                }
                SelectableRow(
                    selected = selected,
                    index = index,
                    count = entries.size,
                    title = option?.label ?: stringResource(R.string.misc_off),
                    supporting = option?.subLabel,
                    loadingState = if (selected && option != null) model.subtitleLoadingState else null,
                    onClick = {
                        actions.onSubtitleSelected(option)
                        onDone()
                    }
                )
            }
            if (filtered.isEmpty() && query.isNotBlank()) {
                Text(
                    text = stringResource(R.string.dl_no_language_match, query),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    }
}

@Composable
private fun SubtitleSyncRow(offsetMs: Long, onChange: (Long) -> Unit) {
    Surface(
        shape = ExpressiveShapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.sheet_sync_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    text = when {
                        offsetMs == 0L -> stringResource(R.string.player_in_time)
                        offsetMs > 0L -> stringResource(R.string.sync_later, formatOffset(offsetMs))
                        else -> stringResource(R.string.sync_earlier, formatOffset(-offsetMs))
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (offsetMs != 0L) {
                TextButton(onClick = { onChange(0L) }) { Text(stringResource(R.string.action_reset)) }
            }
            FilledTonalIconButton(onClick = { onChange(offsetMs - SUBTITLE_OFFSET_STEP_MS) }) {
                Icon(Icons.Default.Remove, contentDescription = stringResource(R.string.player_sub_earlier))
            }
            FilledTonalIconButton(onClick = { onChange(offsetMs + SUBTITLE_OFFSET_STEP_MS) }) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.player_sub_later))
            }
        }
    }
}

internal const val SUBTITLE_OFFSET_STEP_MS = 250L

internal fun formatOffset(ms: Long): String = String.format(Locale.US, "%.2f s", ms / 1000f)

// endregion

// region Episodes
