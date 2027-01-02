package `in`.iambhvsh.haze.presentation.settings

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.presentation.settings.components.RowTint

/** Shelf-style segmented rounded category row with animated corner morph on press. */
@Composable
internal fun ShelfCategoryRow(
    category: SettingsCategory,
    index: Int,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    val containerColor = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val cornerSpec = spring<Dp>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
    val topRadius by animateDpAsState(
        targetValue = when {
            count == 1 -> if (isPressed) 10.dp else 28.dp
            isPressed || index == 0 -> 28.dp
            else -> 4.dp
        },
        animationSpec = cornerSpec,
        label = "settingsTopRadius_${category.key}"
    )
    val bottomRadius by animateDpAsState(
        targetValue = when {
            count == 1 -> if (isPressed) 10.dp else 28.dp
            isPressed || index == count - 1 -> 28.dp
            else -> 4.dp
        },
        animationSpec = cornerSpec,
        label = "settingsBottomRadius_${category.key}"
    )
    val itemShape = RoundedCornerShape(
        topStart = topRadius.coerceAtLeast(0.dp),
        topEnd = topRadius.coerceAtLeast(0.dp),
        bottomStart = bottomRadius.coerceAtLeast(0.dp),
        bottomEnd = bottomRadius.coerceAtLeast(0.dp)
    )
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(itemShape)
            .clickable(interactionSource = interactionSource, indication = ripple(), onClick = onClick),
        shape = itemShape,
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        Row(modifier = Modifier.padding(16.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Icon(category.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.size(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(category.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                Text(category.status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(modifier = Modifier.size(8.dp))
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f), modifier = Modifier.size(24.dp))
        }
    }
}

/** Each cluster has a colour, on the first page and inside its categories. */
@Composable
internal fun SettingsCategory.tint(): RowTint = with(MaterialTheme.colorScheme) {
    when (cluster % 3) {
        0 -> RowTint(primaryContainer, onPrimaryContainer)
        1 -> RowTint(tertiaryContainer, onTertiaryContainer)
        else -> RowTint(secondaryContainer, onSecondaryContainer)
    }
}

/** Every category keeps a shape of its own, so it can be found again without reading. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun CategoryIcon(category: SettingsCategory, selected: Boolean = false) {
    val scheme = MaterialTheme.colorScheme
    val tint = if (selected) RowTint(scheme.primary, scheme.onPrimary) else category.tint()
    val shapes = listOf(MaterialShapes.Cookie9Sided, MaterialShapes.Clover4Leaf, MaterialShapes.Sunny, MaterialShapes.Cookie6Sided, MaterialShapes.Flower)
    val shape = shapes[category.key.sumOf { it.code } % shapes.size]
    Surface(shape = shape.toShape(), color = tint.container, contentColor = tint.content) {
        Icon(category.icon, contentDescription = null, modifier = Modifier.padding(13.dp).size(24.dp))
    }
}
