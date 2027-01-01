package `in`.iambhvsh.haze.presentation.settings

import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import androidx.compose.runtime.getValue
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Badge
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.presentation.components.ConnectedChoiceGroup

// Building blocks shared by the Settings page, its search results and the video shader screen.

/** A titled group of segmented rows inside a section, with an optional busy spinner. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SettingsGroupLabel(title: String, busy: Boolean = false, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() }
        )
        if (busy) LoadingIndicator(modifier = Modifier.size(20.dp))
    }
}

/** The explanatory note under a group of rows. */
@Composable
internal fun SettingsFooter(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp)
    )
}

/** A titled group of segmented rows with an optional explanatory footer, laid out as one block. */
@Composable
internal fun SettingsGroup(
    title: String,
    footer: String? = null,
    busy: Boolean = false,
    rows: @Composable ColumnScope.() -> Unit
) {
    Column {
        SettingsGroupLabel(title, busy)
        Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap), content = rows)
        footer?.let { SettingsFooter(it) }
    }
}

/**
 * A row's background. [highlight] (0 to 1) blends it toward the primary container: the pulse that
 * shows where a search result landed.
 */
@Composable
internal fun rowContainerColor(highlight: Float): Color =
    if (highlight > 0f) {
        lerp(MaterialTheme.colorScheme.surfaceContainer, MaterialTheme.colorScheme.primaryContainer, highlight)
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }

/**
 * Row colours. A row on, or chosen, keeps the same background as the others: its switch or radio
 * button already says so, and a filled row would swallow its icon tile and read as a different
 * kind of thing.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun settingsRowColors(highlight: Float = 0f) = rowContainerColor(highlight).let { container ->
    ListItemDefaults.segmentedColors(containerColor = container, selectedContainerColor = container)
}

/** The colours a page gives its rows' icons. */
internal class RowTint(val container: Color, val content: Color)

internal val LocalRowTint = compositionLocalOf<RowTint?> { null }

/** @param active it is on: the icon fills with the accent and squares up a little. */
@Composable
internal fun RowIcon(icon: ImageVector, active: Boolean = false) {
    val tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.88f)
    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = tint,
        modifier = Modifier.size(24.dp)
    )
}

/**
 * Fixed shelf-style segmented card corners (28.dp outer / 4.dp inner). Toggles and radios keep
 * these exact corners when checked/selected instead of morphing into pills.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun fixedSegmentedShapes(index: Int, count: Int): androidx.compose.material3.ListItemShapes {
    val outer = 28.dp
    val inner = 4.dp
    val shape = RoundedCornerShape(
        topStart = if (index == 0) outer else inner,
        topEnd = if (index == 0) outer else inner,
        bottomStart = if (index == count - 1) outer else inner,
        bottomEnd = if (index == count - 1) outer else inner
    )
    return ListItemDefaults.segmentedShapes(index = index, count = count).copy(
        shape = shape,
        selectedShape = shape,
        pressedShape = shape,
        focusedShape = shape,
        hoveredShape = shape,
        draggedShape = shape
    )
}

/** A row that opens something: another screen, a picker, or an action. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun NavigationRow(
    index: Int,
    count: Int,
    icon: ImageVector,
    title: String,
    supporting: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    badge: String? = null,
    highlight: Float = 0f
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = fixedSegmentedShapes(index = index, count = count).shape,
        color = rowContainerColor(highlight),
        contentColor = MaterialTheme.colorScheme.onSurface.let { if (enabled) it else it.copy(alpha = 0.38f) },
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            RowIcon(icon)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                Text(
                    supporting,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.let { if (enabled) it else it.copy(alpha = 0.38f) }
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                badge?.let { Badge { Text(it) } }
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** A row that turns something on or off; the whole row toggles, the switch only shows it. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SwitchRow(
    index: Int,
    count: Int,
    icon: ImageVector,
    title: String,
    supporting: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    highlight: Float = 0f
) {
    Surface(
        onClick = { onCheckedChange(!checked) },
        shape = fixedSegmentedShapes(index = index, count = count).shape,
        color = rowContainerColor(highlight),
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            RowIcon(icon, active = checked)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                Text(supporting, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = checked, onCheckedChange = null)
        }
    }
}

/** One of several rows of which exactly one is chosen. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun RadioRow(
    index: Int,
    count: Int,
    icon: ImageVector,
    title: String,
    supporting: String?,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlight: Float = 0f
) {
    Surface(
        onClick = onClick,
        shape = fixedSegmentedShapes(index = index, count = count).shape,
        color = rowContainerColor(highlight),
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            RowIcon(icon, active = selected)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold)
                supporting?.takeIf { it.isNotEmpty() }?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            RadioButton(selected = selected, onClick = null)
        }
    }
}

/**
 * A row whose choices sit in a button group under its title. The group spans the whole row rather
 * than the text column, so every choice gets as much room as the row has.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun <T> ChoiceRow(
    index: Int,
    count: Int,
    icon: ImageVector,
    title: String,
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    highlight: Float = 0f
) {
    Surface(
        shape = fixedSegmentedShapes(index = index, count = count).shape,
        color = rowContainerColor(highlight),
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                RowIcon(icon)
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                    supporting?.let {
                        Text(
                            it,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            AdaptiveChoices(
                options = options,
                selected = selected,
                label = label,
                onSelect = onSelect,
                modifier = Modifier.padding(top = 12.dp)
            )
        }
    }
}

/**
 * A connected button group while every choice fits its share of the width. With large text or many
 * choices the buttons wrap onto more lines instead, so no label is cut short.
 */
@Composable
private fun <T> AdaptiveChoices(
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
            SegmentedChoiceRow(
                options = rowOptions,
                selected = selected,
                label = label,
                onSelect = onSelect
            )
        }
    }
}

@Composable
internal fun <T> SegmentedChoiceRow(
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val cornerSpec = ExpressiveMotion.spatialSpec<androidx.compose.ui.unit.Dp>()
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        options.forEachIndexed { optIndex, option ->
            val active = option == selected
            val interaction = remember { MutableInteractionSource() }
            val pressed by interaction.collectIsPressedAsState()
            val first = optIndex == 0
            val last = optIndex == options.lastIndex
            val targetOuter = 21.dp
            val targetInner = if (active) 21.dp else if (pressed) 16.dp else 6.dp
            val startCorner by animateDpAsState(if (first) targetOuter else targetInner, cornerSpec, label = "choiceStart")
            val endCorner by animateDpAsState(if (last) targetOuter else targetInner, cornerSpec, label = "choiceEnd")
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
                color = if (active) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                contentColor = if (active) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .semantics { role = Role.RadioButton }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        label(option),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/** [text] with every occurrence of [query]'s words picked out, for search results. */
@Composable
internal fun highlighted(text: String, query: String): AnnotatedString {
    val ranges = SettingsSearch.highlights(text, query)
    if (ranges.isEmpty()) return AnnotatedString(text)
    val style = SpanStyle(
        background = MaterialTheme.colorScheme.tertiaryContainer,
        color = MaterialTheme.colorScheme.onTertiaryContainer,
        fontWeight = FontWeight.Bold
    )
    return buildAnnotatedString {
        var cursor = 0
        for (range in ranges) {
            append(text.substring(cursor, range.first))
            withStyle(style) { append(text.substring(range.first, range.last + 1)) }
            cursor = range.last + 1
        }
        append(text.substring(cursor))
    }
}
