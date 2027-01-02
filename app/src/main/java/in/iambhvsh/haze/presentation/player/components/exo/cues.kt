@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.player.components.exo

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.iambhvsh.haze.data.settings.CaptionPlacement
import `in`.iambhvsh.haze.data.settings.CaptionStyleSettings
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import `in`.iambhvsh.haze.presentation.player.components.CAPTION_REST_SHARE
import `in`.iambhvsh.haze.presentation.player.components.CaptionText
import `in`.iambhvsh.haze.presentation.player.components.captionEdgePadding

@Composable
internal fun BoxScope.PlayerCaptionOverlay(
    text: String,
    captionSettings: CaptionStyleSettings,
    isInPictureInPicture: Boolean,
    dpadControls: Boolean,
    isFullscreen: Boolean,
    areControlsVisible: Boolean,
    isLocked: Boolean,
    touchHeaderHeight: Dp,
    touchFooterHeight: Dp,
    reduceMotion: Boolean
) {
    if (text.isEmpty()) return

    // The PiP window is only a couple hundred dp tall: full-size captions with the
    // controls' clearance would sit mid-frame, so hug the bottom edge and shrink them.
    // Elsewhere captions rest near their edge, moved by the chosen share of the player's
    // height, and step aside for the controls while those are up. The TV keeps one spot,
    // clear of its control bar.
    BoxWithConstraints(modifier = Modifier.matchParentSize()) {
        val atTop = captionSettings.placement == CaptionPlacement.TOP
        val captionGap = when {
            isInPictureInPicture -> 4.dp
            dpadControls -> captionEdgePadding(
                base = if (atTop) {
                    if (isFullscreen) 56.dp else 16.dp
                } else {
                    if (isFullscreen) 64.dp else 40.dp
                },
                height = maxHeight,
                offset = captionSettings.verticalOffset
            )
            else -> {
                val resting = captionEdgePadding(
                    base = maxHeight * CAPTION_REST_SHARE,
                    height = maxHeight,
                    offset = captionSettings.verticalOffset
                )
                if (areControlsVisible && !isLocked) {
                    maxOf(resting, (if (atTop) touchHeaderHeight else touchFooterHeight) + 4.dp)
                } else {
                    resting
                }
            }
        }
        val shownGap by animateDpAsState(
            targetValue = captionGap,
            animationSpec = if (reduceMotion || dpadControls) snap() else ExpressiveMotion.effectsSpec(),
            label = "Caption gap"
        )
        Box(
            modifier = Modifier
                .align(if (atTop) Alignment.TopCenter else Alignment.BottomCenter)
                .offset { IntOffset(0, if (atTop) shownGap.roundToPx() else -shownGap.roundToPx()) }
                .padding(horizontal = if (isInPictureInPicture) 4.dp else 12.dp)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            CaptionText(
                text = text,
                style = captionSettings,
                fontSize = if (isInPictureInPicture) {
                    (captionSettings.textSizeSp * PIP_CAPTION_SCALE).coerceAtLeast(9f).sp
                } else {
                    captionSettings.textSizeSp.sp
                },
                contentPadding = PaddingValues(
                    horizontal = if (isInPictureInPicture) 4.dp else 12.dp,
                    vertical = if (isInPictureInPicture) 1.dp else 6.dp
                )
            )
        }
    }
}
