package `in`.iambhvsh.haze.presentation.components

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Window width class from `AppNavigation`; use `BoxWithConstraints` for pane splits. */
val LocalWindowWidthClass = staticCompositionLocalOf { WindowWidthSizeClass.Compact }

val isCompactWidth: Boolean
    @Composable @ReadOnlyComposable
    get() = LocalWindowWidthClass.current == WindowWidthSizeClass.Compact

@Composable
@ReadOnlyComposable
fun <T> byWidth(compact: T, medium: T, expanded: T = medium): T = when (LocalWindowWidthClass.current) {
    WindowWidthSizeClass.Compact -> compact
    WindowWidthSizeClass.Medium -> medium
    else -> expanded
}

/** Larger on compact widths to clear both the bottom toolbar and mini player. */
val bottomContentPadding: Dp
    @Composable @ReadOnlyComposable
    get() = if (isCompactWidth) 200.dp else 120.dp

/** Centers scrolling list content within [maxContentWidth] by passing a side gutter to [content]. */
@Composable
fun CenteredListBox(
    modifier: Modifier = Modifier,
    maxContentWidth: Dp = 840.dp,
    minGutter: Dp = 0.dp,
    content: @Composable (gutter: Dp) -> Unit
) {
    BoxWithConstraints(modifier = modifier) {
        content(((maxWidth - maxContentWidth) / 2).coerceAtLeast(minGutter))
    }
}
