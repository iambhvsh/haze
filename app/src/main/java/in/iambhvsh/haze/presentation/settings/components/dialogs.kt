package `in`.iambhvsh.haze.presentation.settings.components

import `in`.iambhvsh.haze.presentation.settings.components.PickerSheet

import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.SdCard
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.downloads.DownloadStorage
import `in`.iambhvsh.haze.data.settings.PlayerPreferences
import `in`.iambhvsh.haze.data.subtitles.SavedSubtitleRepository
import java.util.Locale

internal fun languageName(code: String): String =
    Locale.forLanguageTag(code).getDisplayName(Locale.getDefault())
        .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
        .ifBlank { code }

/** Null lets each video decide; [allowOff] adds an explicit "Off" option for subtitles. */
@Composable
internal fun LanguagePickerSheet(
    title: String,
    current: String?,
    allowOff: Boolean,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    val auto = stringResource(R.string.st_lang_auto)
    val off = stringResource(R.string.misc_off)
    val codes = remember(current) {
        val common = SavedSubtitleRepository.COMMON_LANGUAGES
        val extra = listOfNotNull(current?.takeIf { it != PlayerPreferences.SUBTITLES_OFF && it !in common })
        common + extra
    }
    val options: List<Pair<String?, String>> = buildList {
        add(null to auto)
        if (allowOff) add(PlayerPreferences.SUBTITLES_OFF to off)
        codes.forEach { add(it to languageName(it)) }
    }
    PickerSheet(title, options, current, onSelect, onDismiss)
}

/** Moves downloads between volumes with progress and restarts the app; non-dismissible while moving. */
@Composable
internal fun StorageLocationDialog(
    volumes: List<DownloadStorage.Volume>,
    currentRoot: String,
    downloadsBytes: Long,
    moveProgress: Float?,
    onMove: (DownloadStorage.Volume) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var picked by remember { mutableStateOf(volumes.firstOrNull { it.root.absolutePath == currentRoot }) }
    val moving = moveProgress != null
    AlertDialog(
        onDismissRequest = { if (!moving) onDismiss() },
        title = { Text(stringResource(if (moving) R.string.st_storage_moving else R.string.st_storage_location)) },
        text = {
            if (moving) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    LinearProgressIndicator(progress = { moveProgress }, modifier = Modifier.fillMaxWidth())
                    Text(
                        stringResource(R.string.st_storage_moving_body, (moveProgress * 100).toInt()),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                Column(Modifier.selectableGroup()) {
                    volumes.forEachIndexed { index, volume ->
                        Box(Modifier.padding(top = if (index == 0) 0.dp else ListItemDefaults.SegmentedGap)) {
                            RadioRow(
                                index = index,
                                count = volumes.size,
                                icon = if (volume.removable) Icons.Default.SdCard else Icons.Default.Smartphone,
                                title = stringResource(if (volume.removable) R.string.st_storage_sd else R.string.st_storage_internal),
                                supporting = stringResource(
                                    R.string.st_storage_free,
                                    Formatter.formatShortFileSize(context, volume.freeBytes),
                                    Formatter.formatShortFileSize(context, volume.totalBytes)
                                ),
                                selected = picked == volume,
                                onClick = { picked = volume }
                            )
                        }
                    }
                    if (volumes.none { it.removable }) {
                        Text(
                            stringResource(R.string.st_storage_none),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 12.dp)
                        )
                    }
                    val target = picked
                    if (target != null && target.root.absolutePath != currentRoot) {
                        Text(
                            stringResource(
                                R.string.st_storage_move_body,
                                Formatter.formatShortFileSize(context, downloadsBytes)
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(top = 16.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            val target = picked
            if (!moving) {
                TextButton(
                    onClick = { target?.let(onMove) },
                    enabled = target != null && target.root.absolutePath != currentRoot
                ) { Text(stringResource(R.string.st_storage_move)) }
            }
        },
        dismissButton = {
            if (!moving) TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}

private data class Library(val name: String, val author: String, val license: String?, val url: String)

private val LIBRARIES = listOf(
    Library("Jetpack Compose and Material 3", "Google", "Apache License 2.0", "https://developer.android.com/jetpack/compose"),
    Library("AndroidX (Activity, Core, Lifecycle, Navigation, Room)", "Google", "Apache License 2.0", "https://github.com/androidx/androidx"),
    Library("Media3 and ExoPlayer", "Google", "Apache License 2.0", "https://github.com/androidx/media"),
    Library("Anime4K (the Anime4K Restore and Denoise looks)", "bloc97", "MIT License", "https://github.com/bloc97/Anime4K"),
    Library("Compose for TV", "Google", "Apache License 2.0", "https://developer.android.com/jetpack/androidx/releases/tv"),
    Library("Material Components for Android", "Google", "Apache License 2.0", "https://github.com/material-components/material-components-android"),
    Library("Dagger and Hilt", "Google", "Apache License 2.0", "https://github.com/google/dagger"),
    Library("Kotlin", "JetBrains", "Apache License 2.0", "https://github.com/JetBrains/kotlin"),
    Library("kotlinx.coroutines", "JetBrains", "Apache License 2.0", "https://github.com/Kotlin/kotlinx.coroutines"),
    Library("kotlinx.serialization", "JetBrains", "Apache License 2.0", "https://github.com/Kotlin/kotlinx.serialization"),
    Library("OkHttp", "Square", "Apache License 2.0", "https://github.com/square/okhttp"),
    Library("Retrofit", "Square", "Apache License 2.0", "https://github.com/square/retrofit"),
    Library("Coil", "Coil Contributors", "Apache License 2.0", "https://github.com/coil-kt/coil"),
    Library("Material Motion for Compose", "fornewid", "Apache License 2.0", "https://github.com/fornewid/material-motion-compose"),
    Library("SmoothMotion", "Ivor", null, "https://github.com/Ivorisnoob/smoothmotion-android")
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun LicensesSheet(onDismiss: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden, enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded))) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp)
        ) {
            item(key = "title") {
                Text(
                    stringResource(R.string.st_licenses),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 8.dp, bottom = 8.dp).semantics { heading() }
                )
                Text(
                    stringResource(R.string.st_license_app),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 8.dp, end = 8.dp, bottom = 16.dp)
                )
            }
            itemsIndexed(LIBRARIES, key = { _, library -> library.name }) { index, library ->
                Box(Modifier.padding(top = if (index == 0) 0.dp else ListItemDefaults.SegmentedGap)) {
                    SegmentedListItem(
                        onClick = { runCatching { uriHandler.openUri(library.url) } },
                        shapes = ListItemDefaults.segmentedShapes(index = index, count = LIBRARIES.size),
                        colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                        supportingContent = {
                            Text(listOfNotNull(library.author, library.license ?: stringResource(R.string.st_license_see_project)).joinToString(" · "))
                        },
                        trailingContent = {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    ) {
                        Text(library.name, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            item(key = "tmdb") {
                Column {
                    Spacer(Modifier.height(16.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        stringResource(R.string.st_license_tmdb),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }
        }
    }
}
