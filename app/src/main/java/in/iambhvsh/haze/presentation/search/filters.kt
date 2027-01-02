@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.search

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.presentation.components.squish
import java.util.Locale

/** How the results are sorted and narrowed down, with one more button for each filter in use. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ResultTools(
    sort: SortOption,
    filters: ResultFilters,
    onSort: (SortOption) -> Unit,
    onOpenFilters: () -> Unit,
    onFilters: (ResultFilters) -> Unit,
    modifier: Modifier = Modifier
) {
    // They wrap instead of scrolling, so none is ever cut in half.
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SortMenu(sort, onSort)
        ToolButton(
            label = if (filters.activeCount > 0) stringResource(R.string.search_filters_count, filters.activeCount) else stringResource(R.string.search_filters),
            icon = Icons.Default.Tune,
            active = filters.activeCount > 0,
            onClick = onOpenFilters
        )
        if (filters.year != YearRange.ANY) {
            RemoveFilter(filters.year.labelRes?.let { stringResource(it) } ?: filters.year.label, stringResource(R.string.filter_type_year)) {
                onFilters(filters.copy(year = YearRange.ANY))
            }
        }
        if (filters.minRating != MinRating.ANY) {
            RemoveFilter(stringResource(R.string.search_rated_filter, filters.minRating.label), stringResource(R.string.filter_type_rating)) {
                onFilters(filters.copy(minRating = MinRating.ANY))
            }
        }
        filters.language?.let { code ->
            RemoveFilter(languageName(code), stringResource(R.string.filter_type_language)) { onFilters(filters.copy(language = null)) }
        }
    }
}

@Composable
private fun ToolButton(
    label: String,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    active: Boolean = false,
    trailing: ImageVector? = null,
    trailingLabel: String? = null
) {
    val interaction = remember { MutableInteractionSource() }
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = CircleShape,
        color = if (active) scheme.secondaryContainer else scheme.surfaceContainerHigh,
        contentColor = if (active) scheme.onSecondaryContainer else scheme.onSurface,
        modifier = Modifier.squish(interaction)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .heightIn(min = 44.dp)
                .padding(start = if (icon != null) 14.dp else 18.dp, end = if (trailing != null) 12.dp else 18.dp)
        ) {
            if (icon != null) Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            if (trailing != null) Icon(trailing, contentDescription = trailingLabel, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun RemoveFilter(label: String, what: String, onRemove: () -> Unit) = ToolButton(
    label = label,
    onClick = onRemove,
    active = true,
    trailing = Icons.Default.Close,
    trailingLabel = stringResource(R.string.cd_remove_filter, what)
)

internal fun languageName(code: String): String {
    val display = Locale.forLanguageTag(code).getDisplayLanguage(Locale.getDefault())
    if (display.isNotBlank() && !display.equals(code, ignoreCase = true)) return display
    return FILTER_LANGUAGES.firstOrNull { it.first == code }?.second ?: code.uppercase()
}

@Composable
private fun SortMenu(selected: SortOption, onSelect: (SortOption) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        ToolButton(
            label = stringResource(selected.labelRes),
            icon = Icons.AutoMirrored.Filled.Sort,
            trailing = Icons.Default.ArrowDropDown,
            onClick = { open = true }
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            SortOption.entries.forEach { option ->
                DropdownMenuItem(
                    text = { Text(stringResource(option.labelRes)) },
                    trailingIcon = if (option == selected) {
                        { Icon(Icons.Default.Check, contentDescription = stringResource(R.string.cd_selected)) }
                    } else {
                        null
                    },
                    onClick = {
                        open = false
                        onSelect(option)
                    }
                )
            }
        }
    }
}
