@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.player.components.exo

import androidx.compose.foundation.focusable
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type

internal class DpadFocusState(
    val modifier: Modifier,
    val controlsFocusRequester: FocusRequester,
    val skipFocusRequester: FocusRequester,
    val onSkipFocusedChange: (Boolean) -> Unit
)

@Composable
internal fun rememberDpadFocus(
    state: PlayerState,
    dpadControls: Boolean,
    videoUrl: String,
    skipVisible: Boolean,
    upNextVisible: Boolean,
    onHandleDpadKey: (KeyEvent) -> Boolean
): DpadFocusState {
    val videoHasFocus = remember { mutableStateOf(false) }
    val videoIsFocused = remember { mutableStateOf(false) }
    val videoFocusRequester = remember { FocusRequester() }
    val controlsFocusRequester = remember { FocusRequester() }
    val skipFocusRequester = remember { FocusRequester() }
    var skipFocused by remember { mutableStateOf(false) }
    var remoteKeyPressed by remember(videoUrl) { mutableStateOf(false) }

    val dpadModifier = if (dpadControls) {
        Modifier
            .focusRequester(videoFocusRequester)
            .onFocusChanged {
                videoHasFocus.value = it.hasFocus
                videoIsFocused.value = it.isFocused
            }
            .focusable()
            .onPreviewKeyEvent { event ->
                if (!videoHasFocus.value) return@onPreviewKeyEvent false
                if (event.type == KeyEventType.KeyDown) remoteKeyPressed = true
                if (!videoIsFocused.value && !event.isMediaKey()) return@onPreviewKeyEvent false
                onHandleDpadKey(event)
            }
    } else {
        Modifier
    }

    LaunchedEffect(dpadControls, videoUrl) {
        if (dpadControls) {
            runCatching { videoFocusRequester.requestFocus() }
            state.areControlsVisible = true
        }
    }

    LaunchedEffect(state.areControlsVisible, dpadControls, state.showSettingsDialog, upNextVisible) {
        if (!dpadControls || state.showSettingsDialog || upNextVisible) return@LaunchedEffect
        withFrameNanos { }
        runCatching {
            when {
                state.areControlsVisible -> controlsFocusRequester.requestFocus()
                skipVisible -> skipFocusRequester.requestFocus()
                else -> videoFocusRequester.requestFocus()
            }
        }
    }

    LaunchedEffect(skipVisible, dpadControls) {
        if (!dpadControls || state.showSettingsDialog || upNextVisible) return@LaunchedEffect
        withFrameNanos { }
        runCatching {
            when {
                skipVisible && (!state.areControlsVisible || !remoteKeyPressed) -> skipFocusRequester.requestFocus()
                !skipVisible && skipFocused && state.areControlsVisible -> controlsFocusRequester.requestFocus()
                !skipVisible && skipFocused -> videoFocusRequester.requestFocus()
            }
        }
    }

    return DpadFocusState(
        modifier = dpadModifier,
        controlsFocusRequester = controlsFocusRequester,
        skipFocusRequester = skipFocusRequester,
        onSkipFocusedChange = { skipFocused = it }
    )
}
