package `in`.iambhvsh.haze.presentation.settings

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import `in`.iambhvsh.haze.presentation.components.ExpressiveBackButton
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import `in`.iambhvsh.haze.presentation.components.LocalRowDrag
import `in`.iambhvsh.haze.presentation.components.RowDrag
import `in`.iambhvsh.haze.ui.theme.groupedPageColor
import `in`.iambhvsh.haze.presentation.settings.components.LocalRowTint
import `in`.iambhvsh.haze.presentation.settings.components.SettingsFooter
import `in`.iambhvsh.haze.presentation.settings.components.SettingsGroupLabel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SettingsTopBar(
    title: String,
    subtitle: String?,
    short: Boolean,
    edges: WindowInsetsSides,
    scrollBehavior: TopAppBarScrollBehavior,
    navigationIcon: @Composable () -> Unit,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val colors = TopAppBarDefaults.topAppBarColors(
        containerColor = groupedPageColor(),
        scrolledContainerColor = groupedPageColor()
    )
    val insets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + edges)
    if (short) {
        TopAppBar(title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) }, navigationIcon = navigationIcon, actions = actions, windowInsets = insets, colors = colors, scrollBehavior = scrollBehavior)
    } else {
        LargeFlexibleTopAppBar(title = { Text(title, maxLines = 2, overflow = TextOverflow.Ellipsis) }, subtitle = subtitle?.let { { Text(it) } }, navigationIcon = navigationIcon, actions = actions, windowInsets = insets, colors = colors, scrollBehavior = scrollBehavior)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun settingsScrollBehavior(short: Boolean): TopAppBarScrollBehavior =
    if (short) TopAppBarDefaults.pinnedScrollBehavior() else TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

/** One category's settings, in their groups. Scrolls to and pulses [pendingJump] when it is here. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun CategoryPane(
    category: SettingsCategory,
    showBack: Boolean,
    snackbarHostState: SnackbarHostState,
    pendingJump: String?,
    onJumpHandled: () -> Unit,
    onBackClick: () -> Unit,
    short: Boolean,
    edges: WindowInsetsSides
) {
    val scrollBehavior = settingsScrollBehavior(short)
    val listState = rememberLazyListState()
    val items = category.items()
    val focusRequesters = remember { mutableMapOf<String, FocusRequester>() }
    var pulsingKey by remember { mutableStateOf<String?>(null) }
    val pulse = remember { Animatable(0f) }
    val density = LocalDensity.current
    val drag = remember { RowDrag { listState.requestScrollToItem(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset) } }
    val still = ExpressiveMotion.reducedMotion()
    val fade = ExpressiveMotion.finiteEffectsSpec()
    val glide = ExpressiveMotion.finiteSpatialSpec()

    LaunchedEffect(pendingJump) {
        val key = pendingJump ?: return@LaunchedEffect
        val index = items.indexOfFirst { it is CategoryItem.Row && it.entry.key == key }
        if (index < 0) return@LaunchedEffect
        try {
            withFrameNanos { }
            listState.animateScrollToItem(index, scrollOffset = -with(density) { 72.dp.roundToPx() })
            withFrameNanos { }
            runCatching { focusRequesters[key]?.requestFocus() }
            pulsingKey = key
            pulse.snapTo(0f)
            repeat(2) {
                pulse.animateTo(1f, tween(durationMillis = 260))
                pulse.animateTo(0f, tween(durationMillis = 520))
            }
        } finally {
            pulsingKey = null
            onJumpHandled()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection).semantics { paneTitle = category.title },
        containerColor = groupedPageColor(),
        contentWindowInsets = paneInsets(edges),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            SettingsTopBar(
                title = category.title, subtitle = null, short = short, edges = edges, scrollBehavior = scrollBehavior,
                navigationIcon = { if (showBack) ExpressiveBackButton(onClick = onBackClick, modifier = Modifier.padding(start = 8.dp)) },
                actions = { if (category.busy) LoadingIndicator(modifier = Modifier.padding(end = 16.dp).size(24.dp)) }
            )
        }
    ) { innerPadding ->
        val layoutDirection = LocalLayoutDirection.current
        Box(
            Modifier.fillMaxSize().padding(start = innerPadding.calculateStartPadding(layoutDirection), end = innerPadding.calculateEndPadding(layoutDirection)),
            contentAlignment = Alignment.TopCenter
        ) {
            CompositionLocalProvider(LocalRowTint provides category.tint(), LocalRowDrag provides drag) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = innerPadding.calculateTopPadding() + 8.dp, bottom = innerPadding.calculateBottomPadding() + 112.dp)
                ) {
                    items.forEachIndexed { position, item ->
                        item(key = item.key, contentType = item::class) {
                            when (item) {
                                is CategoryItem.GroupLabel -> SettingsGroupLabel(title = item.title, modifier = Modifier.padding(top = if (position == 0) 0.dp else 24.dp))
                                is CategoryItem.Row -> {
                                    val requester = remember(item.entry.key) { focusRequesters.getOrPut(item.entry.key) { FocusRequester() } }
                                    val top = when {
                                        item.index > 0 -> ListItemDefaults.SegmentedGap
                                        position == 0 || items[position - 1] is CategoryItem.GroupLabel -> 0.dp
                                        else -> 24.dp
                                    }
                                    val carried = drag.key == item.entry.key
                                    Box(
                                        Modifier
                                            .zIndex(if (carried) 1f else 0f)
                                            .then(if (still) Modifier else Modifier.animateItem(fadeInSpec = fade, placementSpec = if (carried) null else glide, fadeOutSpec = fade))
                                            .padding(top = top)
                                    ) {
                                        item.entry.row(item.index, item.count, Modifier.focusRequester(requester), if (pulsingKey == item.entry.key) pulse.value else 0f)
                                    }
                                }
                                is CategoryItem.Footer -> SettingsFooter(item.text)
                            }
                        }
                    }
                }
            }
        }
    }
}
