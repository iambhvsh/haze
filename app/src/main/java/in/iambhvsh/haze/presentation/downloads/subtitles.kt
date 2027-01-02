@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.downloads

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.remote.model.SubtitleDto
import `in`.iambhvsh.haze.data.subtitles.SavedSubtitle
import `in`.iambhvsh.haze.data.subtitles.SavedSubtitleRepository
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion

@Composable
internal fun languageName(code: String?): String =
    code?.let { SavedSubtitleRepository.languageName(it) } ?: stringResource(R.string.sub_other_languages)

@Composable
internal fun Searching(words: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(16.dp).semantics { liveRegion = LiveRegionMode.Polite }) {
        LoadingIndicator(Modifier.size(56.dp))
        Text(words, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
internal fun MoreButton(text: String, onClick: () -> Unit) {
    FilledTonalButton(onClick = onClick, shapes = ButtonDefaults.shapes(), modifier = Modifier.fillMaxWidth().padding(top = 6.dp).heightIn(min = 48.dp)) {
        Text(text, fontWeight = FontWeight.Bold)
    }
}

@Composable
internal fun Filters(state: DownloadSubtitlesUiState, onLanguage: (String?) -> Unit, onHideHearingImpaired: (Boolean) -> Unit, onOtherLanguage: () -> Unit) {
    val chosen = state.languageFilter
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 4.dp)) {
        item(key = "all") { Pill(stringResource(R.string.dl_all_languages), chosen == null) { onLanguage(null) } }
        items(if (chosen != null && chosen !in state.languages) buildList { add(chosen); addAll(state.languages) } else state.languages, key = { it }) { language ->
            Pill(SavedSubtitleRepository.languageName(language), chosen == language) { onLanguage(if (chosen == language) null else language) }
        }
        item(key = "other") {
            FilledTonalButton(onClick = onOtherLanguage, shapes = ButtonDefaults.shapes(), modifier = Modifier.heightIn(min = 48.dp)) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                Text(stringResource(R.string.dl_another_language), modifier = Modifier.padding(start = 6.dp))
            }
        }
        item(key = "sdh") { Pill(stringResource(R.string.player_hide_sdh), state.hideHearingImpaired) { onHideHearingImpaired(!state.hideHearingImpaired) } }
    }
}

@Composable
private fun Pill(text: String, on: Boolean, onClick: () -> Unit) {
    ToggleButton(
        checked = on,
        onCheckedChange = { onClick() },
        colors = ToggleButtonDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        modifier = Modifier.heightIn(min = 48.dp)
    ) {
        Text(text, fontWeight = if (on) FontWeight.Black else FontWeight.Medium)
    }
}

@Composable
internal fun SavedRow(saved: SavedSubtitle, first: Boolean, onDelete: () -> Unit, modifier: Modifier = Modifier) {
    val top = if (first) 24.dp else 6.dp
    Surface(
        shape = RoundedCornerShape(top, top, 6.dp, 6.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = 64.dp).padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)) {
            Mark(MarkLook.DONE)
            Column(Modifier.weight(1f).padding(start = 14.dp)) {
                Text(saved.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val detail = listOfNotNull(saved.release, saved.origin).joinToString(" · ")
                if (detail.isNotEmpty()) Text(detail, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            IconButton(onClick = onDelete, shapes = IconButtonDefaults.shapes(), modifier = Modifier.size(48.dp)) {
                Icon(Icons.Default.Close, contentDescription = stringResource(R.string.cd_delete_subtitles, saved.label))
            }
        }
    }
}

@Composable
internal fun AddFileRow(nothingSaved: Boolean, busy: Boolean, onClick: () -> Unit) {
    val top = if (nothingSaved) 24.dp else 6.dp
    Surface(
        onClick = onClick,
        enabled = !busy,
        shape = RoundedCornerShape(top, top, 24.dp, 24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = 64.dp).padding(horizontal = 14.dp, vertical = 10.dp)) {
            Mark(if (busy) MarkLook.BUSY else MarkLook.ADD)
            Column(Modifier.padding(start = 14.dp)) {
                Text(stringResource(R.string.down_add_file), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (nothingSaved) Text(stringResource(R.string.dl_nothing_saved_yet), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
internal fun OnlineRow(
    subtitle: SubtitleDto,
    language: String,
    index: Int,
    count: Int,
    isSaved: Boolean,
    isSaving: Boolean,
    isSelected: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val own = subtitle.id.startsWith("stream_")
    val variant = subtitle.display?.takeIf { !it.equals(language, ignoreCase = true) }
    val from = if (own) stringResource(R.string.down_from_video) else subtitle.source
    val scheme = MaterialTheme.colorScheme
    val corner by animateDpAsState(if (isSelected) 30.dp else 6.dp, ExpressiveMotion.spatialSpec(), label = "Corner")
    val inner = corner.coerceAtLeast(0.dp)
    val top = if (index == 0) maxOf(inner, 24.dp) else inner
    val bottom = if (index == count - 1) maxOf(inner, 24.dp) else inner
    Surface(
        checked = isSelected,
        onCheckedChange = { onToggle() },
        enabled = !isSaved && !isSaving,
        shape = RoundedCornerShape(top, top, bottom, bottom),
        color = if (isSelected) scheme.secondaryContainer else scheme.surfaceContainerHighest,
        contentColor = if (isSelected) scheme.onSecondaryContainer else scheme.onSurface,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = 64.dp).padding(horizontal = 14.dp, vertical = 8.dp)) {
            Mark(when { isSaved -> MarkLook.DONE; isSaving -> MarkLook.BUSY; isSelected -> MarkLook.PICKED; else -> MarkLook.ADD })
            Column(Modifier.weight(1f).padding(start = 14.dp)) {
                Text(variant ?: from ?: language, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    when {
                        isSaved -> stringResource(R.string.down_saved)
                        isSaving -> stringResource(R.string.misc_saving)
                        else -> listOfNotNull(from.takeIf { variant != null }, subtitle.release).joinToString(" · ")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private enum class MarkLook { ADD, PICKED, BUSY, DONE }

@Composable
private fun Mark(look: MarkLook) {
    val scheme = MaterialTheme.colorScheme
    val on = look == MarkLook.PICKED || look == MarkLook.DONE
    if (look == MarkLook.BUSY) LoadingIndicator(Modifier.size(40.dp))
    else Surface(
        shape = if (on) MaterialShapes.Cookie9Sided.toShape() else CircleShape,
        color = if (on) scheme.primary else scheme.secondaryContainer,
        contentColor = if (on) scheme.onPrimary else scheme.onSecondaryContainer
    ) { Icon(if (on) Icons.Default.Check else Icons.Default.Add, contentDescription = null, modifier = Modifier.padding(8.dp).size(24.dp)) }
}
