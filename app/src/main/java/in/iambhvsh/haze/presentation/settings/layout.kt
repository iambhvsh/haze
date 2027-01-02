package `in`.iambhvsh.haze.presentation.settings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.domain.model.Profile
import `in`.iambhvsh.haze.ui.theme.AppMotion

private val TwoPaneMinWidth = 600.dp
private val ShortWindowHeight = 480.dp
private val ListPaneMinWidth = 280.dp
private val ListPaneMaxWidth = 380.dp

/**
 * Settings as a parent page of categories and a page for each. In a narrow window a category
 * replaces the list and Back returns to it; once there is room for both (most phones in
 * landscape, tablets) the list stays at the start and the chosen category fills the rest.
 */
@Composable
internal fun SettingsLayout(
    categories: List<SettingsCategory>,
    profile: Profile?,
    onOpenProfiles: () -> Unit,
    snackbarHostState: SnackbarHostState,
    onBackClick: () -> Unit
) {
    var selectedKey by rememberSaveable { mutableStateOf<String?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    var pendingJump by rememberSaveable { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()
    val focusManager = LocalFocusManager.current

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val twoPane = maxWidth >= TwoPaneMinWidth
        val short = maxHeight < ShortWindowHeight
        val listPaneWidth = (maxWidth * 0.36f).coerceIn(ListPaneMinWidth, ListPaneMaxWidth)
        val selected = categories.firstOrNull { it.key == selectedKey }
        val shown = selected ?: categories.firstOrNull()?.takeIf { twoPane }

        BackHandler(enabled = query.isNotEmpty()) { query = "" }
        BackHandler(enabled = query.isEmpty() && !twoPane && selected != null) { selectedKey = null }

        val openCategory: (String) -> Unit = { key -> selectedKey = key }
        val pickResult: (String) -> Unit = { entryKey ->
            focusManager.clearFocus()
            categories.firstOrNull { category -> category.entries.any { it.key == entryKey } }?.let {
                selectedKey = it.key
                pendingJump = entryKey
            }
            query = ""
        }

        if (twoPane) {
            Row(Modifier.fillMaxSize()) {
                CategoryListPane(
                    categories = categories, profile = profile, onOpenProfiles = onOpenProfiles,
                    tiles = false, selectedKey = shown?.key, query = query, onQueryChange = { query = it },
                    listState = listState, snackbarHostState = null, onBackClick = onBackClick,
                    onOpen = openCategory, onPickResult = pickResult, short = short, showVersion = false,
                    edges = WindowInsetsSides.Start,
                    modifier = Modifier.width(listPaneWidth).fillMaxHeight()
                )
                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    shown?.let { category ->
                        key(category.key) {
                            CategoryPane(
                                category = category, showBack = false, snackbarHostState = snackbarHostState,
                                pendingJump = pendingJump, onJumpHandled = { pendingJump = null },
                                onBackClick = {}, short = short, edges = WindowInsetsSides.End
                            )
                        }
                    }
                }
            }
        } else {
            val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
            AnimatedContent(
                targetState = selected?.key,
                transitionSpec = {
                    val forward = targetState != null
                    AppMotion.pageTransform(forward = forward != rtl)
                },
                label = "settings-pages"
            ) { key ->
                val category = categories.firstOrNull { it.key == key }
                if (category == null) {
                    CategoryListPane(
                        categories = categories, profile = profile, onOpenProfiles = onOpenProfiles,
                        tiles = true, selectedKey = null, query = query, onQueryChange = { query = it },
                        listState = listState, snackbarHostState = snackbarHostState, onBackClick = onBackClick,
                        onOpen = openCategory, onPickResult = pickResult, short = short, showVersion = !short,
                        edges = WindowInsetsSides.Horizontal, modifier = Modifier.fillMaxSize()
                    )
                } else {
                    CategoryPane(
                        category = category, showBack = true, snackbarHostState = snackbarHostState,
                        pendingJump = pendingJump, onJumpHandled = { pendingJump = null },
                        onBackClick = { selectedKey = null }, short = short, edges = WindowInsetsSides.Horizontal
                    )
                }
            }
        }
    }
}

/** What a pane's content keeps clear of: the bottom, and the window edges the pane touches. */
@Composable
internal fun paneInsets(edges: WindowInsetsSides): WindowInsets =
    WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + edges)
