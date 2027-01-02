package `in`.iambhvsh.haze.presentation.tv

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.tv.material3.Icon
import androidx.tv.material3.ListItem
import androidx.tv.material3.Text
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.presentation.profiles.ProfilesViewModel
import `in`.iambhvsh.haze.presentation.settings.SettingsViewModel

internal enum class SettingsCategory(@StringRes val label: Int, val icon: ImageVector) {
    PLAYBACK(R.string.st_playback, Icons.Default.PlayCircle),
    MOBILE_DATA(R.string.st_data_mobile, Icons.Default.SignalCellularAlt),
    DOWNLOADS(R.string.dl_title, Icons.Default.Download),
    SUBTITLES(R.string.player_subtitles, Icons.Default.ClosedCaption),
    NETWORK(R.string.tv_st_network, Icons.Default.Public),
    STORAGE(R.string.tv_st_storage, Icons.Default.Storage),
    NOTIFICATIONS(R.string.st_group_notifications, Icons.Default.Notifications),
    PROFILES(R.string.st_profiles, Icons.Default.People),
    SOURCES(R.string.st_group_sources, Icons.Default.Extension)
}

internal class ChoiceOption(val label: String, val selected: Boolean, val onSelect: () -> Unit)

internal sealed interface SettingRow {
    val key: String
    val title: String
    val subtitle: String?

    class Toggle(
        override val key: String,
        override val title: String,
        override val subtitle: String?,
        val checked: Boolean,
        val onChange: (Boolean) -> Unit
    ) : SettingRow

    /** [multi] keeps the pane open so several options can be toggled. */
    class Choice(
        override val key: String,
        override val title: String,
        override val subtitle: String?,
        val value: String,
        val options: List<ChoiceOption>,
        val multi: Boolean = false
    ) : SettingRow

    class Action(
        override val key: String,
        override val title: String,
        override val subtitle: String?,
        val trailing: String? = null,
        val opensPage: Boolean = false,
        val onClick: () -> Unit
    ) : SettingRow
}

/** Two-pane TV settings; dialog/keyboard/file-picker settings stay on phone. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun TvSettingsScreen(
    onOpenExtensions: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
    profilesViewModel: ProfilesViewModel = hiltViewModel()
) {
    var category by remember { mutableStateOf(SettingsCategory.PLAYBACK) }
    var openChoice by remember { mutableStateOf<String?>(null) }
    var refocusRow by remember { mutableStateOf<String?>(null) }
    var detailHasFocus by remember { mutableStateOf(false) }

    val categoryRequesters = remember { SettingsCategory.entries.associateWith { FocusRequester() } }
    val rowRequesters = remember { mutableMapOf<String, FocusRequester>() }
    fun rowRequester(key: String) = rowRequesters.getOrPut(key) { FocusRequester() }
    val firstOptionRequester = remember { FocusRequester() }

    val rows = settingRows(category, viewModel, profilesViewModel, onOpenExtensions)
    val choice = rows.firstOrNull { it.key == openChoice } as? SettingRow.Choice

    LaunchedEffect(Unit) { runCatching { categoryRequesters.getValue(category).requestFocus() } }
    LaunchedEffect(openChoice) {
        if (openChoice != null) runCatching { firstOptionRequester.requestFocus() }
    }
    LaunchedEffect(refocusRow) {
        val key = refocusRow ?: return@LaunchedEffect
        runCatching { rowRequester(key).requestFocus() }
        refocusRow = null
    }

    fun closeChoice() {
        refocusRow = openChoice
        openChoice = null
    }
    BackHandler(enabled = openChoice != null) { closeChoice() }
    // Back from the right pane returns to the category list before it leaves Settings.
    BackHandler(enabled = openChoice == null && detailHasFocus) {
        runCatching { categoryRequesters.getValue(category).requestFocus() }
    }

    Row(
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            Modifier
                .width(TvLayout.ContentStart + 260.dp)
                .fillMaxHeight()
                .padding(start = TvLayout.ContentStart, end = 16.dp, top = 36.dp)
        ) {
            androidx.compose.material3.Text(
                text = stringResource(R.string.st_title),
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier
                    .padding(bottom = 16.dp)
                    .semantics { heading() }
            )
            LazyColumn(
                modifier = Modifier.focusRestorer(categoryRequesters.getValue(category)),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                contentPadding = PaddingValues(bottom = 32.dp)
            ) {
                items(SettingsCategory.entries) { entry ->
                    ListItem(
                        selected = entry == category,
                        onClick = { runCatching { rows.firstOrNull()?.let { rowRequester(it.key).requestFocus() } } },
                        headlineContent = {
                            Text(stringResource(entry.label), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        },
                        leadingContent = { Icon(entry.icon, contentDescription = null, modifier = Modifier.size(20.dp)) },
                        modifier = Modifier
                            .focusRequester(categoryRequesters.getValue(entry))
                            .onFocusChanged {
                                if (it.isFocused && category != entry) {
                                    category = entry
                                    openChoice = null
                                }
                            }
                    )
                }
            }
        }

        Box(
            Modifier
                .weight(1f)
                .fillMaxHeight()
                .background(
                    MaterialTheme.colorScheme.surfaceContainerLow,
                    RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp)
                )
                .onFocusChanged { detailHasFocus = it.hasFocus }
                .padding(start = 32.dp, end = TvLayout.ContentEnd, top = 36.dp)
        ) {
            if (choice != null) {
                ChoicePane(choice = choice, firstRequester = firstOptionRequester, onPicked = { closeChoice() })
            } else {
                Column {
                    androidx.compose.material3.Text(
                        text = stringResource(category.label),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .padding(bottom = 16.dp)
                            .semantics { heading() }
                    )
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        contentPadding = PaddingValues(bottom = 32.dp)
                    ) {
                        items(rows, key = { it.key }) { row ->
                            SettingListItem(
                                row = row,
                                modifier = Modifier.focusRequester(rowRequester(row.key)),
                                onOpenChoice = { openChoice = row.key }
                            )
                        }
                    }
                }
            }
        }
    }
}
