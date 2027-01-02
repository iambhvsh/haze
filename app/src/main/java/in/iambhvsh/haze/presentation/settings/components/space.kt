@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.settings.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import `in`.iambhvsh.haze.presentation.components.rememberRowCarry

/** One part of a [SpaceRow]'s bar. [share] is out of 1. */
internal class SpacePart(val share: Float, val color: Color, val label: String)

/** Shares out of 1, side by side. Something small still shows as a sliver. */
@Composable
internal fun SpaceBar(parts: List<Pair<Float, Color>>, modifier: Modifier = Modifier) {
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = modifier.fillMaxWidth().height(20.dp).clip(CircleShape)) {
        parts.forEach { (part, color) ->
            val share by animateFloatAsState(if (part <= 0f) 0f else part.coerceAtLeast(0.02f), ExpressiveMotion.effectsSpec(), label = "Space")
            if (share > 0.001f) Box(Modifier.weight(share).height(20.dp).background(color, RoundedCornerShape(6.dp)))
        }
    }
}

/** How full something is, as a bar of parts with what each one is under it. */
@Composable
internal fun SpaceRow(
    index: Int,
    count: Int,
    icon: ImageVector,
    title: String,
    detail: String?,
    parts: List<SpacePart>,
    action: String,
    enabled: Boolean,
    onAction: () -> Unit,
    modifier: Modifier,
    highlight: Float
) = CardRow(index, count, highlight, modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.padding(16.dp)) {
        RowTitle(icon, title, detail)
        SpaceBar(parts.map { it.share to it.color })
        FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            parts.forEach { part ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.size(10.dp).background(part.color, CircleShape))
                    Text(part.label, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        FilledTonalButton(onClick = onAction, enabled = enabled, shapes = ButtonDefaults.shapes(), modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
            Text(action, fontWeight = FontWeight.Bold)
        }
    }
}

/**
 * One Home row: tapping it shows or hides it, and its handle carries it up and down. A screen
 * reader gets the moves as actions, with the row's name in them.
 */
@Composable
internal fun HomeRowItem(
    entryKey: String,
    index: Int,
    count: Int,
    icon: ImageVector,
    title: String,
    shown: Boolean,
    onShownChange: (Boolean) -> Unit,
    onMove: (delta: Int) -> Unit,
    modifier: Modifier = Modifier,
    highlight: Float = 0f
) {
    val carry = rememberRowCarry(entryKey, index, count, ListItemDefaults.SegmentedGap, onMove)
    val up = stringResource(R.string.st_move_up, title)
    val down = stringResource(R.string.st_move_down, title)
    Surface(
        shape = if (carry.held) RoundedCornerShape(24.dp) else ListItemDefaults.segmentedShapes(index = index, count = count).shape,
        color = if (carry.held) MaterialTheme.colorScheme.primaryContainer else rowContainerColor(highlight),
        modifier = Modifier.fillMaxWidth().then(carry.row)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = modifier
                    .weight(1f)
                    .heightIn(min = 68.dp)
                    .toggleable(value = shown, role = Role.Switch, onValueChange = onShownChange)
                    .semantics {
                        customActions = buildList {
                            if (index > 0) add(CustomAccessibilityAction(up) { onMove(-1); true })
                            if (index < count - 1) add(CustomAccessibilityAction(down) { onMove(1); true })
                        }
                    }
                    .padding(start = 16.dp, top = 8.dp, bottom = 8.dp)
            ) {
                RowIcon(icon, active = shown)
                Text(
                    title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (shown) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Switch(checked = shown, onCheckedChange = null)
            }
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(56.dp, 68.dp).then(carry.handle)) {
                Icon(Icons.Default.DragHandle, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
