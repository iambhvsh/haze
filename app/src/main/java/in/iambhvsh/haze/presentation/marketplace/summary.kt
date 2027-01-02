@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.marketplace

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Update
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.times
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.settings.SourceSearchMode
import `in`.iambhvsh.haze.domain.model.ExtensionManifest
import `in`.iambhvsh.haze.domain.model.ExtensionRepo
import `in`.iambhvsh.haze.domain.model.MarketplaceExtension
import `in`.iambhvsh.haze.presentation.components.ConnectedChoiceGroup
import `in`.iambhvsh.haze.presentation.components.SeedTheme

// region Your sources at a glance

/** How many there are to play from, and how they are asked. */
@Composable
internal fun LineupCard(ready: List<MarketplaceExtension>, choice: Boolean, mode: SourceSearchMode, onModeChange: (SourceSearchMode) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(shape = RoundedCornerShape(36.dp), color = colors.primaryContainer, contentColor = colors.onPrimaryContainer, modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.padding(20.dp)) {
            if (ready.isNotEmpty()) FaceStack(ready.map { it.manifest })
            Column {
                Text(
                    if (ready.isEmpty()) stringResource(R.string.store_none_on) else pluralStringResource(R.plurals.store_ready, ready.size, ready.size),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Black
                )
                Text(
                    stringResource(
                        when {
                            ready.isEmpty() -> R.string.store_none_on_body
                            ready.size == 1 -> R.string.store_ready_one_body
                            mode == SourceSearchMode.ALL_AT_ONCE -> R.string.store_all_body
                            else -> R.string.store_order_body
                        }
                    ),
                    style = MaterialTheme.typography.bodyLarge
                )
            }
            if (choice) {
                val labels = SourceSearchMode.entries.associateWith { stringResource(it.labelRes) }
                ConnectedChoiceGroup(options = SourceSearchMode.entries, selected = mode, label = { labels.getValue(it) }, onSelect = onModeChange)
            }
        }
    }
}

/** The first few faces, each a little over the one before. */
@Composable
private fun FaceStack(sources: List<ExtensionManifest>) {
    val shown = sources.take(if (sources.size > 6) 5 else 6)
    val more = sources.size - shown.size
    val step = 40.dp
    Box(Modifier.width(56.dp + (shown.size - if (more > 0) 0 else 1) * step)) {
        shown.forEachIndexed { index, manifest -> SourceFace(manifest, 56.dp, Modifier.padding(start = index * step).size(56.dp)) }
        if (more > 0) Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.padding(start = shown.size * step).size(56.dp)
        ) {
            Box(contentAlignment = Alignment.Center) { Text(stringResource(R.string.store_more_count, more), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black) }
        }
    }
}

/** Something about your sources that one tap puts right. */
@Composable
internal fun FixCard(title: String, body: String, action: String, attention: Boolean, onAction: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = if (attention) colors.tertiaryContainer else colors.surfaceContainerHighest,
        contentColor = if (attention) colors.onTertiaryContainer else colors.onSurface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(18.dp)) {
            Column {
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
                Text(body, style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
            if (attention) Button(
                onClick = onAction,
                colors = ButtonDefaults.buttonColors(containerColor = colors.tertiary, contentColor = colors.onTertiary),
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(Icons.Default.Update, contentDescription = null, modifier = Modifier.padding(end = 8.dp).size(20.dp))
                Text(action, fontWeight = FontWeight.Bold)
            } else FilledTonalButton(onClick = onAction, shapes = ButtonDefaults.shapes(), modifier = Modifier.heightIn(min = 48.dp)) {
                Text(action, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// endregion

/** A collection: whose sources these are and when they were last looked through. */
@Composable
internal fun CollectionCard(repo: ExtensionRepo, working: Int, index: Int, count: Int, onRemove: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val icon: ImageVector = if (repo.isBuiltIn) Icons.Default.Storefront else Icons.Default.Public
    Surface(
        shape = ListItemDefaults.segmentedShapes(index = index, count = count).shape,
        color = colors.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.padding(start = 14.dp, end = 8.dp, top = 14.dp, bottom = 14.dp)) {
            SeedTheme(sourceSeed(repo.id)) {
                Surface(shape = MaterialShapes.Cookie9Sided.toShape(), color = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(52.dp)) {
                    Box(contentAlignment = Alignment.Center) { Icon(icon, contentDescription = null) }
                }
            }
            Column(Modifier.weight(1f).fillMaxHeight()) {
                Text(repo.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    if (repo.error != null) repo.error
                    else listOf(pluralStringResource(R.plurals.store_working, working, working), lastSyncLabel(repo.lastSyncedAt)).joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (repo.error != null) colors.error else colors.onSurfaceVariant
                )
                if (!repo.isBuiltIn) Text(repo.url.substringAfter("://"), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (!repo.isBuiltIn) TextButton(onClick = onRemove, shapes = ButtonDefaults.shapes(), modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_remove), fontWeight = FontWeight.Bold)
            }
        }
    }
}
