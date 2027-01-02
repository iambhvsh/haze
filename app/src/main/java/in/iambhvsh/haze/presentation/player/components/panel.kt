@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.player.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.ui.theme.ExpressiveShapes
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

/**
 * Renders player sheets as a bottom sheet inline, or an in-window side panel in fullscreen/TV
 * so immersive system bars stay hidden and TV remotes keep D-pad focus.
 */
@Composable
fun PlayerPanelHost(
    visible: Boolean,
    isFullscreen: Boolean,
    onDismiss: () -> Unit,
    tvControls: Boolean = false,
    content: @Composable ColumnScope.(listModifier: Modifier, onClose: (() -> Unit)?) -> Unit
) {
    if (isFullscreen || tvControls) {
        val panelFade = ExpressiveMotion.finiteEffectsSpec()
        val panelSlide = ExpressiveMotion.finiteSpatialSpec()
        // Reclaim D-pad focus on open and after page switches remove the focused row.
        val panelFocus = remember { FocusRequester() }
        var panelHasFocus by remember { mutableStateOf(false) }
        LaunchedEffect(visible, panelHasFocus, tvControls) {
            if (!tvControls || !visible || panelHasFocus) return@LaunchedEffect
            repeat(20) {
                delay(50.milliseconds)
                runCatching { panelFocus.requestFocus() }
                if (panelHasFocus) return@LaunchedEffect
            }
        }
        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedVisibility(visible = visible, enter = fadeIn(panelFade), exit = fadeOut(panelFade)) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.45f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onDismiss
                        )
                        .focusable(false)
                )
            }
            AnimatedVisibility(
                visible = visible,
                enter = slideInHorizontally(panelSlide) { it } + fadeIn(panelFade),
                exit = slideOutHorizontally(panelSlide) { it } + fadeOut(panelFade),
                modifier = Modifier.align(Alignment.CenterEnd)
            ) {
                Surface(
                    shape = if (tvControls) ExpressiveShapes.extraLarge.copy(
                        topEnd = CornerSize(0.dp),
                        bottomEnd = CornerSize(0.dp)
                    ) else ExpressiveShapes.extraLarge,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .then(
                            if (tvControls) Modifier
                            else Modifier
                                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.End + WindowInsetsSides.Vertical))
                                .padding(12.dp)
                        )
                        .fillMaxHeight()
                        .width(400.dp)
                        .focusRequester(panelFocus)
                        .onFocusChanged { panelHasFocus = it.hasFocus }
                        .focusGroup()
                ) {
                    Column(
                        modifier = Modifier
                            .windowInsetsPadding(
                                WindowInsets.safeDrawing.only(WindowInsetsSides.End + WindowInsetsSides.Vertical)
                            )
                            .padding(top = 12.dp)
                            .fillMaxHeight()
                    ) {
                        content(Modifier.weight(1f), onDismiss)
                    }
                }
            }
            BackHandler(enabled = visible, onBack = onDismiss)
        }
    } else if (visible) {
        // Phone only; TV always takes the side-panel branch above.
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden, enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)),
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ) {
            Column(modifier = Modifier.navigationBarsPadding()) {
                content(Modifier.heightIn(max = 480.dp), null)
            }
        }
    }
}
