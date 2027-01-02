package `in`.iambhvsh.haze.presentation.home

import androidx.annotation.StringRes
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.presentation.components.isCompactWidth
import `in`.iambhvsh.haze.presentation.components.squish

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ChooseForMe(onPick: () -> Unit, onTime: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val big = 36.dp
    val small = 10.dp
    val pick: @Composable (Modifier, Shape) -> Unit = { space, shape ->
        HelpCard(Icons.Default.Casino, MaterialShapes.Cookie7Sided.toShape(), R.string.pick_title, R.string.pick_body, shape, colors.tertiaryContainer, colors.tertiary, onPick, space)
    }
    val time: @Composable (Modifier, Shape) -> Unit = { space, shape ->
        HelpCard(Icons.Default.Timer, MaterialShapes.Cookie4Sided.toShape(), R.string.time_title, R.string.time_body, shape, colors.secondaryContainer, colors.secondary, onTime, space)
    }
    if (isCompactWidth) {
        Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            pick(Modifier, RoundedCornerShape(big, big, small, small))
            time(Modifier, RoundedCornerShape(small, small, big, big))
        }
    } else {
        Row(modifier, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            pick(Modifier.weight(1f), RoundedCornerShape(topStart = big, bottomStart = big, topEnd = small, bottomEnd = small))
            time(Modifier.weight(1f), RoundedCornerShape(topStart = small, bottomStart = small, topEnd = big, bottomEnd = big))
        }
    }
}

@Composable
private fun HelpCard(
    icon: ImageVector,
    badge: Shape,
    @StringRes title: Int,
    @StringRes body: Int,
    shape: Shape,
    container: Color,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = shape,
        color = container,
        contentColor = contentColorFor(container),
        modifier = modifier.fillMaxWidth().squish(interaction, 0.97f)
    ) {
        Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = badge, color = accent, contentColor = contentColorFor(accent), modifier = Modifier.size(60.dp)) {
                Box(contentAlignment = Alignment.Center) { Icon(icon, contentDescription = null, modifier = Modifier.size(28.dp)) }
            }
            Column(Modifier.weight(1f).padding(start = 16.dp)) {
                Text(stringResource(title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                Text(stringResource(body), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
