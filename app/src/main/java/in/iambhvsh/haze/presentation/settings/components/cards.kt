@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.settings.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.settings.AccentColor
import `in`.iambhvsh.haze.data.settings.ThemeMode
import `in`.iambhvsh.haze.domain.model.Profile
import `in`.iambhvsh.haze.presentation.components.AppMark
import `in`.iambhvsh.haze.presentation.components.SeedTheme
import `in`.iambhvsh.haze.presentation.components.SegmentedGroup
import `in`.iambhvsh.haze.presentation.components.squish
import `in`.iambhvsh.haze.presentation.profiles.ProfileAvatarBadge
import `in`.iambhvsh.haze.presentation.profiles.profileSeed
import `in`.iambhvsh.haze.presentation.settings.CategoryIcon
import `in`.iambhvsh.haze.presentation.settings.SettingsCategory

@Composable
internal fun ProfileCard(profile: Profile, onClick: () -> Unit, modifier: Modifier = Modifier) {
    SeedTheme(profileSeed(profile.avatar)) {
        val interaction = remember { MutableInteractionSource() }
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(36.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            interactionSource = interaction,
            modifier = modifier.fillMaxWidth().squish(interaction, 0.98f)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 14.dp, end = 18.dp, top = 12.dp, bottom = 12.dp)) {
                ProfileAvatarBadge(profile.avatar, size = 84.dp)
                Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                    Text(profile.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(stringResource(R.string.set_profile_card), style = MaterialTheme.typography.bodyMedium)
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
            }
        }
    }
}

/** [flat] lays out a solo-row tile horizontally to stay compact. */
@Composable
internal fun CategoryTile(category: SettingsCategory, flat: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val words: @Composable (Modifier) -> Unit = { place ->
        Column(place) {
            Text(category.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(category.status, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        interactionSource = interaction,
        modifier = modifier.squish(interaction, 0.97f)
    ) {
        if (flat) Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(14.dp)) {
            CategoryIcon(category)
            words(Modifier.weight(1f).padding(start = 14.dp))
        } else Column(Modifier.fillMaxWidth().padding(14.dp)) {
            CategoryIcon(category)
            words(Modifier.padding(start = 2.dp, top = 12.dp, bottom = 2.dp))
        }
    }
}

@Composable
internal fun CardRow(index: Int, count: Int, highlight: Float, modifier: Modifier, content: @Composable () -> Unit) {
    Surface(
        shape = ListItemDefaults.segmentedShapes(index = index, count = count).shape,
        color = rowContainerColor(highlight),
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier.fillMaxWidth(),
        content = content
    )
}

@Composable
internal fun RowTitle(icon: ImageVector, title: String, detail: String?, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        RowIcon(icon)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
            if (detail != null) Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
internal fun ThemeRow(
    index: Int,
    count: Int,
    icon: ImageVector,
    title: String,
    selected: ThemeMode,
    amoled: Boolean,
    onSelect: (ThemeMode, Boolean) -> Unit,
    modifier: Modifier,
    highlight: Float
) = CardRow(index, count, highlight, modifier) {
    val activeLabel = if (selected == ThemeMode.DARK && amoled) "OLED" else selected.label
    val options = listOf(
        Triple("System", ThemeMode.SYSTEM, false),
        Triple("Light", ThemeMode.LIGHT, false),
        Triple("Dark", ThemeMode.DARK, false),
        Triple("OLED", ThemeMode.DARK, true)
    )
    Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.padding(16.dp).fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            RowIcon(icon)
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                Text(activeLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        SegmentedGroup(
            options = options,
            selected = options.firstOrNull { (_, mode, isOled) ->
                selected == mode && (mode != ThemeMode.DARK || amoled == isOled)
            } ?: options.first(),
            label = { it.first },
            onSelect = { (_, mode, isOled) -> onSelect(mode, isOled) }
        )
    }
}

@Composable
internal fun AccentColorRow(
    index: Int,
    count: Int,
    accentColor: AccentColor,
    onClick: () -> Unit,
    modifier: Modifier,
    highlight: Float
) = CardRow(index, count, highlight, modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        RowIcon(Icons.Default.Palette)
        Column(Modifier.weight(1f)) {
            Text("Accent color", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
            Text(accentColor.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Box(modifier = Modifier.size(28.dp).background(Color(accentColor.argb), CircleShape))
    }
}

@Composable
internal fun AppRow(index: Int, count: Int, version: String, action: String, onAction: () -> Unit, modifier: Modifier, highlight: Float) =
    CardRow(index, count, highlight, modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp), modifier = Modifier.padding(18.dp)) {
            AppMark(96.dp)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                Text(version, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
                Button(onClick = onAction, shapes = ButtonDefaults.shapes(), modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(action, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
