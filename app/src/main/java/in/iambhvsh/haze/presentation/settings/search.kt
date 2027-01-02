package `in`.iambhvsh.haze.presentation.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.presentation.components.LibraryEmptyState
import `in`.iambhvsh.haze.presentation.settings.components.RowIcon

/** [text] with every occurrence of [query]'s words picked out, for search results. */
@Composable
internal fun highlighted(text: String, query: String): AnnotatedString {
    val ranges = SettingsSearch.highlights(text, query)
    if (ranges.isEmpty()) return AnnotatedString(text)
    val style = SpanStyle(
        background = MaterialTheme.colorScheme.tertiaryContainer,
        color = MaterialTheme.colorScheme.onTertiaryContainer,
        fontWeight = FontWeight.Bold
    )
    return buildAnnotatedString {
        var cursor = 0
        for (range in ranges) {
            append(text.substring(cursor, range.first))
            withStyle(style) { append(text.substring(range.first, range.last + 1)) }
            cursor = range.last + 1
        }
        append(text.substring(cursor))
    }
}

@Composable
internal fun SettingsSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    TextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier.fillMaxWidth(),
        placeholder = { Text(stringResource(R.string.st_search_hint)) },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        trailingIcon = if (query.isNotEmpty()) {
            {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.cd_clear_search))
                }
            }
        } else {
            null
        },
        singleLine = true,
        shape = CircleShape,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent
        ),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSearch() })
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SearchResults(
    query: String,
    categories: List<SettingsCategory>,
    contentPadding: PaddingValues,
    onPick: (String) -> Unit
) {
    val byKey = remember(categories) {
        categories.flatMap { category -> category.entries.map { it to category } }.associateBy { it.first.key }
    }
    val results = remember(query, categories) {
        val candidates = byKey.values.map { (entry, category) ->
            SettingsSearch.Candidate(
                key = entry.key,
                title = entry.title,
                summary = entry.summary,
                section = category.title,
                terms = entry.terms + listOfNotNull(entry.value)
            )
        }
        SettingsSearch.search(candidates, query).mapNotNull { byKey[it.key] }
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
    ) {
        item(key = "count") {
            // Read out as the results change, so a screen reader hears how many there are.
            Text(
                text = if (results.isEmpty()) {
                    stringResource(R.string.st_search_none, query.trim())
                } else {
                    pluralStringResource(R.plurals.st_search_results, results.size, results.size)
                },
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(start = 16.dp, end = 16.dp, bottom = 8.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite }
            )
        }
        if (results.isEmpty()) {
            item(key = "empty") {
                LibraryEmptyState(
                    icon = Icons.Default.SearchOff,
                    title = stringResource(R.string.nothing_found_title),
                    body = stringResource(R.string.st_search_none_hint)
                )
            }
        }
        itemsIndexed(results, key = { _, (entry, _) -> entry.key }) { index, (entry, category) ->
            val where = listOfNotNull(category.title, entry.summary).joinToString(" · ")
            SegmentedListItem(
                onClick = { onPick(entry.key) },
                shapes = ListItemDefaults.segmentedShapes(index = index, count = results.size),
                colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceBright),
                leadingContent = { RowIcon(entry.icon) },
                supportingContent = { Text(highlighted(where, query), maxLines = 3) },
                trailingContent = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        entry.value?.let {
                            Text(
                                text = it,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(end = 4.dp)
                            )
                        }
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            ) {
                Text(highlighted(entry.title, query), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
