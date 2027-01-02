@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.downloads

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.local.entity.DownloadEntity
import `in`.iambhvsh.haze.data.subtitles.SavedSubtitleRepository
import `in`.iambhvsh.haze.presentation.components.ArtworkTheme
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import `in`.iambhvsh.haze.presentation.player.components.touch.PageHeading
import `in`.iambhvsh.haze.presentation.player.components.touch.PageNote
import `in`.iambhvsh.haze.presentation.settings.components.PickerSheet

private const val SHOWN_FIRST = 4

@Composable
fun DownloadSubtitlesSheet(
    download: DownloadEntity,
    viewModel: DownloadSubtitlesViewModel,
    onDismiss: () -> Unit
) = ArtworkTheme(download.posterPath) {
    LaunchedEffect(download.downloadId) { viewModel.open(download) }
    val state by viewModel.uiState.collectAsState()
    var pickingLanguage by remember { mutableStateOf(false) }
    var showingAll by remember { mutableStateOf(emptySet<String?>()) }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let(viewModel::importFile) }
    val fade = ExpressiveMotion.finiteEffectsSpec()
    val grow = ExpressiveMotion.finiteSizeSpec()

    ModalBottomSheet(
        onDismissRequest = {
            viewModel.close()
            onDismiss()
        },
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
        )
    ) {
        LazyColumn(
            modifier = Modifier.weight(1f, fill = false),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
        ) {
            item(key = "header") {
                Column(Modifier.padding(start = 8.dp, end = 8.dp, bottom = 8.dp)) {
                    Text(
                        stringResource(R.string.player_subtitles),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        if (download.mediaType == "movie") download.displayTitle
                        else "${download.displayTitle} · ${stringResource(R.string.episode_in_words, download.season, download.episode)}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            item(key = "saved-title") { PageHeading(stringResource(R.string.down_saved_here)) }
            itemsIndexed(state.saved, key = { _, item -> "saved:${item.id}" }) { index, saved ->
                SavedRow(saved, first = index == 0, onDelete = { viewModel.delete(saved) }, Modifier.animateItem())
            }
            item(key = "import") {
                AddFileRow(nothingSaved = state.saved.isEmpty(), busy = state.isImporting, onClick = { importLauncher.launch(arrayOf("*/*")) })
            }
            state.message?.let { message ->
                item(key = "message") {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp).semantics { liveRegion = LiveRegionMode.Polite }
                    ) { Text(message, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) }
                }
            }

            item(key = "online-title") { PageHeading(stringResource(R.string.down_get_more), Modifier.padding(top = 12.dp)) }
            item(key = "filters") {
                Filters(state, onLanguage = viewModel::setLanguageFilter, onHideHearingImpaired = viewModel::setHideHearingImpaired, onOtherLanguage = { pickingLanguage = true })
            }

            val groups = state.groupedOnline
            val language = state.languageFilter
            val searching = state.isSearching || state.isCheckingSource || (language != null && language in state.searchingLanguages)
            if (groups.isEmpty() && searching) item(key = "searching") { Searching(stringResource(R.string.down_looking)) }
            else if (groups.isEmpty()) item(key = "online-empty") {
                PageNote(
                    title = stringResource(R.string.down_none_title),
                    body = when {
                        language != null -> stringResource(R.string.sub_no_lang_found_title, SavedSubtitleRepository.languageName(language))
                        state.online.isEmpty() -> stringResource(R.string.dl_nothing_found_offline)
                        else -> stringResource(R.string.search_hidden_by_filters)
                    },
                    action = stringResource(R.string.action_search_again),
                    onAction = { if (language != null) viewModel.searchLanguage(language) else viewModel.retrySearch() }
                )
            }
            groups.forEach { (code, subtitles) ->
                val all = code in showingAll || subtitles.size <= SHOWN_FIRST + 1
                val shown = if (all) subtitles else subtitles.take(SHOWN_FIRST)
                item(key = "group:$code") {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 8.dp, top = 8.dp).heightIn(min = 56.dp)) {
                        Text(languageName(code), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f).semantics { heading() })
                        if (code != null && code in state.searchingLanguages) LoadingIndicator(Modifier.size(48.dp))
                        else if (code != null) TextButton(
                            onClick = { showingAll = showingAll + code; viewModel.searchLanguage(code) },
                            shapes = ButtonDefaults.shapes(),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text(stringResource(R.string.down_look_for_more), fontWeight = FontWeight.Bold) }
                    }
                }
                itemsIndexed(shown, key = { _, item -> "online:${item.id}:${item.url}" }) { index, subtitle ->
                    OnlineRow(
                        subtitle = subtitle,
                        language = languageName(code),
                        index = index,
                        count = shown.size,
                        isSaved = subtitle.id in state.savedOriginIds,
                        isSaving = subtitle.id in state.saving,
                        isSelected = subtitle.id in state.selected,
                        onToggle = { viewModel.toggle(subtitle) },
                        modifier = Modifier.animateItem()
                    )
                }
                if (!all) item(key = "more:$code") {
                    MoreButton(stringResource(R.string.down_show_all, subtitles.size)) { showingAll = showingAll + code }
                }
            }
            if (searching && groups.isNotEmpty() && (language == null || language !in state.searchingLanguages)) item(key = "searching-more") {
                Searching(stringResource(R.string.down_still_looking))
            }
        }

        AnimatedVisibility(
            visible = state.selected.isNotEmpty(),
            enter = expandVertically(grow) + fadeIn(fade),
            exit = shrinkVertically(grow) + fadeOut(fade)
        ) {
            var count by remember { mutableIntStateOf(state.selected.size) }
            if (state.selected.isNotEmpty()) count = state.selected.size
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                FilledTonalButton(onClick = viewModel::clearSelection, shapes = ButtonDefaults.shapes(), modifier = Modifier.heightIn(min = 60.dp)) {
                    Text(stringResource(R.string.action_clear), fontWeight = FontWeight.Bold)
                }
                Button(onClick = viewModel::saveSelected, shapes = ButtonDefaults.shapes(), modifier = Modifier.weight(1f).heightIn(min = 60.dp)) {
                    Text(
                        if (count == 1) stringResource(R.string.down_save_one) else stringResource(R.string.down_save_many, count),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
        Spacer(Modifier.navigationBarsPadding())
    }

    if (pickingLanguage) {
        val languages = remember {
            SavedSubtitleRepository.COMMON_LANGUAGES.map { it to SavedSubtitleRepository.languageName(it) }.sortedBy { it.second }
        }
        PickerSheet<String?>(
            title = stringResource(R.string.down_which_language),
            options = languages,
            current = state.languageFilter,
            onSelect = { pickingLanguage = false; if (it != null) viewModel.searchLanguage(it) },
            onDismiss = { pickingLanguage = false }
        )
    }
}
