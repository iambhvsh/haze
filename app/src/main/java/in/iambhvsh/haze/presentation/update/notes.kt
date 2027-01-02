@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.update

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.remote.GithubReleaseDto
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion

internal fun LazyListScope.notes(notes: ReleaseNotes, release: GithubReleaseDto?, newer: Boolean) {
    if (release == null || (notes.intro.isEmpty() && notes.chapters.isEmpty())) return
    item(key = "notes-title") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 28.dp, bottom = 12.dp)) {
            Text(
                if (newer) stringResource(R.string.st_whats_new) else stringResource(R.string.up_whats_in, release.tagName.numbers()),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Black,
                modifier = Modifier.padding(start = 4.dp).semantics { heading() }
            )
            notes.cover?.takeIf { it.startsWith("https://") }?.let {
                AsyncImage(model = it, contentDescription = null, contentScale = ContentScale.FillWidth, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)))
            }
            notes.intro.forEach { NoteText(it, MaterialTheme.typography.bodyLarge) }
        }
    }
    notes.chapters.filter { it.isHighlights }.forEach { chapter ->
        items(chapter.lines, key = { "highlight-${chapter.title}-${it.name}-${it.text.hashCode()}" }) { Highlight(it) }
    }
    val rest = notes.chapters.filterNot { it.isHighlights }
    itemsIndexed(rest, key = { index, chapter -> "chapter-$index-${chapter.title}" }) { index, chapter ->
        Box(Modifier.padding(top = if (index == 0) 12.dp else ListItemDefaults.SegmentedGap)) { Chapter(chapter, index, rest.size) }
    }
}

@Composable
private fun Highlight(line: NoteLine) {
    Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
            Text(line.name.orEmpty(), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
            Text(inline(line.text), style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
private fun Chapter(chapter: NoteChapter, index: Int, count: Int) {
    var open by rememberSaveable { mutableStateOf(count == 1) }
    val turn by animateFloatAsState(if (open) 180f else 0f, ExpressiveMotion.spatialSpec(), label = "Fold")
    val state = stringResource(if (open) R.string.cd_expanded else R.string.cd_collapsed)
    val fade = ExpressiveMotion.finiteEffectsSpec()
    val grow = ExpressiveMotion.finiteSizeSpec()
    Surface(shape = ListItemDefaults.segmentedShapes(index = index, count = count).shape, color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        Column {
            Surface(onClick = { open = !open }, color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.semantics { stateDescription = state }) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = 72.dp).padding(horizontal = 20.dp, vertical = 12.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(chapter.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                        Text(
                            pluralStringResource(R.plurals.up_changes, chapter.lines.size, chapter.lines.size),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, modifier = Modifier.rotate(turn))
                }
            }
            AnimatedVisibility(open, enter = fadeIn(fade) + expandVertically(grow), exit = fadeOut(fade) + shrinkVertically(grow)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 20.dp)) {
                    chapter.lines.forEach { NoteText(it, MaterialTheme.typography.bodyLarge) }
                }
            }
        }
    }
}

@Composable
private fun NoteText(line: NoteLine, style: TextStyle) {
    val words = buildAnnotatedString {
        if (line.name != null) withStyle(SpanStyle(fontWeight = FontWeight.Black)) { append(line.name + ". ") }
        append(inline(line.text))
    }
    if (line.isPoint) Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.padding(top = 9.dp).size(7.dp).clip(CircleShape).drawPoint(MaterialTheme.colorScheme.primary))
        Text(words, style = style)
    } else Text(words, style = style, modifier = Modifier.padding(horizontal = 4.dp))
}

private fun Modifier.drawPoint(color: Color) = drawBehind { drawCircle(color) }

@Composable
private fun inline(text: String): AnnotatedString {
    val codeBackground = MaterialTheme.colorScheme.surfaceContainerHighest
    return buildAnnotatedString {
        var cursor = 0
        Regex("""\*\*(.+?)\*\*|`(.+?)`|\[(.+?)]\((.+?)\)""").findAll(text).forEach { match ->
            append(text.substring(cursor, match.range.first))
            val (bold, code, link) = Triple(match.groups[1]?.value, match.groups[2]?.value, match.groups[3]?.value)
            when {
                bold != null -> withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(bold) }
                code != null -> withStyle(SpanStyle(background = codeBackground, fontFamily = FontFamily.Monospace)) { append(code) }
                link != null -> withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(link) }
            }
            cursor = match.range.last + 1
        }
        append(text.substring(cursor))
    }
}
