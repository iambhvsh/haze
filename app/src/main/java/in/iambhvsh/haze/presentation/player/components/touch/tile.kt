@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.player.components.touch

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import `in`.iambhvsh.haze.presentation.components.squish

internal class BoardTileData(
    val icon: ImageVector,
    val label: String,
    val value: String,
    /** Changed from normal, or on. */
    val lit: Boolean = false,
    /** Takes a row of its own. */
    val wide: Boolean = false,
    /** Flips right here; null opens something. */
    val switch: Boolean? = null,
    val enabled: Boolean = true,
    val busy: Boolean = false,
    val onClick: () -> Unit
)

/** @param flat alone in its row: laid out sideways, to stay short. */
@Composable
internal fun BoardTile(tile: BoardTileData, flat: Boolean, modifier: Modifier) {
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val colors = MaterialTheme.colorScheme
    val corner by animateDpAsState(if (tile.lit) 36.dp else 24.dp, ExpressiveMotion.spatialSpec(), label = "Tile corner")
    val shape = RoundedCornerShape(corner.coerceAtLeast(0.dp))
    val color = if (tile.lit) colors.primaryContainer else colors.surfaceContainerHighest
    val content = (if (tile.lit) colors.onPrimaryContainer else colors.onSurface).copy(alpha = if (tile.enabled) 1f else 0.45f)
    val place = modifier.squish(interaction, 0.97f)

    val icon: @Composable () -> Unit = {
        if (tile.busy) LoadingIndicator(color = content, modifier = Modifier.size(28.dp))
        else Icon(tile.icon, contentDescription = null, modifier = Modifier.size(28.dp))
    }
    val words: @Composable (Modifier) -> Unit = { words ->
        Column(words) {
            Text(tile.value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(tile.label, style = MaterialTheme.typography.bodyMedium, color = content.copy(alpha = content.alpha * 0.78f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
    val inside: @Composable () -> Unit = {
        if (flat) Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
            icon()
            words(Modifier.weight(1f).padding(start = 16.dp))
            tile.switch?.let { Switch(checked = it, onCheckedChange = null, modifier = Modifier.padding(start = 12.dp)) }
        } else Column(Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
            Row(Modifier.fillMaxWidth().heightIn(min = 32.dp), verticalAlignment = Alignment.CenterVertically) {
                icon()
                Spacer(Modifier.weight(1f))
                tile.switch?.let { Switch(checked = it, onCheckedChange = null) }
            }
            words(Modifier.padding(top = 14.dp))
        }
    }
    if (tile.switch != null) Surface(
        checked = tile.switch,
        onCheckedChange = {
            haptics.performHapticFeedback(if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
            tile.onClick()
        },
        modifier = place, enabled = tile.enabled, shape = shape, color = color, contentColor = content, interactionSource = interaction, content = inside
    ) else Surface(
        onClick = tile.onClick,
        modifier = place, enabled = tile.enabled, shape = shape, color = color, contentColor = content, interactionSource = interaction, content = inside
    )
}
