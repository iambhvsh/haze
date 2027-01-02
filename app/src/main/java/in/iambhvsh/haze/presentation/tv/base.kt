package `in`.iambhvsh.haze.presentation.tv

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.settings.SourceSearchMode
import `in`.iambhvsh.haze.domain.model.ExtensionRepo
import `in`.iambhvsh.haze.domain.model.MarketplaceExtension
import `in`.iambhvsh.haze.presentation.marketplace.MarketplaceViewModel
import `in`.iambhvsh.haze.presentation.marketplace.extensionRepoLabel

/**
 * Sources as a list and a detail pane. The list on the left switches between what is installed
 * (in search order, with the search mode above it) and the whole catalog; focusing a source shows
 * it on the right with its actions. Removing asks first in a centred panel. Repositories are a third
 * list; adding one opens a panel so the on-screen keyboard only comes up when it was asked for.
 * Searching needs typed text and stays on the phone.
 */
@Composable
fun TvExtensionsScreen(
    modifier: Modifier = Modifier,
    viewModel: MarketplaceViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val searchMode by viewModel.searchMode.collectAsState()
    var tab by remember { mutableStateOf(TvSourcesTab.INSTALLED) }
    val showInstalled = tab == TvSourcesTab.INSTALLED
    val showRepos = tab == TvSourcesTab.REPOSITORIES
    var selectedRepoId by remember { mutableStateOf<String?>(null) }
    var pendingRepoRemove by remember { mutableStateOf<ExtensionRepo?>(null) }
    var addingRepo by remember { mutableStateOf(false) }
    var selectedKey by remember { mutableStateOf<String?>(null) }
    var pendingRemove by remember { mutableStateOf<MarketplaceExtension?>(null) }
    var detailHasFocus by remember { mutableStateOf(false) }

    val visible = when (tab) {
        TvSourcesTab.INSTALLED -> state.installed
        TvSourcesTab.BROWSE -> state.catalog.extensions
        TvSourcesTab.REPOSITORIES -> emptyList()
    }
    val repos = state.catalog.repos
    val selectedRepo = repos.firstOrNull { it.id == selectedRepoId } ?: repos.firstOrNull()
    val addRepoRow = remember { FocusRequester() }
    val selected = visible.firstOrNull { it.key == selectedKey } ?: visible.firstOrNull()
    val rowRequesters = remember { mutableMapOf<String, FocusRequester>() }
    fun rowRequester(key: String) = rowRequesters.getOrPut(key) { FocusRequester() }
    val firstPill = remember { FocusRequester() }

    LaunchedEffect(tab, visible.isEmpty()) {
        if (showRepos) return@LaunchedEffect
        val first = visible.firstOrNull()
        runCatching { if (first != null) rowRequester(first.key).requestFocus() else firstPill.requestFocus() }
    }
    // The panels and the removed row take the focus with them, so it comes back to the list.
    LaunchedEffect(showRepos, addingRepo, pendingRepoRemove, repos.size) {
        if (showRepos && !addingRepo && pendingRepoRemove == null) runCatching { addRepoRow.requestFocus() }
    }
    BackHandler(enabled = detailHasFocus && pendingRemove == null && selected != null) {
        selected?.let { item -> runCatching { rowRequester(item.key).requestFocus() } }
    }
    BackHandler(enabled = detailHasFocus && showRepos && !addingRepo && pendingRepoRemove == null) {
        runCatching { addRepoRow.requestFocus() }
    }

    Box(
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(Modifier.fillMaxSize()) {
            val counts = "${stringResource(R.string.st_installed)}: ${state.installed.size}  ·  " +
                "${stringResource(R.string.st_enabled)}: ${state.catalog.enabled.size}"
            TvPageHeader(
                title = stringResource(R.string.st_group_sources),
                supporting = state.message?.let { "$counts  ·  $it" } ?: counts,
                actions = {
                    ExtensionsHeaderActions(
                        isSyncing = state.catalog.isSyncing,
                        hasUpdates = state.updatable.isNotEmpty(),
                        onRefresh = viewModel::refresh,
                        onUpdateAll = viewModel::updateAll
                    )
                }
            )

            Row(Modifier.fillMaxSize()) {
                Column(
                    Modifier
                        .padding(start = TvLayout.ContentStart, end = 16.dp)
                        .width(340.dp)
                        .fillMaxHeight()
                ) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        item {
                            TvPill(
                                label = stringResource(R.string.mk_tab_installed) + " (${state.installed.size})",
                                selected = showInstalled,
                                onClick = { tab = TvSourcesTab.INSTALLED },
                                modifier = Modifier.focusRequester(firstPill)
                            )
                        }
                        item {
                            TvPill(
                                label = stringResource(R.string.mk_tab_browse) + " (${state.catalog.extensions.size})",
                                selected = !showInstalled,
                                onClick = { tab = TvSourcesTab.BROWSE }
                            )
                        }
                        item {
                            TvPill(
                                label = stringResource(R.string.mk_tab_repositories) + " (${repos.size})",
                                selected = showRepos,
                                onClick = { tab = TvSourcesTab.REPOSITORIES }
                            )
                        }
                    }
                    if (showInstalled && state.installed.size > 1) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 8.dp)
                        ) {
                            SourceSearchMode.entries.forEach { mode ->
                                item {
                                    TvPill(
                                        label = stringResource(mode.labelRes),
                                        selected = searchMode == mode,
                                        onClick = { viewModel.setSearchMode(mode) }
                                    )
                                }
                            }
                        }
                    }
                    if (showRepos) {
                        ReposList(
                            repos = repos,
                            selectedRepoId = selectedRepo?.id,
                            addRepoRow = addRepoRow,
                            onAddClick = { addingRepo = true },
                            onFocusRepo = { selectedRepoId = it }
                        )
                    } else {
                        ExtensionsList(
                            visible = visible,
                            repos = repos,
                            selectedKey = selected?.key,
                            showInstalled = showInstalled,
                            rowRequester = ::rowRequester,
                            onFocusExtension = { selectedKey = it }
                        )
                    }
                }

                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(
                            MaterialTheme.colorScheme.surfaceContainerLow,
                            RoundedCornerShape(topStart = 28.dp)
                        )
                        .onFocusChanged { detailHasFocus = it.hasFocus }
                        .padding(start = 32.dp, end = TvLayout.ContentEnd, top = 28.dp)
                ) {
                    if (showRepos) {
                        selectedRepo?.let { repo ->
                            RepoDetail(repo = repo, onRemove = { pendingRepoRemove = repo })
                        }
                    } else if (selected != null) {
                        val position = state.installed.indexOfFirst { it.key == selected.key }
                        ExtensionDetail(
                            extension = selected,
                            repoLabel = extensionRepoLabel(repos, selected.manifest.repoId),
                            canMoveUp = showInstalled && position > 0,
                            canMoveDown = showInstalled && position in 0 until state.installed.lastIndex,
                            onInstall = { viewModel.install(selected) },
                            onUpdate = { viewModel.update(selected) },
                            onEnabledChange = { viewModel.setEnabled(selected, it) },
                            onMove = { offset -> viewModel.moveSource(selected, offset) },
                            onRemove = { pendingRemove = selected }
                        )
                    }
                }
            }
        }

        ExtensionsConfirmPanels(
            pendingRemove = pendingRemove,
            pendingRepoRemove = pendingRepoRemove,
            addingRepo = addingRepo,
            onConfirmRemove = { extension ->
                viewModel.uninstall(extension)
                pendingRemove = null
            },
            onCancelRemove = { pendingRemove = null },
            onConfirmRepoRemove = { repo ->
                viewModel.removeRepo(repo.id)
                pendingRepoRemove = null
            },
            onCancelRepoRemove = { pendingRepoRemove = null },
            onAddRepo = { url ->
                viewModel.addRepo(url)
                addingRepo = false
            },
            onCancelAddRepo = { addingRepo = false }
        )
    }
}
