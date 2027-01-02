@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.downloads

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.local.entity.LocalMediaEntity
import `in`.iambhvsh.haze.presentation.components.ConnectedChoiceGroup
import `in`.iambhvsh.haze.presentation.components.ExpressiveBackButton
import `in`.iambhvsh.haze.presentation.components.LibraryEmptyState
import `in`.iambhvsh.haze.presentation.components.bottomContentPadding

@Composable
internal fun MyVideosPage(
    state: DownloadsUiState,
    header: @Composable () -> Unit,
    onAdd: () -> Unit,
    onPlay: (LocalMediaEntity) -> Unit,
    onRemove: (LocalMediaEntity) -> Unit,
    onQueryChange: (String) -> Unit,
    onSortChange: (LocalMediaSortOrder) -> Unit
) {
    val searching = state.searchQuery.isNotBlank()
    val none = state.localFiles.isEmpty()
    LazyVerticalGrid(
        columns = GridCells.Adaptive(156.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = bottomContentPadding),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        wholeRow("header") { header() }
        if (searching || !none) wholeRow("tools") { MyVideosTools(state.searchQuery, state.sortOrder, onQueryChange, onSortChange) }
        when {
            none && searching -> wholeRow("no-match") {
                LibraryEmptyState(
                    icon = Icons.Default.SearchOff,
                    title = stringResource(R.string.down_no_match_title),
                    body = stringResource(R.string.down_no_match_body, state.searchQuery)
                )
            }
            none && !state.isImporting && !state.isLoading -> wholeRow("empty") {
                LibraryEmptyState(
                    icon = Icons.Default.VideoLibrary,
                    title = stringResource(R.string.files_none_title),
                    body = stringResource(R.string.files_none_body)
                ) {
                    Button(onClick = onAdd, shapes = ButtonDefaults.shapes(), modifier = Modifier.heightIn(min = 56.dp)) {
                        Text(stringResource(R.string.files_add), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                    }
                }
            }
            else -> {
                if (!searching) item(key = "add") { AddVideosTile(state.isImporting, onAdd, Modifier.animateItem()) }
                items(state.localFiles, key = { "local:${it.id}" }) { media ->
                    MyVideoCard(media, onClick = { onPlay(media) }, onRemove = { onRemove(media) }, Modifier.animateItem())
                }
            }
        }
    }
}

internal fun LazyGridScope.wholeRow(key: String, content: @Composable () -> Unit) =
    item(key = key, span = { GridItemSpan(maxLineSpan) }) { content() }

@Composable
internal fun DownloadsHeader(state: DownloadsUiState, onBackClick: () -> Unit, onTabSelect: (DownloadTab) -> Unit) {
    val downloads = state.selectedTab == DownloadTab.DOWNLOADS
    val count = if (downloads) state.completedCount else state.localFiles.size
    Column(Modifier.statusBarsPadding().padding(top = 16.dp, bottom = 12.dp)) {
        ExpressiveBackButton(onClick = onBackClick)
        Text(
            stringResource(if (downloads) R.string.downloads_tab_app else R.string.downloads_tab_phone),
            style = MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.Black,
            modifier = Modifier.padding(top = 20.dp).semantics { heading() }
        )
        if (count > 0) Text(
            if (count == 1) stringResource(R.string.dl_video_one) else stringResource(R.string.dl_videos_on_device, count),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        ConnectedChoiceGroup(
            options = DownloadTab.entries,
            selected = state.selectedTab,
            label = { stringResource(if (it == DownloadTab.DOWNLOADS) R.string.downloads_tab_app else R.string.downloads_tab_phone) },
            onSelect = onTabSelect,
            modifier = Modifier.padding(top = 16.dp)
        )
    }
}

@Composable
internal fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Black,
        modifier = Modifier.padding(start = 4.dp, top = 16.dp, bottom = 4.dp).semantics { heading() }
    )
}

/** Asked before anything leaves the device. */
@Composable
internal fun ConfirmDialog(title: String, body: String, action: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Black) },
        text = { Text(body, style = MaterialTheme.typography.bodyLarge) },
        confirmButton = {
            Button(
                onClick = {
                    onDismiss()
                    onConfirm()
                },
                shapes = ButtonDefaults.shapes(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = MaterialTheme.colorScheme.onError)
            ) { Text(action, fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, shapes = ButtonDefaults.shapes()) { Text(stringResource(R.string.action_keep), fontWeight = FontWeight.Bold) }
        }
    )
}
