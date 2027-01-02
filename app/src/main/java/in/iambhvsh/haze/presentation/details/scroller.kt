package `in`.iambhvsh.haze.presentation.details

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.remote.model.EpisodeDto
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun EpisodeScroller(
    shown: List<EpisodeDto>,
    next: EpisodeDto?,
    searching: Boolean,
    startKey: String,
    startAt: EpisodeDto?,
    card: @Composable (EpisodeDto) -> Unit
) {
    val nextIndex = shown.indexOfFirst { it.id == next?.id }
    val start = shown.indexOfFirst { it.id == startAt?.id }.coerceAtLeast(0)
    val list = rememberLazyListState(initialFirstVisibleItemIndex = start)
    var placed by rememberSaveable { mutableStateOf(startKey) }
    LaunchedEffect(startKey) {
        if (placed != startKey) list.scrollToItem(start)
        placed = startKey
    }
    val scope = rememberCoroutineScope()
    val long = shown.size > LONG_LIST
    var dragging by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            state = list,
            // The handle has a lane of its own, so it never covers a card's buttons.
            contentPadding = PaddingValues(start = 16.dp, end = if (long) HANDLE_LANE else 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(shown, key = { it.id }) { card(it) }
        }
        if (long) {
            ScrollHandle(list, shown, dragging, onDragging = { dragging = it }, modifier = Modifier.align(Alignment.CenterEnd).padding(top = 12.dp, bottom = 24.dp))
        }
        // Which way the episode to watch next lies, or 0 while it is in view.
        val away by remember(nextIndex) {
            derivedStateOf {
                val visible = list.layoutInfo.visibleItemsInfo
                when {
                    nextIndex < 0 || visible.isEmpty() -> 0
                    nextIndex < visible.first().index -> -1
                    nextIndex > visible.last().index -> 1
                    else -> 0
                }
            }
        }
        AnimatedVisibility(
            visible = away != 0 && !searching && !dragging,
            enter = fadeIn(ExpressiveMotion.finiteEffectsSpec()) + scaleIn(ExpressiveMotion.finiteEffectsSpec(), initialScale = 0.8f),
            exit = fadeOut(ExpressiveMotion.finiteEffectsSpec()) + scaleOut(ExpressiveMotion.finiteEffectsSpec(), targetScale = 0.8f),
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 20.dp)
        ) {
            Button(
                onClick = {
                    scope.launch {
                        // From far off, start close by: flying past hundreds of cards says nothing.
                        val from = list.firstVisibleItemIndex
                        if (from - nextIndex > NEARBY) list.scrollToItem(nextIndex + NEARBY)
                        if (nextIndex - from > NEARBY) list.scrollToItem(nextIndex - NEARBY)
                        list.animateScrollToItem(nextIndex)
                    }
                },
                shapes = ButtonDefaults.shapesFor(56.dp),
                elevation = ButtonDefaults.elevatedButtonElevation(),
                modifier = Modifier.heightIn(min = 56.dp)
            ) {
                Icon(if (away < 0) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward, contentDescription = null)
                Text(
                    stringResource(R.string.episodes_back_to, next?.episodeNumber ?: 1),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
        }
    }
}

/** Episodes from which the drag handle is worth its room. */
private const val LONG_LIST = 30
private const val NEARBY = 8
