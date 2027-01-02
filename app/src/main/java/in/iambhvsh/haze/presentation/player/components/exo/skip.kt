@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.player.components.exo

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.presentation.player.components.TvSkipButton

@Composable
internal fun BoxScope.SkipSegmentButton(
    visible: Boolean,
    dpadControls: Boolean,
    isFullscreen: Boolean,
    areControlsVisible: Boolean,
    touchFooterHeight: Dp,
    label: String,
    skipFocusRequester: FocusRequester,
    onSkipFocusedChange: (Boolean) -> Unit,
    onControlsInteraction: () -> Unit,
    onHandleDpadKey: (KeyEvent) -> Boolean,
    onSkip: () -> Unit
) {
    // On a TV it sits clear of the control bar, which fills the bottom of the screen.
    val tvSkipBottom by animateDpAsState(if (areControlsVisible) 244.dp else 48.dp, label = "tvSkipBottom")
    AnimatedVisibility(
        visible = visible,
        enter = slideInHorizontally { it / 2 } + fadeIn(),
        exit = slideOutHorizontally { it / 2 } + fadeOut(),
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(
                end = if (dpadControls) 56.dp else if (isFullscreen) 24.dp else 12.dp,
                bottom = when {
                    dpadControls -> tvSkipBottom
                    touchFooterHeight > 0.dp && areControlsVisible -> touchFooterHeight + 8.dp
                    isFullscreen -> 88.dp
                    else -> 56.dp
                }
            )
    ) {
        if (dpadControls) {
            TvSkipButton(
                label = label,
                onClick = onSkip,
                modifier = Modifier
                    .focusRequester(skipFocusRequester)
                    .onFocusChanged { onSkipFocusedChange(it.isFocused) }
                    // With the chrome up, a press here is the viewer using it, so it stays up.
                    // With it hidden this is the only stop, so the other keys do what they do
                    // on the bare video: seek, or bring the controls up.
                    .onPreviewKeyEvent { event ->
                        when {
                            areControlsVisible -> {
                                if (event.type == KeyEventType.KeyDown) onControlsInteraction()
                                false
                            }
                            event.isConfirmKey() -> false
                            else -> onHandleDpadKey(event)
                        }
                    }
            )
        } else {
            Button(
                onClick = onSkip,
                shapes = ButtonDefaults.shapes(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.heightIn(min = if (isFullscreen) 56.dp else 40.dp)
            ) {
                Icon(Icons.Default.SkipNext, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                Text(label, fontWeight = FontWeight.Bold)
            }
        }
    }
}
