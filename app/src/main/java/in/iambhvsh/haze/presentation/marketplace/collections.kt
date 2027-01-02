@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.marketplace

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.domain.model.ExtensionRepo
import kotlinx.coroutines.launch

internal fun LazyGridScope.collections(state: MarketplaceUiState, viewModel: MarketplaceViewModel, onRemove: (ExtensionRepo) -> Unit) {
    wide("add") { AddCollection(viewModel) }
    val repos = state.catalog.repos
    if (repos.isNotEmpty()) wide("collections-heading") { Heading(stringResource(R.string.store_your_collections)) }
    itemsIndexed(repos, key = { _, repo -> repo.id }) { index, repo ->
        Box(Modifier.padding(top = if (index > 0) ListItemDefaults.SegmentedGap else 0.dp)) {
            CollectionCard(repo, working = state.catalog.extensions.count { it.manifest.repoId == repo.id && !it.isGone }, index = index, count = repos.size, onRemove = { onRemove(repo) })
        }
    }
    wide("safe") {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.padding(horizontal = 8.dp, vertical = 20.dp)) {
            Icon(Icons.Default.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column {
                Text(stringResource(R.string.st_repo_data_note), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                Text(stringResource(R.string.st_repo_data_body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun AddCollection(viewModel: MarketplaceViewModel) {
    var link by rememberSaveable { mutableStateOf("") }
    val adding by viewModel.adding.collectAsState()
    val clipboard = LocalClipboard.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    // The link stays put when it fails, to be put right rather than typed again.
    val add = {
        if (link.isNotBlank() && !adding) {
            focus.clearFocus()
            viewModel.addRepo(link) { link = "" }
        }
    }
    Surface(
        shape = RoundedCornerShape(36.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.padding(20.dp)) {
            Column {
                Text(stringResource(R.string.store_add_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
                Text(stringResource(R.string.store_add_body), style = MaterialTheme.typography.bodyLarge)
            }
            TextField(
                value = link,
                onValueChange = { link = it },
                enabled = !adding,
                placeholder = { Text(stringResource(R.string.store_paste_hint), maxLines = 1) },
                trailingIcon = {
                    IconButton(
                        onClick = {
                            if (link.isNotEmpty()) link = "" else scope.launch {
                                link = clipboard.getClipEntry()?.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString()?.trim().orEmpty()
                            }
                        },
                        shapes = IconButtonDefaults.shapes()
                    ) {
                        if (link.isNotEmpty()) Icon(Icons.Default.Close, contentDescription = stringResource(R.string.action_clear))
                        else Icon(Icons.Default.ContentPaste, contentDescription = stringResource(R.string.store_paste))
                    }
                },
                singleLine = true,
                shape = CircleShape,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, autoCorrectEnabled = false, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { add() }),
                colors = fieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = add,
                enabled = link.isNotBlank() && !adding,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary, contentColor = MaterialTheme.colorScheme.onTertiary),
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
            ) {
                if (adding) LoadingIndicator(Modifier.padding(end = 8.dp).size(28.dp), color = LocalContentColor.current)
                Text(stringResource(if (adding) R.string.store_adding else R.string.store_add), fontWeight = FontWeight.Bold)
            }
        }
    }
}
