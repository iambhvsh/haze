@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.marketplace

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.domain.model.MarketplaceExtension
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import `in`.iambhvsh.haze.presentation.components.LibraryEmptyState
import `in`.iambhvsh.haze.presentation.components.RowDrag
import `in`.iambhvsh.haze.presentation.components.SkeletonBox

internal fun LazyGridScope.mine(
    state: MarketplaceUiState,
    viewModel: MarketplaceViewModel,
    drag: RowDrag,
    onOpen: (MarketplaceExtension) -> Unit,
    onFind: () -> Unit
) {
    val sources = state.installed
    if (sources.isEmpty()) {
        if (state.catalog.extensions.isNotEmpty()) wide("none") {
            LibraryEmptyState(Icons.Default.Storefront, stringResource(R.string.sources_none), stringResource(R.string.st_source_install_note)) {
                Button(onClick = onFind, shapes = ButtonDefaults.shapes(), modifier = Modifier.heightIn(min = 56.dp)) { Text(stringResource(R.string.action_browse_marketplace), fontWeight = FontWeight.Bold) }
            }
        } else skeleton()
        return
    }
    wide("lineup") {
        val mode by viewModel.searchMode.collectAsState()
        // Subtitle add-ons are never asked for something to play.
        val players = sources.filter { it.manifest.engine.servesStreams }
        LineupCard(ready = players.filter { it.isActive && !it.isGone }, choice = players.size > 1, mode = mode, onModeChange = viewModel::setSearchMode)
    }
    if (state.updatable.isNotEmpty()) wide("updates") {
        val waiting = state.updatable
        FixCard(
            title = pluralStringResource(R.plurals.store_updates, waiting.size, waiting.size),
            body = waiting.joinToString { it.manifest.name },
            action = stringResource(R.string.action_update_all),
            attention = true,
            onAction = viewModel::updateAll
        )
    }
    val gone = sources.filter { it.isGone }
    if (gone.isNotEmpty()) wide("gone") {
        FixCard(
            title = pluralStringResource(R.plurals.store_stopped, gone.size, gone.size),
            body = stringResource(R.string.store_stopped_body, gone.joinToString { it.manifest.name }),
            action = stringResource(if (gone.size == 1) R.string.store_clear_one else R.string.store_clear_all),
            attention = false,
            onAction = { viewModel.removeAll(gone) }
        )
    }
    wide("order") {
        Column {
            Heading(stringResource(R.string.sheet_your_lineup))
            if (sources.size > 1) Text(
                stringResource(R.string.store_drag),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp)
            )
        }
    }
    itemsIndexed(sources, key = { _, source -> source.key }, span = { _, _ -> GridItemSpan(maxLineSpan) }) { index, source ->
        val carried = drag.key == source.key
        val fade = ExpressiveMotion.finiteEffectsSpec()
        val glide = ExpressiveMotion.finiteSpatialSpec()
        val still = ExpressiveMotion.reducedMotion()
        Box(
            Modifier
                .zIndex(if (carried) 1f else 0f)
                .then(if (still) Modifier else Modifier.animateItem(fadeInSpec = fade, placementSpec = if (carried) null else glide, fadeOutSpec = fade))
                .padding(top = if (index > 0) ListItemDefaults.SegmentedGap else 0.dp)
        ) {
            SourceRow(
                extension = source,
                index = index,
                count = sources.size,
                onOpen = { onOpen(source) },
                onEnabledChange = { viewModel.setEnabled(source, it) },
                onMove = { viewModel.moveSource(source, it) }
            )
        }
    }
}

internal fun LazyGridScope.skeleton() = items(4, key = { "waiting-$it" }, span = { GridItemSpan(maxLineSpan) }) {
    SkeletonBox(Modifier.fillMaxWidth().padding(bottom = 10.dp).height(112.dp), RoundedCornerShape(28.dp))
}
