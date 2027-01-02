@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.marketplace

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.domain.model.ExtensionRepo
import `in`.iambhvsh.haze.presentation.components.ConnectedChoiceGroup
import `in`.iambhvsh.haze.presentation.components.ExpressiveBackButton
import `in`.iambhvsh.haze.presentation.components.LocalRowDrag
import `in`.iambhvsh.haze.presentation.components.RowDrag
import kotlinx.coroutines.launch

/** The parts of the Sources screen, and where a link into it can land. */
enum class SourcesPage(@StringRes val labelRes: Int) {
    MINE(R.string.store_page_mine),
    FIND(R.string.store_page_find),
    COLLECTIONS(R.string.sources_tab_collections)
}

private val PAGE_MAX_WIDTH = 760.dp
private val TWO_COLUMN_WIDTH = 640.dp

/**
 * Where the app finds things to play: the sources in use and the order they are asked in, more to
 * add, and the collections they come from.
 *
 * @param startPage where to open; null picks yours, or the store while there are none.
 */
@Composable
fun MarketplaceScreen(
    onBackClick: () -> Unit,
    startPage: SourcesPage? = null,
    viewModel: MarketplaceViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val loaded = state.catalog.extensions.isNotEmpty()
    var picked by rememberSaveable { mutableStateOf(startPage) }
    val page = picked ?: if (loaded && state.installed.isEmpty()) SourcesPage.FIND else SourcesPage.MINE
    var openKey by rememberSaveable { mutableStateOf<String?>(null) }
    var removing by remember { mutableStateOf<ExtensionRepo?>(null) }
    val snackbar = remember { SnackbarHostState() }

    val scope = rememberCoroutineScope()
    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        // Shown from outside this effect, which starts over as soon as the message is taken.
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(message)
        }
        viewModel.consumeMessage()
    }
    BackHandler(enabled = page == SourcesPage.FIND && state.query.isNotEmpty()) { viewModel.setQuery("") }

    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(Modifier.imePadding()) {
            val gutter = ((maxWidth - PAGE_MAX_WIDTH) / 2).coerceAtLeast(16.dp)
            val columns = if (page == SourcesPage.FIND && maxWidth >= TWO_COLUMN_WIDTH) 2 else 1
            val grid = rememberLazyGridState()
            val drag = remember { RowDrag { grid.requestScrollToItem(grid.firstVisibleItemIndex, grid.firstVisibleItemScrollOffset) } }
            CompositionLocalProvider(LocalRowDrag provides drag) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    state = grid,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(start = gutter, end = gutter, bottom = 96.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    wide("header") {
                        SourcesHeader(page, state.catalog.isSyncing, onBackClick, onRefresh = viewModel::refresh, onPick = { picked = it })
                    }
                    when (page) {
                        SourcesPage.MINE -> mine(state, viewModel, drag, onOpen = { openKey = it.key }, onFind = { picked = SourcesPage.FIND })
                        SourcesPage.FIND -> find(state, viewModel, onOpen = { openKey = it.key }, onCollections = { picked = SourcesPage.COLLECTIONS })
                        SourcesPage.COLLECTIONS -> collections(state, viewModel, onRemove = { removing = it })
                    }
                }
            }
            SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 8.dp))
        }
    }

    state.catalog.extensions.firstOrNull { it.key == openKey }?.let { source ->
        SourceSheet(
            extension = source,
            collection = state.catalog.repos.firstOrNull { it.id == source.manifest.repoId }?.name ?: stringResource(R.string.st_unknown_repo),
            onDismiss = { openKey = null },
            onAdd = { viewModel.install(source); openKey = null },
            onRemove = { viewModel.uninstall(source); openKey = null },
            onUpdate = { viewModel.update(source) },
            onEnabledChange = { viewModel.setEnabled(source, it) }
        )
    }
    removing?.let { repo ->
        val yours = state.installed.count { it.manifest.repoId == repo.id }
        AlertDialog(
            onDismissRequest = { removing = null },
            title = { Text(stringResource(R.string.store_remove_title, repo.name)) },
            text = { Text(if (yours == 0) stringResource(R.string.store_remove_none) else pluralStringResource(R.plurals.store_remove_body, yours, yours)) },
            confirmButton = {
                Button(onClick = { viewModel.removeRepo(repo.id); removing = null }, shapes = ButtonDefaults.shapes()) { Text(stringResource(R.string.action_remove)) }
            },
            dismissButton = { TextButton(onClick = { removing = null }, shapes = ButtonDefaults.shapes()) { Text(stringResource(R.string.action_cancel)) } }
        )
    }
}

/** An item across the whole page, with room under it. */
internal fun LazyGridScope.wide(key: String, content: @Composable LazyGridItemScope.() -> Unit) =
    item(key = key, span = { GridItemSpan(maxLineSpan) }) { Box(Modifier.padding(bottom = 12.dp)) { this@item.content() } }

@Composable
private fun SourcesHeader(page: SourcesPage, busy: Boolean, onBack: () -> Unit, onRefresh: () -> Unit, onPick: (SourcesPage) -> Unit) {
    val labels = SourcesPage.entries.associateWith { stringResource(it.labelRes) }
    Column(Modifier.statusBarsPadding().padding(top = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ExpressiveBackButton(onClick = onBack)
            Box(Modifier.weight(1f))
            FilledTonalIconButton(onClick = onRefresh, enabled = !busy, shapes = IconButtonDefaults.shapes(), modifier = Modifier.size(48.dp)) {
                if (busy) LoadingIndicator(Modifier.size(28.dp), color = LocalContentColor.current)
                else Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.sources_refresh))
            }
        }
        Text(
            stringResource(R.string.sources_title),
            style = MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.Black,
            modifier = Modifier.padding(top = 20.dp).semantics { heading() }
        )
        Text(
            stringResource(R.string.store_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
        )
        ConnectedChoiceGroup(options = SourcesPage.entries, selected = page, label = { labels.getValue(it) }, onSelect = onPick)
    }
}

@Composable
internal fun Heading(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black, modifier = modifier.padding(start = 4.dp, top = 8.dp).semantics { heading() })
}
