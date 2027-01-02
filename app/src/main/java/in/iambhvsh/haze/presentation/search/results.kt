@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.search

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FilterAltOff
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.remote.model.AnimeDto
import `in`.iambhvsh.haze.presentation.components.LibraryEmptyState
import `in`.iambhvsh.haze.presentation.components.PosterCard
import `in`.iambhvsh.haze.presentation.components.SkeletonBox

internal fun LazyGridScope.searchResults(
    state: SearchUiState,
    results: List<AnimeDto>,
    guess: SearchGuess?,
    onRetry: () -> Unit,
    onResetFilters: () -> Unit,
    onAcceptGuess: (String) -> Unit,
    onOpen: (AnimeDto) -> Unit,
    onOpenFound: (AnimeDto) -> Unit
) {
    when {
        state.isLoading -> skeletonCards()

        state.error != null -> item(key = "error", span = FullWidth) {
            LibraryEmptyState(
                icon = Icons.Default.SearchOff,
                title = stringResource(R.string.search_error_title),
                body = stringResource(R.string.search_error_body),
                action = { Button(onClick = onRetry, shapes = ButtonDefaults.shapes()) { Text(stringResource(R.string.action_try_again)) } }
            )
        }

        results.isEmpty() && state.results.isNotEmpty() && state.filters.activeCount > 0 && !state.isLoadingMore -> item(key = "no-filtered-results", span = FullWidth) {
            LibraryEmptyState(
                icon = Icons.Default.FilterAltOff,
                title = stringResource(R.string.search_filters_hide_title),
                body = stringResource(R.string.search_filters_hide_body),
                action = { Button(onClick = onResetFilters, shapes = ButtonDefaults.shapes()) { Text(stringResource(R.string.search_clear_filters)) } }
            )
        }

        // Still typing, or still looking for what it may have been.
        state.results.isEmpty() && state.query.trim().length >= 2 && (state.answered != state.query.trim() || guess == null) -> skeletonCards()

        state.results.isEmpty() && guess != null && guess.titles.isNotEmpty() -> {
            item(key = "guess", span = FullWidth) { GuessHeader(guess, onAcceptGuess) }
            items(guess.titles, key = { "guess:${it.mediaType}:${it.id}" }) { item -> ResultCard(item, onClick = { onOpenFound(item) }) }
        }

        results.isEmpty() && state.query.trim().length >= 2 -> {
            item(key = "no-results", span = FullWidth) {
                LibraryEmptyState(
                    icon = Icons.Default.TravelExplore,
                    title = stringResource(R.string.search_none_title, state.query.trim()),
                    body = if (state.filter != SearchFilter.ALL) {
                        stringResource(R.string.search_none_filter_body)
                    } else {
                        stringResource(R.string.search_none_body)
                    }
                )
            }
            if (state.trending.isNotEmpty()) item(key = "trending", span = FullWidth) { TrendingRow(state.trending, onOpen) }
        }

        else -> {
            itemsIndexed(results, key = { _, item -> "result:${item.mediaType}:${item.id}" }) { _, item ->
                ResultCard(item, onClick = { onOpenFound(item) }, modifier = Modifier.animateItem())
            }
            if (state.isLoadingMore) {
                item(key = "loading-more", span = FullWidth) {
                    Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) { LoadingIndicator() }
                }
            }
        }
    }
}

/** Nothing was found, but something close to it was. */
@Composable
internal fun GuessHeader(guess: SearchGuess, onAccept: (String) -> Unit) {
    Column(Modifier.padding(start = 4.dp, end = 4.dp, top = 12.dp)) {
        Text(
            stringResource(R.string.search_none_title, guess.query),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            stringResource(R.string.search_guess_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp)
        )
        if (guess.sure != null) {
            Button(
                onClick = { onAccept(guess.sure.name) },
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier.padding(top = 16.dp).heightIn(min = 56.dp)
            ) {
                Text(stringResource(R.string.search_did_you_mean, guess.sure.name), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        SectionLabel(stringResource(R.string.search_maybe), Modifier.padding(top = 8.dp))
    }
}

internal fun LazyGridScope.skeletonCards() = items(12, key = { "skeleton:$it" }) {
    Column {
        SkeletonBox(modifier = Modifier.fillMaxWidth().aspectRatio(0.68f), shape = RoundedCornerShape(22.dp))
        SkeletonBox(modifier = Modifier.padding(top = 10.dp, start = 6.dp).fillMaxWidth(0.8f).height(12.dp), shape = CircleShape)
    }
}

@Composable
internal fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.ExtraBold,
        modifier = modifier.padding(start = 4.dp, top = 16.dp, bottom = 12.dp).semantics { heading() }
    )
}

@Composable
internal fun ResultCard(item: AnimeDto, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier) {
        PosterCard(
            mediaType = if (item.isMovie) "movie" else "tv", id = item.id, title = item.name,
            posterPath = item.posterPath, backdropPath = item.backdropPath, row = "results",
            onOpen = onClick, modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = listOfNotNull(
                stringResource(if (item.isMovie) R.string.details_movie else R.string.kind_series),
                item.date.take(4).takeIf { it.length == 4 }
            ).joinToString("  ·  "),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}
