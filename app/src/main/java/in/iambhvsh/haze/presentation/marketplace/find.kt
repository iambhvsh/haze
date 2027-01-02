@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.marketplace

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.domain.model.MarketplaceExtension
import `in`.iambhvsh.haze.domain.model.MarketplaceSort
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import `in`.iambhvsh.haze.presentation.components.LibraryEmptyState

internal fun LazyGridScope.find(
    state: MarketplaceUiState,
    viewModel: MarketplaceViewModel,
    onOpen: (MarketplaceExtension) -> Unit,
    onCollections: () -> Unit
) {
    if (state.catalog.extensions.isEmpty()) {
        if (state.catalog.isSyncing) skeleton() else wide("no-list") {
            LibraryEmptyState(Icons.Default.Storefront, stringResource(R.string.st_no_catalog), stringResource(R.string.store_no_list_body)) {
                Button(onClick = viewModel::refresh, shapes = ButtonDefaults.shapes(), modifier = Modifier.heightIn(min = 56.dp)) { Text(stringResource(R.string.action_try_again), fontWeight = FontWeight.Bold) }
            }
        }
        return
    }
    wide("tools") { FindTools(state, viewModel) }
    // What is already yours only comes up when it is looked for.
    val (gone, working) = state.results.filter { !it.isInstalled || state.query.isNotBlank() }.partition { it.isGone }
    if (working.isEmpty()) wide("nothing") {
        when {
            state.isFiltered -> LibraryEmptyState(Icons.Default.Search, stringResource(R.string.er_nothing_matches), stringResource(R.string.store_nothing_body)) {
                FilledTonalButton(onClick = { viewModel.setQuery(""); viewModel.clearTag() }, shapes = ButtonDefaults.shapes(), modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.store_show_all), fontWeight = FontWeight.Bold) }
            }
            else -> LibraryEmptyState(Icons.Default.DoneAll, stringResource(R.string.store_have_all), stringResource(R.string.store_have_all_body)) {
                Button(onClick = onCollections, shapes = ButtonDefaults.shapes(), modifier = Modifier.heightIn(min = 56.dp)) { Text(stringResource(R.string.sources_add), fontWeight = FontWeight.Bold) }
            }
        }
    }
    items(working, key = { it.key }) { Card(it, viewModel, onOpen) }
    if (gone.isNotEmpty()) {
        wide("gone-toggle") { GoneToggle(gone.size, state.showGone, onToggle = viewModel::toggleGone) }
        if (state.showGone) items(gone, key = { it.key }) { Card(it, viewModel, onOpen) }
    }
}

@Composable
private fun LazyGridItemScope.Card(source: MarketplaceExtension, viewModel: MarketplaceViewModel, onOpen: (MarketplaceExtension) -> Unit) {
    val moving = if (ExpressiveMotion.reducedMotion()) Modifier else Modifier.animateItem(
        fadeInSpec = ExpressiveMotion.finiteEffectsSpec(),
        placementSpec = ExpressiveMotion.finiteSpatialSpec(),
        fadeOutSpec = ExpressiveMotion.finiteEffectsSpec()
    )
    SourceCard(source, onOpen = { onOpen(source) }, onAdd = { viewModel.install(source) }, modifier = moving.padding(bottom = 10.dp))
}

@Composable
private fun FindTools(state: MarketplaceUiState, viewModel: MarketplaceViewModel) {
    var sorting by remember { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    // Only kinds there is something of, in the words people use for them.
    val tags = remember(state.catalog.extensions) {
        SourceKind.entries.mapNotNull { kind ->
            val sources = state.catalog.extensions.filter { !it.isGone && kind.of(it.manifest) }
            kind.tags.firstOrNull { tag -> sources.any { tag in it.manifest.tags } }?.let { it to kind }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextField(
                value = state.query,
                onValueChange = viewModel::setQuery,
                placeholder = { Text(stringResource(R.string.st_search_sources_tags), maxLines = 1) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = if (state.query.isEmpty()) null else {
                    {
                        IconButton(onClick = { viewModel.setQuery("") }, shapes = IconButtonDefaults.shapes()) {
                            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.cd_clear_search))
                        }
                    }
                },
                singleLine = true,
                shape = CircleShape,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
                colors = fieldColors(),
                modifier = Modifier.weight(1f)
            )
            Box {
                FilledTonalIconButton(onClick = { sorting = true }, shapes = IconButtonDefaults.shapes(), modifier = Modifier.size(56.dp)) {
                    Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = stringResource(R.string.cd_sort_by, stringResource(state.sort.labelRes)))
                }
                DropdownMenu(expanded = sorting, onDismissRequest = { sorting = false }, shape = RoundedCornerShape(24.dp)) {
                    MarketplaceSort.entries.forEach { sort ->
                        DropdownMenuItem(
                            text = { Text(stringResource(sort.labelRes), fontWeight = if (sort == state.sort) FontWeight.Black else null) },
                            onClick = {
                                viewModel.setSort(sort)
                                sorting = false
                            },
                            trailingIcon = if (sort == state.sort) {
                                { Icon(Icons.Default.Check, contentDescription = null) }
                            } else null
                        )
                    }
                }
            }
        }
        if (tags.size > 1) LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(tags, key = { it.first }) { (tag, kind) ->
                ToggleButton(
                    checked = state.tag == tag,
                    onCheckedChange = { viewModel.toggleTag(tag) },
                    contentPadding = PaddingValues(horizontal = 18.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(stringResource(kind.labelRes), maxLines = 1) }
            }
        }
    }
}

@Composable
private fun GoneToggle(count: Int, open: Boolean, onToggle: () -> Unit) {
    val turn by animateFloatAsState(if (open) 180f else 0f, ExpressiveMotion.spatialSpec(), label = "Fold")
    val state = stringResource(if (open) R.string.cd_expanded else R.string.cd_collapsed)
    Surface(onClick = onToggle, shape = CircleShape, color = Color.Transparent, modifier = Modifier.fillMaxWidth().semantics { stateDescription = state }) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = 56.dp).padding(horizontal = 12.dp)) {
            Text(
                pluralStringResource(R.plurals.store_gone_list, count, count),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.rotate(turn))
        }
    }
}

@Composable
internal fun fieldColors() = TextFieldDefaults.colors(
    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
    disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
    focusedIndicatorColor = Color.Transparent,
    unfocusedIndicatorColor = Color.Transparent,
    disabledIndicatorColor = Color.Transparent
)
