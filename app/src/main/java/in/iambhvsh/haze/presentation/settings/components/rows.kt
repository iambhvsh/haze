package `in`.iambhvsh.haze.presentation.settings.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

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

@Composable
internal fun SettingsFooter(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp)
    )
}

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

/** [highlight] (0..1) blends toward primaryContainer to pulse a search-result target. */
@Composable
internal fun rowContainerColor(highlight: Float): Color =
    if (highlight > 0f) {
        lerp(MaterialTheme.colorScheme.surfaceContainer, MaterialTheme.colorScheme.primaryContainer, highlight)
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }

internal class RowTint(val container: Color, val content: Color)

internal val LocalRowTint = compositionLocalOf<RowTint?> { null }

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

/** Keeps fixed 28dp/4dp segmented corners instead of morphing to pills when selected/pressed. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun fixedSegmentedShapes(index: Int, count: Int): ListItemShapes {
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
