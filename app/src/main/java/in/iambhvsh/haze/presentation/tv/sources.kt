package `in`.iambhvsh.haze.presentation.tv

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SystemUpdateAlt
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.OutlinedButton
import androidx.tv.material3.Text
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.domain.model.ExtensionRepo
import `in`.iambhvsh.haze.domain.model.MarketplaceExtension

internal enum class TvSourcesTab { INSTALLED, BROWSE, REPOSITORIES }

@Composable
internal fun ExtensionsHeaderActions(
    isSyncing: Boolean,
    hasUpdates: Boolean,
    onRefresh: () -> Unit,
    onUpdateAll: () -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedButton(
            onClick = onRefresh,
            enabled = !isSyncing,
            contentPadding = ButtonDefaults.ButtonWithIconContentPadding
        ) {
            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
            Spacer(Modifier.width(ButtonDefaults.IconSpacing))
            Text(stringResource(R.string.action_refresh_repositories))
        }
        if (hasUpdates) {
            Button(
                onClick = onUpdateAll,
                contentPadding = ButtonDefaults.ButtonWithIconContentPadding
            ) {
                Icon(Icons.Default.SystemUpdateAlt, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                Text(stringResource(R.string.action_update_all))
            }
        }
    }
}

@Composable
internal fun ExtensionsConfirmPanels(
    pendingRemove: MarketplaceExtension?,
    pendingRepoRemove: ExtensionRepo?,
    addingRepo: Boolean,
    onConfirmRemove: (MarketplaceExtension) -> Unit,
    onCancelRemove: () -> Unit,
    onConfirmRepoRemove: (ExtensionRepo) -> Unit,
    onCancelRepoRemove: () -> Unit,
    onAddRepo: (String) -> Unit,
    onCancelAddRepo: () -> Unit
) {
    pendingRemove?.let { extension ->
        TvConfirmPanel(
            title = stringResource(R.string.action_remove) + "?",
            message = extension.manifest.name,
            confirmLabel = stringResource(R.string.action_remove),
            onConfirm = { onConfirmRemove(extension) },
            onCancel = onCancelRemove
        )
    }

    pendingRepoRemove?.let { repo ->
        TvConfirmPanel(
            title = stringResource(R.string.action_remove) + "?",
            message = repo.name,
            confirmLabel = stringResource(R.string.action_remove),
            onConfirm = { onConfirmRepoRemove(repo) },
            onCancel = onCancelRepoRemove
        )
    }

    if (addingRepo) {
        AddRepoPanel(
            onAdd = onAddRepo,
            onCancel = onCancelAddRepo
        )
    }
}
