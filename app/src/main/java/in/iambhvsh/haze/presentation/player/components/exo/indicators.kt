@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.player.components.exo

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.ui.theme.ExpressiveShapes
import `in`.iambhvsh.haze.presentation.player.components.SeekRipple

@Composable
internal fun BoxScope.SeekFeedbackOverlay(
    dpadControls: Boolean,
    isFullscreen: Boolean,
    seekFeedbackDirection: Int,
    seekFeedbackSequence: Int,
    seekStackSeconds: Int,
    seekTouch: Offset?
) {
    AnimatedVisibility(
        visible = dpadControls && seekFeedbackDirection != 0,
        enter = scaleIn() + fadeIn(),
        exit = scaleOut() + fadeOut(),
        modifier = Modifier
            .align(
                if (seekFeedbackDirection < 0) Alignment.CenterStart
                else Alignment.CenterEnd
            )
            .padding(horizontal = if (isFullscreen) 72.dp else 28.dp)
    ) {
        FeedbackPill(shape = ExpressiveShapes.extraLarge, color = Color.Black.copy(alpha = 0.62f)) {
            Column(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    if (seekFeedbackDirection < 0) Icons.Default.FastRewind else Icons.Default.FastForward,
                    contentDescription = null,
                    modifier = Modifier.size(28.dp)
                )
                Text(
                    if (seekFeedbackDirection < 0) {
                        stringResource(R.string.sheet_back_seconds, seekStackSeconds)
                    } else {
                        stringResource(R.string.sheet_forward_seconds, seekStackSeconds)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    // Keep the ripple on the last seek side while it fades out.
    var lastSkipForward by remember { mutableStateOf(true) }
    LaunchedEffect(seekFeedbackDirection) { if (seekFeedbackDirection != 0) lastSkipForward = seekFeedbackDirection > 0 }
    AnimatedVisibility(
        visible = !dpadControls && seekFeedbackDirection != 0,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.matchParentSize()
    ) {
        SeekRipple(
            forward = if (seekFeedbackDirection != 0) seekFeedbackDirection > 0 else lastSkipForward,
            sequence = seekFeedbackSequence,
            from = seekTouch,
            seconds = seekStackSeconds
        )
    }
}

@Composable
internal fun BoxScope.LockOverlays(
    isLocked: Boolean,
    showUnlockButton: Boolean,
    unlockButtonSequence: Int,
    showLockedPill: Boolean,
    haptics: HapticFeedback,
    onUnlock: () -> Unit,
    onExpireUnlockButton: () -> Unit
) {
    AnimatedVisibility(
        visible = isLocked && showUnlockButton,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier
            .align(Alignment.TopCenter)
            .padding(top = 24.dp)
    ) {
        // Keyed on sequence so a reveal while visible doesn't interrupt an active hold.
        key(unlockButtonSequence) {
            ScreenUnlockBadge(
                onUnlock = onUnlock,
                onExpire = onExpireUnlockButton
            )
        }
    }

    // Keep an invisible TalkBack unlock action reachable while the badge is hidden.
    if (isLocked && !showUnlockButton) {
        val unlockLabel = stringResource(R.string.vp_unlock_screen)
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 24.dp)
                .size(1.dp)
                .semantics {
                    contentDescription = unlockLabel
                    customActions = listOf(
                        CustomAccessibilityAction(unlockLabel) {
                            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                            onUnlock()
                            true
                        }
                    )
                }
        )
    }

    AnimatedVisibility(
        visible = showLockedPill,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.align(Alignment.Center)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .semantics { liveRegion = LiveRegionMode.Polite }
                .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                .padding(horizontal = 18.dp, vertical = 12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = stringResource(R.string.vp_screen_locked),
                style = MaterialTheme.typography.labelLarge,
                color = Color.White
            )
        }
    }
}

@Composable
internal fun BoxScope.ScrubPreviewOverlay(
    visible: Boolean,
    targetMs: Long,
    deltaMs: Long,
    durationMs: Long,
    large: Boolean
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.align(Alignment.Center)
    ) {
        ScrubPreview(
            targetMs = targetMs,
            deltaMs = deltaMs,
            durationMs = durationMs,
            large = large
        )
    }
}
