package `in`.iambhvsh.haze.presentation.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.BuildConfig
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.domain.model.Profile
import `in`.iambhvsh.haze.ui.theme.groupedPageColor
import `in`.iambhvsh.haze.presentation.settings.components.ProfileCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CategoryListPane(
    categories: List<SettingsCategory>,
    profile: Profile?,
    onOpenProfiles: () -> Unit,
    /** Tiles where this is the whole page; rows where it is the list beside one. */
    tiles: Boolean,
    selectedKey: String?,
    query: String,
    onQueryChange: (String) -> Unit,
    listState: LazyListState,
    snackbarHostState: SnackbarHostState?,
    onBackClick: () -> Unit,
    onOpen: (String) -> Unit,
    onPickResult: (String) -> Unit,
    short: Boolean,
    showVersion: Boolean,
    edges: WindowInsetsSides,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    val title = stringResource(R.string.st_title)
    Scaffold(
        modifier = modifier.semantics { paneTitle = title },
        containerColor = groupedPageColor(),
        contentWindowInsets = paneInsets(edges),
        snackbarHost = { snackbarHostState?.let { SnackbarHost(it) } }
    ) { innerPadding ->
        val layoutDirection = LocalLayoutDirection.current
        val listPadding = PaddingValues(
            start = innerPadding.calculateStartPadding(layoutDirection) + 16.dp,
            end = innerPadding.calculateEndPadding(layoutDirection) + 16.dp,
            bottom = innerPadding.calculateBottomPadding() + 112.dp
        )
        Box(
            modifier = Modifier.fillMaxSize().padding(top = innerPadding.calculateTopPadding()),
            contentAlignment = Alignment.TopCenter
        ) {
            val clusters = categories.groupBy { it.cluster }.toSortedMap()
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
                contentPadding = listPadding
            ) {
                item(key = "header") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(start = 4.dp, end = 4.dp, top = if (short) 8.dp else 24.dp, bottom = 20.dp)
                    ) {
                        Text(
                            text = title,
                            style = if (short) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.displayMedium,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.semantics { heading() }
                        )
                        if (showVersion) {
                            Text(
                                text = "Tune how Haze looks and plays",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }
                item(key = "search") {
                    SettingsSearchField(
                        query = query,
                        onQueryChange = onQueryChange,
                        onSearch = { focusManager.clearFocus() },
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                }
                if (query.isNotBlank()) {
                    item(key = "search-results") {
                        Box(Modifier.fillMaxWidth().heightIn(min = 320.dp)) {
                            SearchResults(
                                query = query,
                                categories = categories,
                                contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
                                onPick = onPickResult
                            )
                        }
                    }
                } else {
                    if (profile != null) {
                        item(key = "profile") {
                            ProfileCard(profile, onOpenProfiles)
                            Spacer(Modifier.height(12.dp))
                        }
                    }
                    clusters.entries.forEachIndexed { clusterIndex, (number, cluster) ->
                        if (clusterIndex > 0) item(key = "spacer:$number") { Spacer(Modifier.height(14.dp)) }
                        itemsIndexed(cluster, key = { _, category -> category.key }) { index, category ->
                            Box(Modifier.padding(top = if (index > 0) 2.dp else 0.dp)) {
                                ShelfCategoryRow(
                                    category = category,
                                    index = index,
                                    count = cluster.size,
                                    selected = !tiles && category.key == selectedKey,
                                    onClick = { onOpen(category.key) }
                                )
                            }
                        }
                    }
                    item(key = "version") {
                        Text(
                            text = stringResource(R.string.up_version_build, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(top = 24.dp)
                        )
                    }
                }
            }
        }
    }
}
