package `in`.iambhvsh.haze.presentation.player.components.touch

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import `in`.iambhvsh.haze.ui.theme.onScrim
import kotlin.math.min
import kotlinx.coroutines.launch
import `in`.iambhvsh.haze.presentation.player.components.controls.forwardIcon
import `in`.iambhvsh.haze.presentation.player.components.controls.rewindIcon

internal class HudAction(
    val icon: ImageVector,
    val label: String,
    /** Whether the label is on screen; otherwise it is only spoken. */
    val inWords: Boolean = false,
    /** On, and worth seeing at a glance. */
    val lit: Boolean = false,
    val onClick: () -> Unit
)

/** Buttons that belong together: round on the outside, nearly square where they meet. */
@Composable
internal fun HudGroup(actions: List<HudAction>, modifier: Modifier = Modifier, small: Boolean = false) {
    if (actions.isEmpty()) return
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        actions.forEachIndexed { index, action -> HudButton(action, first = index == 0, last = index == actions.lastIndex, small = small) }
    }
}

@Composable
private fun HudButton(action: HudAction, first: Boolean, last: Boolean, small: Boolean) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    // The meeting corners round off under the finger, so the pressed one lifts out of its group.
    val inner by animateDpAsState(if (pressed) 24.dp else 8.dp, ExpressiveMotion.spatialSpec(), label = "Inner corner")
    val outer by animateDpAsState(if (pressed && first && last) 14.dp else 24.dp, ExpressiveMotion.spatialSpec(), label = "Outer corner")
    val start = (if (first) outer else inner).coerceAtLeast(0.dp)
    val end = (if (last) outer else inner).coerceAtLeast(0.dp)
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = action.onClick,
        interactionSource = interaction,
        shape = RoundedCornerShape(topStart = start, bottomStart = start, topEnd = end, bottomEnd = end),
        color = if (action.lit) colors.primaryContainer else colors.scrim.copy(alpha = 0.5f),
        contentColor = if (action.lit) colors.onPrimaryContainer else colors.onScrim,
        // The small one only looks shorter: it still takes touches 48dp tall.
        modifier = Modifier.height(if (small) 40.dp else 48.dp).widthIn(min = 48.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            modifier = Modifier.padding(horizontal = if (action.inWords) 16.dp else 12.dp)
        ) {
            Icon(action.icon, contentDescription = if (action.inWords) null else action.label, modifier = Modifier.size(if (action.inWords) 20.dp else 24.dp))
            if (action.inWords) Text(
                action.label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 180.dp)
            )
        }
    }
}

/** Skip back, play and skip forward as one shape. Whichever is pressed takes room from the others. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun TransportGroup(
    tall: Dp,
    seekStepSeconds: Int,
    isPlaying: Boolean,
    isBuffering: Boolean,
    onRewind: () -> Unit,
    onPauseToggle: () -> Unit,
    onForward: () -> Unit,
    modifier: Modifier = Modifier,
    playLabel: String = stringResource(R.string.details_play),
    pauseLabel: String = stringResource(R.string.cd_pause)
) {
    val haptics = LocalHapticFeedback.current
    val back = remember { MutableInteractionSource() }
    val play = remember { MutableInteractionSource() }
    val ahead = remember { MutableInteractionSource() }
    val backPressed by back.collectIsPressedAsState()
    val playPressed by play.collectIsPressedAsState()
    val aheadPressed by ahead.collectIsPressedAsState()

    val side = tall * 1.05f
    val middle = tall * 1.5f
    val give = tall * 0.22f
    val spec = ExpressiveMotion.spatialSpec<Dp>()
    fun sideWidth(self: Boolean) = side + (if (self) give else 0.dp) - (if (playPressed) give / 2 else 0.dp)
    val backWidth by animateDpAsState(sideWidth(backPressed), spec, label = "Back width")
    val aheadWidth by animateDpAsState(sideWidth(aheadPressed), spec, label = "Ahead width")
    val playWidth by animateDpAsState(
        middle + (if (playPressed) give else 0.dp) - (if (backPressed) give else 0.dp) - (if (aheadPressed) give else 0.dp),
        spec,
        label = "Play width"
    )
    // Fully round while paused, squarer while playing, tighter still under the finger.
    val playCorner by animateDpAsState(if (playPressed) tall * 0.2f else if (isPlaying) tall * 0.3f else tall / 2, spec, label = "Play corner")
    val morph = ExpressiveMotion.finiteEffectsSpec()

    Row(modifier, horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        SkipSide(false, backWidth, tall, backPressed, back, rewindIcon(seekStepSeconds), stringResource(R.string.player_rewind_seconds, seekStepSeconds), onRewind)
        Surface(
            onClick = {
                haptics.performHapticFeedback(if (isPlaying) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn)
                onPauseToggle()
            },
            interactionSource = play,
            shape = RoundedCornerShape(playCorner.coerceAtLeast(0.dp)),
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(playWidth, tall)
        ) {
            Box(contentAlignment = Alignment.Center) {
                val size = tall * 0.55f
                if (isBuffering) LoadingIndicator(color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(size))
                else AnimatedContent(
                    targetState = isPlaying,
                    transitionSpec = { (scaleIn(morph) + fadeIn(morph)) togetherWith (scaleOut(morph) + fadeOut(morph)) },
                    label = "Play or pause"
                ) { playing ->
                    Icon(
                        if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (playing) pauseLabel else playLabel,
                        modifier = Modifier.size(size)
                    )
                }
            }
        }
        SkipSide(true, aheadWidth, tall, aheadPressed, ahead, forwardIcon(seekStepSeconds), stringResource(R.string.cd_forward_seconds, seekStepSeconds), onForward)
    }
}

@Composable
private fun SkipSide(
    forward: Boolean,
    width: Dp,
    height: Dp,
    pressed: Boolean,
    interaction: MutableInteractionSource,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val still = ExpressiveMotion.reducedMotion()
    val turn = remember { Animatable(0f) }
    val settle = ExpressiveMotion.spatialSpec<Float>()
    val inner by animateDpAsState(if (pressed) height / 2 else height * 0.16f, ExpressiveMotion.spatialSpec(), label = "Skip corner")
    val meeting = inner.coerceAtLeast(0.dp)
    val outer = height / 2
    Surface(
        onClick = {
            onClick()
            // The arrow winds the way it goes, then springs back.
            if (!still) scope.launch {
                turn.snapTo(if (forward) 50f else -50f)
                turn.animateTo(0f, settle)
            }
        },
        interactionSource = interaction,
        shape = if (forward) RoundedCornerShape(topStart = meeting, bottomStart = meeting, topEnd = outer, bottomEnd = outer)
        else RoundedCornerShape(topStart = outer, bottomStart = outer, topEnd = meeting, bottomEnd = meeting),
        color = MaterialTheme.colorScheme.scrim.copy(alpha = 0.5f),
        contentColor = MaterialTheme.colorScheme.onScrim,
        modifier = Modifier.size(width, height)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = label, modifier = Modifier.size((height * 0.39f).coerceAtLeast(24.dp)).graphicsLayer { rotationZ = turn.value })
        }
    }
}
