package `in`.iambhvsh.haze.presentation.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.ui.theme.AppMotion

/**
 * Reusable connected segmented button group with spring corner morphs powered by [AppMotion].
 * Options > 4 split evenly across two rows so labels stay readable on narrow phones.
 */
@Composable
fun <T> SegmentedGroup(
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val rows = if (options.size <= 4) listOf(options) else options.chunked((options.size + 1) / 2)
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier.fillMaxWidth().selectableGroup()
    ) {
        rows.forEach { rowOptions ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                rowOptions.forEachIndexed { index, option ->
                    val active = option == selected
                    val interaction = remember { MutableInteractionSource() }
                    val pressed by interaction.collectIsPressedAsState()
                    val first = index == 0
                    val last = index == rowOptions.lastIndex
                    val outer = 21.dp
                    val inner = if (active) 21.dp else if (pressed) 16.dp else 6.dp
                    val startCorner by animateDpAsState(if (first) outer else inner, AppMotion.cornerMorphSpec, label = "segStart")
                    val endCorner by animateDpAsState(if (last) outer else inner, AppMotion.cornerMorphSpec, label = "segEnd")
                    val shape = RoundedCornerShape(
                        topStart = startCorner.coerceAtLeast(0.dp),
                        bottomStart = startCorner.coerceAtLeast(0.dp),
                        topEnd = endCorner.coerceAtLeast(0.dp),
                        bottomEnd = endCorner.coerceAtLeast(0.dp)
                    )
                    Surface(
                        onClick = { onSelect(option) },
                        interactionSource = interaction,
                        shape = shape,
                        color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .semantics { role = Role.RadioButton }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = label(option),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
