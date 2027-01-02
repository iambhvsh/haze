package `in`.iambhvsh.haze.presentation.tv

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.SystemUpdateAlt
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.IconButton
import androidx.tv.material3.ListItem
import androidx.tv.material3.OutlinedButton
import androidx.tv.material3.Switch
import androidx.tv.material3.Text
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.domain.model.ExtensionRepo
import `in`.iambhvsh.haze.domain.model.MarketplaceExtension
import `in`.iambhvsh.haze.presentation.marketplace.extensionRepoLabel
import `in`.iambhvsh.haze.presentation.marketplace.extensionSubtitle

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun ExtensionsList(
    visible: List<MarketplaceExtension>,
    repos: List<ExtensionRepo>,
    selectedKey: String?,
    showInstalled: Boolean,
    rowRequester: (String) -> FocusRequester,
    onFocusExtension: (String) -> Unit
) {
    if (visible.isEmpty()) {
        androidx.compose.material3.Text(
            text = stringResource(if (showInstalled) R.string.mk_no_sources else R.string.st_pull_repo_hint),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 24.dp)
        )
        return
    }
    LazyColumn(
        modifier = Modifier.focusRestorer(selectedKey?.let { rowRequester(it) } ?: FocusRequester.Default),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        contentPadding = PaddingValues(top = 4.dp, bottom = 32.dp)
    ) {
        itemsIndexed(visible, key = { _, it -> it.key }) { index, extension ->
            ListItem(
                selected = extension.key == selectedKey,
                onClick = { },
                headlineContent = {
                    Text(extension.manifest.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
                supportingContent = {
                    val status = statusLabel(extension)
                    Text(
                        if (showInstalled) {
                            extensionRepoLabel(repos, extension.manifest.repoId) + " · " + status
                        } else {
                            status
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingContent = {
                    if (showInstalled) {
                        Text("${index + 1}", style = MaterialTheme.typography.titleMedium)
                    } else {
                        Icon(Icons.Default.Extension, contentDescription = null, modifier = Modifier.size(20.dp))
                    }
                },
                modifier = Modifier
                    .focusRequester(rowRequester(extension.key))
                    .onFocusChanged { if (it.isFocused) onFocusExtension(extension.key) }
            )
        }
    }
}

@Composable
internal fun statusLabel(extension: MarketplaceExtension): String = when {
    !extension.manifest.isSupported -> stringResource(R.string.mk_unsupported)
    extension.hasUpdate -> stringResource(R.string.action_update)
    extension.isEnabled -> stringResource(R.string.er_active_player)
    extension.isInstalled -> stringResource(R.string.mk_paused)
    else -> extension.manifest.language
}

@Composable
internal fun ExtensionDetail(
    extension: MarketplaceExtension,
    repoLabel: String,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onInstall: () -> Unit,
    onUpdate: () -> Unit,
    onEnabledChange: (Boolean) -> Unit,
    onMove: (Int) -> Unit,
    onRemove: () -> Unit
) {
    val manifest = extension.manifest
    Column(Modifier.fillMaxWidth()) {
        androidx.compose.material3.Text(
            text = manifest.name,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.semantics { heading() }
        )
        Spacer(Modifier.height(4.dp))
        androidx.compose.material3.Text(
            text = extensionSubtitle(extension, repoLabel) + "  ·  " + manifest.author,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (manifest.description.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            androidx.compose.material3.Text(
                text = manifest.description,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 5,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(20.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            when {
                !extension.isInstalled -> Button(
                    onClick = onInstall,
                    enabled = manifest.isSupported,
                    contentPadding = ButtonDefaults.ButtonWithIconContentPadding
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                    Text(stringResource(R.string.action_install))
                }
                extension.hasUpdate -> Button(
                    onClick = onUpdate,
                    contentPadding = ButtonDefaults.ButtonWithIconContentPadding
                ) {
                    Icon(Icons.Default.SystemUpdateAlt, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                    Text(stringResource(R.string.action_update))
                }
            }
            if (extension.isInstalled) {
                if (canMoveUp) {
                    IconButton(onClick = { onMove(-1) }) {
                        Icon(Icons.Default.ArrowUpward, contentDescription = stringResource(R.string.cd_move_up, manifest.name))
                    }
                }
                if (canMoveDown) {
                    IconButton(onClick = { onMove(1) }) {
                        Icon(Icons.Default.ArrowDownward, contentDescription = stringResource(R.string.cd_move_down, manifest.name))
                    }
                }
                OutlinedButton(
                    onClick = onRemove,
                    contentPadding = ButtonDefaults.ButtonWithIconContentPadding
                ) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                    Text(stringResource(R.string.action_remove))
                }
            }
        }

        if (extension.isInstalled && manifest.isSupported) {
            Spacer(Modifier.height(16.dp))
            ListItem(
                selected = false,
                onClick = { onEnabledChange(!extension.isEnabled) },
                headlineContent = { Text(stringResource(R.string.er_active_player)) },
                trailingContent = { Switch(checked = extension.isEnabled, onCheckedChange = null) },
                modifier = Modifier.width(420.dp)
            )
        }
    }
}
