@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.domain.model.BrowseGenre
import `in`.iambhvsh.haze.presentation.components.ConnectedChoiceGroup
import `in`.iambhvsh.haze.presentation.components.isCompactWidth
import `in`.iambhvsh.haze.ui.theme.ExpressiveShapes

@Composable
internal fun SearchHeader(
    query: String,
    genre: BrowseGenre?,
    focusRequester: FocusRequester,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
    onSubmit: () -> Unit
) {
    Column(modifier = Modifier.statusBarsPadding().padding(top = 24.dp)) {
        Text(
            text = stringResource(R.string.search_title),
            style = MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.Black,
            modifier = Modifier
                .padding(start = 4.dp, bottom = 16.dp)
                .semantics { heading() }
        )
        TextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text(stringResource(R.string.search_field_hint)) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty() || genre != null) {
                    IconButton(onClick = onClear) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.cd_clear_search))
                    }
                }
            },
            singleLine = true,
            textStyle = MaterialTheme.typography.titleMedium,
            shape = CircleShape,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .focusRequester(focusRequester)
        )
    }
}

@Composable
internal fun SearchControls(
    state: SearchUiState,
    startGenre: BrowseGenre?,
    onClear: () -> Unit,
    onFilterSelected: (SearchFilter) -> Unit,
    onSortSelected: (SortOption) -> Unit,
    onOpenFilters: () -> Unit,
    onFiltersChange: (ResultFilters) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        state.genre?.takeIf { startGenre == null }?.let { genre ->
            InputChip(
                selected = true,
                onClick = onClear,
                label = { Text(stringResource(genre.labelRes)) },
                trailingIcon = { Icon(Icons.Default.Close, contentDescription = stringResource(R.string.cd_stop_genre, stringResource(genre.labelRes)), modifier = Modifier.size(18.dp)) },
                shape = ExpressiveShapes.small
            )
        }
        val kinds: @Composable (Modifier) -> Unit = { space ->
            ConnectedChoiceGroup(
                options = if (state.genre?.isAnime == true) SearchFilter.entries - SearchFilter.ANIME else SearchFilter.entries,
                selected = state.filter,
                label = { stringResource(it.labelRes) },
                onSelect = onFilterSelected,
                modifier = space
            )
        }
        val tools: @Composable (Modifier) -> Unit = { space ->
            ResultTools(
                sort = state.sort,
                filters = state.filters,
                onSort = onSortSelected,
                onOpenFilters = onOpenFilters,
                onFilters = onFiltersChange,
                modifier = space
            )
        }
        if (isCompactWidth) {
            kinds(Modifier)
            tools(Modifier)
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                kinds(Modifier.weight(1f).widthIn(max = 440.dp))
                tools(Modifier.weight(1f))
            }
        }
    }
}
