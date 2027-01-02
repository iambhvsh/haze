@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.player.components.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.presentation.player.components.PanelIcon

@Composable
internal fun MainRowItem(row: MainRow, index: Int, count: Int) {
    SegmentedListItem(
        onClick = row.onClick,
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        enabled = row.enabled,
        colors = ListItemDefaults.segmentedColors(),
        leadingContent = { PanelIcon(row.icon, busy = row.busy) },
        supportingContent = row.supporting?.let { get ->
            { get()?.let { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) } }
        },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                when (val kind = row.kind) {
                    // A switch says "this flips here"; a chevron would promise a page that isn't there.
                    is MainRowKind.Toggle -> Switch(checked = kind.checked, onCheckedChange = null, enabled = row.enabled)
                    MainRowKind.Action, MainRowKind.Navigate -> {
                        Text(
                            text = row.value(),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 150.dp)
                        )
                        if (row.enabled && kind == MainRowKind.Navigate) {
                            Icon(
                                Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    ) {
        Text(row.title(), fontWeight = FontWeight.SemiBold)
    }
}

/** The main page's sections, in the order they are shown. */
internal enum class MainGroup(@StringRes val titleRes: Int) {
    STREAM(R.string.sheet_group_stream_playback),
    SOUND(R.string.sheet_group_audio_subtitles),
    PICTURE(R.string.sheet_group_picture),
    TOOLS(R.string.sheet_group_tools)
}

/** What tapping a main row does, which decides what it shows on its trailing edge. */
internal sealed interface MainRowKind {
    /** Opens a sub-page: the value and a chevron. */
    data object Navigate : MainRowKind
    /** Flips a setting in place: a switch. */
    data class Toggle(val checked: Boolean) : MainRowKind
    /** Runs something in place: the value, no chevron. */
    data object Action : MainRowKind
}

internal class MainRow(
    val icon: ImageVector,
    val key: String,
    val group: MainGroup,
    val kind: MainRowKind = MainRowKind.Navigate,
    val title: @Composable () -> String,
    val value: @Composable () -> String,
    val supporting: @Composable (() -> String?)? = null,
    val enabled: Boolean = true,
    val busy: Boolean = false,
    val onClick: () -> Unit
)
