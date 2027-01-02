@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.marketplace

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.domain.model.ExtensionManifest
import `in`.iambhvsh.haze.domain.model.ExtensionStatus
import `in`.iambhvsh.haze.domain.model.MarketplaceExtension
import `in`.iambhvsh.haze.presentation.components.SeedTheme
import `in`.iambhvsh.haze.presentation.components.rememberRowCarry
import `in`.iambhvsh.haze.presentation.components.squish
import kotlin.math.roundToInt

internal val MarketplaceExtension.isGone: Boolean get() = manifest.status == ExtensionStatus.DOWN

internal fun sourceSeed(key: String): Color = Color.hsv(((key.hashCode() * 47L) and 0x7fffffff) % 360f, 0.7f, 0.9f)

private val FaceShapes = listOf(
    MaterialShapes.Cookie9Sided, MaterialShapes.Cookie4Sided, MaterialShapes.Clover8Leaf,
    MaterialShapes.Cookie7Sided, MaterialShapes.Sunny, MaterialShapes.Cookie12Sided
)

@Composable
internal fun SourceFace(manifest: ExtensionManifest, size: Dp, modifier: Modifier = Modifier) = SeedTheme(sourceSeed(manifest.key)) {
    var pictured by remember(manifest.iconUrl) { mutableStateOf(false) }
    Surface(
        shape = FaceShapes[(manifest.key.hashCode() and 0x7fffffff) % FaceShapes.size].toShape(),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = modifier.size(size)
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (!pictured) Text(
                manifest.name.take(1).uppercase(),
                style = if (size >= 72.dp) MaterialTheme.typography.displaySmall else MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Black
            )
            if (manifest.iconUrl != null) AsyncImage(
                model = manifest.iconUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                onSuccess = { pictured = true },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

internal enum class SourceKind(@StringRes val labelRes: Int, vararg val tags: String) {
    MOVIES(R.string.store_kind_movies, "movies", "movie", "films"),
    SHOWS(R.string.store_kind_shows, "series", "tv", "shows"),
    ANIME(R.string.store_kind_anime, "anime"),
    DRAMA(R.string.store_kind_drama, "asian-drama", "kdrama", "k-drama"),
    SUBTITLES(R.string.player_subtitles, "subtitles"),
    DUBBED(R.string.store_kind_dub, "dub", "dual-audio", "multi-audio"),
    SUBBED(R.string.store_kind_sub, "sub"),
    SHARP(R.string.store_kind_4k, "4k", "uhd");

    fun of(manifest: ExtensionManifest): Boolean = tags.any { it in manifest.tags }
}

@Composable
internal fun kindsLine(manifest: ExtensionManifest): String {
    val kinds = SourceKind.entries.filter { it <= SourceKind.SUBTITLES && it.of(manifest) }.map { stringResource(it.labelRes) }
    val language = manifest.language.takeUnless { it.equals("Multi", ignoreCase = true) } ?: stringResource(R.string.store_many_languages)
    return listOf(kinds.joinToString(", "), language).filter { it.isNotEmpty() }.joinToString(" · ")
}

@Composable
internal fun SourceRow(
    extension: MarketplaceExtension,
    index: Int,
    count: Int,
    onOpen: () -> Unit,
    onEnabledChange: (Boolean) -> Unit,
    onMove: (Int) -> Unit
) {
    val manifest = extension.manifest
    val colors = MaterialTheme.colorScheme
    val carry = rememberRowCarry(extension.key, index, count, ListItemDefaults.SegmentedGap, onMove)
    val up = stringResource(R.string.cd_move_up, manifest.name)
    val down = stringResource(R.string.cd_move_down, manifest.name)
    val bad = extension.isGone || !manifest.isSupported
    Surface(
        shape = if (carry.held) RoundedCornerShape(24.dp) else ListItemDefaults.segmentedShapes(index = index, count = count).shape,
        color = if (carry.held) colors.primaryContainer else colors.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth().then(carry.row)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 76.dp)
                    .clickable(onClick = onOpen)
                    .semantics {
                        customActions = buildList {
                            if (index > 0) add(CustomAccessibilityAction(up) { onMove(-1); true })
                            if (index < count - 1) add(CustomAccessibilityAction(down) { onMove(1); true })
                        }
                    }
                    .padding(start = 14.dp, top = 10.dp, bottom = 10.dp)
            ) {
                SourceFace(manifest, 48.dp, Modifier.alpha(if (extension.isActive && !bad) 1f else 0.5f))
                Column(Modifier.weight(1f)) {
                    Text(manifest.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        sourceStanding(extension),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (bad) colors.error else colors.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Switch(
                checked = extension.isEnabled,
                onCheckedChange = onEnabledChange,
                enabled = manifest.isSupported,
                modifier = Modifier.padding(start = 10.dp).semantics { contentDescription = manifest.name }
            )
            if (count > 1) Box(contentAlignment = Alignment.Center, modifier = Modifier.size(52.dp, 76.dp).then(carry.handle)) {
                Icon(Icons.Default.DragHandle, contentDescription = null, tint = colors.onSurfaceVariant)
            } else Box(Modifier.width(16.dp))
        }
    }
}

@Composable
private fun sourceStanding(extension: MarketplaceExtension): String {
    val rate = extension.usage.successRate
    return when {
        !extension.manifest.isSupported -> stringResource(R.string.st_needs_newer_app)
        extension.isGone -> stringResource(R.string.store_gone)
        !extension.isEnabled -> stringResource(R.string.store_off)
        rate != null -> stringResource(R.string.store_worked, (rate * 100).roundToInt())
        extension.manifest.isFallback -> stringResource(R.string.store_backup)
        else -> kindsLine(extension.manifest)
    }
}

@Composable
internal fun SourceCard(extension: MarketplaceExtension, onOpen: () -> Unit, onAdd: () -> Unit, modifier: Modifier = Modifier) {
    val manifest = extension.manifest
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onOpen,
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        interactionSource = interaction,
        modifier = modifier.fillMaxWidth().squish(interaction, 0.98f)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                SourceFace(manifest, 56.dp, Modifier.alpha(if (extension.isGone) 0.5f else 1f))
                Column(Modifier.weight(1f)) {
                    Text(manifest.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(kindsLine(manifest), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                when {
                    extension.isInstalled -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text(stringResource(R.string.store_added), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    }
                    manifest.isSupported && !extension.isGone -> Button(onClick = onAdd, shapes = ButtonDefaults.shapes(), modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.store_add), fontWeight = FontWeight.Bold)
                    }
                }
            }
            val trouble = when {
                !manifest.isSupported -> stringResource(R.string.st_needs_newer_app)
                manifest.status == ExtensionStatus.SLOW -> stringResource(R.string.store_slow)
                else -> null
            }
            if (manifest.description.isNotBlank()) Text(manifest.description, style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
            if (trouble != null) Text(trouble, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.tertiary)
        }
    }
}
