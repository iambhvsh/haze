package `in`.iambhvsh.haze.presentation.settings

import `in`.iambhvsh.haze.presentation.settings.components.KidsLockSheet
import `in`.iambhvsh.haze.presentation.settings.components.PickerSheet

import android.app.Activity
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.backup.LibraryBackup
import `in`.iambhvsh.haze.data.settings.AccentColor
import `in`.iambhvsh.haze.data.settings.AppLocale
import `in`.iambhvsh.haze.presentation.components.isCompactWidth
import `in`.iambhvsh.haze.presentation.marketplace.SourcesPage
import `in`.iambhvsh.haze.presentation.settings.components.LanguagePickerSheet
import `in`.iambhvsh.haze.presentation.settings.components.LicensesSheet
import `in`.iambhvsh.haze.presentation.settings.components.StorageLocationDialog
import `in`.iambhvsh.haze.presentation.settings.sections.aboutCategory
import `in`.iambhvsh.haze.presentation.settings.sections.downloadsCategory
import `in`.iambhvsh.haze.presentation.settings.sections.fileDate
import `in`.iambhvsh.haze.presentation.settings.sections.homeCategory
import `in`.iambhvsh.haze.presentation.settings.sections.libraryCategory
import `in`.iambhvsh.haze.presentation.settings.sections.networkCategory
import `in`.iambhvsh.haze.presentation.settings.sections.notificationsCategory
import `in`.iambhvsh.haze.presentation.settings.sections.personalizationCategory
import `in`.iambhvsh.haze.presentation.settings.sections.playbackCategory
import `in`.iambhvsh.haze.presentation.settings.sections.playerCategory
import `in`.iambhvsh.haze.presentation.settings.sections.qualityCategory
import `in`.iambhvsh.haze.presentation.settings.sections.sourcesCategory
import `in`.iambhvsh.haze.presentation.settings.sections.storageCategory
import `in`.iambhvsh.haze.presentation.settings.sections.subtitlesCategory

/**
 * Settings: a parent page of categories (Personalization, Playback...), each opening its own page;
 * see [SettingsLayout]. This function owns the state, the pickers and dialogs, and what every
 * category holds.
 */
@Composable
fun SettingsScreen(
    onBackClick: () -> Unit,
    onOpenSources: (SourcesPage) -> Unit,
    onOpenProfiles: () -> Unit = {},
    onOpenUpdates: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val appSettings by viewModel.appSettings.collectAsState()
    val cacheBytes by viewModel.cacheBytes.collectAsState()
    val hiddenTitleCount by viewModel.hiddenTitleCount.collectAsState()
    val crashCount by viewModel.crashCount.collectAsState()
    val isWorking by viewModel.isWorking.collectAsState()
    val dataUsed by viewModel.streamDataGuard.dataUsedBytes.collectAsState()
    val captionStyle by viewModel.captionStyle.collectAsState()
    val subtitleLanguage by viewModel.subtitleLanguage.collectAsState()
    val audioLanguage by viewModel.audioLanguage.collectAsState()
    val hasKidsLock by viewModel.hasKidsLock.collectAsState()
    val profile by viewModel.profile.collectAsState()
    val storage by viewModel.storage.collectAsState()
    val storageMove by viewModel.storageMove.collectAsState()

    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var confirmClearHistory by rememberSaveable { mutableStateOf(false) }
    var pickingSubtitleLanguages by rememberSaveable { mutableStateOf(false) }
    var pickingAppLanguage by rememberSaveable { mutableStateOf(false) }
    var pickingSubtitleLanguage by rememberSaveable { mutableStateOf(false) }
    var pickingAudioLanguage by rememberSaveable { mutableStateOf(false) }
    var editingKidsLock by rememberSaveable { mutableStateOf(false) }
    var pickingStorage by rememberSaveable { mutableStateOf(false) }
    var showingLicenses by rememberSaveable { mutableStateOf(false) }
    var pickingAccentColor by remember { mutableStateOf(false) }

    val exportBackup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(LibraryBackup.MIME_TYPE)) { it?.let(viewModel::exportBackup) }
    val restoreBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(viewModel::restoreBackup) }
    val exportDiagnostics = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { it?.let(viewModel::exportDiagnostics) }

    LaunchedEffect(Unit) { viewModel.refreshStorage() }
    LaunchedEffect(Unit) { viewModel.messages.collect { snackbarHostState.showSnackbar(it) } }

    if (pickingSubtitleLanguage) {
        LanguagePickerSheet(
            title = stringResource(R.string.st_preferred_subtitles),
            current = subtitleLanguage,
            allowOff = true,
            onSelect = { viewModel.setSubtitleLanguage(it); pickingSubtitleLanguage = false },
            onDismiss = { pickingSubtitleLanguage = false }
        )
    }
    if (pickingAudioLanguage) {
        LanguagePickerSheet(
            title = stringResource(R.string.st_preferred_audio),
            current = audioLanguage,
            allowOff = false,
            onSelect = { viewModel.setAudioLanguage(it); pickingAudioLanguage = false },
            onDismiss = { pickingAudioLanguage = false }
        )
    }
    if (editingKidsLock) {
        KidsLockSheet(
            hasLock = hasKidsLock,
            avatar = profile?.avatar,
            onSet = { viewModel.setKidsLock(it); editingKidsLock = false },
            onRemove = { viewModel.clearKidsLock(); editingKidsLock = false },
            onDismiss = { editingKidsLock = false }
        )
    }
    val storageState = storage
    if ((pickingStorage || storageMove != null) && storageState != null) {
        StorageLocationDialog(
            volumes = storageState.volumes,
            currentRoot = storageState.currentRoot,
            downloadsBytes = storageState.downloadsBytes,
            moveProgress = storageMove,
            onMove = viewModel::moveDownloads,
            onDismiss = { pickingStorage = false }
        )
    }
    if (showingLicenses) LicensesSheet(onDismiss = { showingLicenses = false })
    if (pickingAppLanguage) {
        PickerSheet(
            title = stringResource(R.string.st_language),
            options = listOf<Pair<String?, String>>(null to stringResource(R.string.st_language_system)) +
                AppLocale.supportedTags.map { it to AppLocale.autonym(it) },
            current = appSettings.appLanguage,
            onSelect = { tag ->
                pickingAppLanguage = false
                viewModel.setAppLanguage(tag)
                (context as? Activity)?.let { AppLocale.setLanguage(it, tag) }
            },
            onDismiss = { pickingAppLanguage = false }
        )
    }
    if (pickingSubtitleLanguages) {
        SubtitleLanguagesSheet(
            selected = appSettings.subtitleDownloadLanguages,
            fromSites = appSettings.subtitleDownloadFromSites,
            onLanguagesChange = viewModel::setSubtitleDownloadLanguages,
            onFromSitesChange = viewModel::setSubtitleDownloadFromSites,
            onDismiss = { pickingSubtitleLanguages = false }
        )
    }
    if (confirmClearHistory) {
        AlertDialog(
            onDismissRequest = { confirmClearHistory = false },
            icon = { Icon(Icons.Default.History, contentDescription = null) },
            title = { Text(stringResource(R.string.st_clear_history_confirm)) },
            text = { Text(stringResource(R.string.st_clear_history_body)) },
            confirmButton = {
                TextButton(onClick = { confirmClearHistory = false; viewModel.clearWatchHistory() }) {
                    Text(stringResource(R.string.action_clear))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearHistory = false }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }
    if (pickingAccentColor) {
        AlertDialog(
            onDismissRequest = { pickingAccentColor = false },
            title = { Text("Accent color") },
            text = {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    AccentColor.entries.forEach { preset ->
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color(preset.argb))
                                .clickable { viewModel.setAccentColor(preset); pickingAccentColor = false }
                        ) {
                            if (preset == appSettings.accentColor) {
                                Icon(Icons.Default.Check, contentDescription = preset.label, tint = Color.White)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { pickingAccentColor = false }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }

    val entry = EntryFactory(on = stringResource(R.string.misc_on), off = stringResource(R.string.misc_off))
    val dynamicAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val navBarAvailable = isCompactWidth

    val categories = listOf(
        personalizationCategory(appSettings, dynamicAvailable, navBarAvailable, entry, viewModel, { pickingAccentColor = true }, { pickingAppLanguage = true }),
        homeCategory(appSettings, entry, viewModel),
        playbackCategory(appSettings, entry, viewModel),
        subtitlesCategory(subtitleLanguage, audioLanguage, captionStyle, entry, { pickingSubtitleLanguage = true }, { pickingAudioLanguage = true }, viewModel::setCaptionStyle),
        playerCategory(appSettings, entry, viewModel),
        qualityCategory(appSettings, dataUsed, entry, viewModel),
        downloadsCategory(appSettings, storage, storageMove != null, entry, viewModel, { viewModel.refreshStorage(); pickingStorage = true }, { pickingSubtitleLanguages = true }),
        sourcesCategory(state, appSettings, entry, viewModel, onOpenSources),
        networkCategory(appSettings, entry, viewModel),
        notificationsCategory(appSettings, entry, viewModel),
        libraryCategory(
            appSettings, hasKidsLock, hiddenTitleCount, isWorking, entry, viewModel, onOpenProfiles,
            onEditKidsLock = { editingKidsLock = true },
            onExportBackup = { exportBackup.launch("openstream-backup-${fileDate()}.json") },
            onRestoreBackup = { restoreBackup.launch(arrayOf(LibraryBackup.MIME_TYPE, "text/plain", "application/octet-stream")) },
            onConfirmClearHistory = { confirmClearHistory = true }
        ),
        storageCategory(appSettings, cacheBytes, entry, viewModel),
        aboutCategory(crashCount, isWorking, entry, viewModel, onOpenUpdates, { showingLicenses = true }, { exportDiagnostics.launch("openstream-diagnostics-${fileDate(withTime = true)}.txt") })
    )

    SettingsLayout(
        categories = categories,
        profile = profile,
        onOpenProfiles = onOpenProfiles,
        snackbarHostState = snackbarHostState,
        onBackClick = onBackClick
    )
}
