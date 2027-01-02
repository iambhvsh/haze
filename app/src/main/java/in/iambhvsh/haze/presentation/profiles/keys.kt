package `in`.iambhvsh.haze.presentation.profiles

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion

@Composable
internal fun PinDot(filled: Boolean, color: Color) {
    val size by animateDpAsState(if (filled) 20.dp else 12.dp, ExpressiveMotion.spatialSpec(), label = "Dot")
    Box(
        Modifier
            .size(size.coerceAtLeast(0.dp))
            .background(if (filled) color else color.copy(alpha = 0.28f), CircleShape)
    )
}

@Composable
internal fun PinKey(
    label: String,
    size: Dp,
    color: Color,
    ink: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    onLongClick: (() -> Unit)? = null,
    onLongClickLabel: String? = null
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val corner by animateDpAsState(if (pressed) size * 0.26f else size / 2, ExpressiveMotion.spatialSpec(), label = "Key corner")
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(corner.coerceAtLeast(0.dp)))
            .background(color.copy(alpha = if (enabled || icon == null) color.alpha else color.alpha * 0.35f))
            .combinedClickable(
                interactionSource = interaction,
                indication = ripple(),
                enabled = enabled,
                role = Role.Button,
                onLongClick = onLongClick,
                onLongClickLabel = onLongClickLabel,
                onClick = onClick
            )
            .then(if (icon != null) Modifier.semantics { contentDescription = label } else Modifier)
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = if (enabled) ink else ink.copy(alpha = 0.4f), modifier = Modifier.size(28.dp))
        else Text(label, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = ink)
    }
}
