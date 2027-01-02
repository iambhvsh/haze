package `in`.iambhvsh.haze.presentation.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import `in`.iambhvsh.haze.ui.theme.AppMotion

@Composable
internal fun DockTabs(tabs: List<DockTab>, selected: DockTab?, compact: Boolean, width: Dp, openWeight: Float, filled: Boolean, onTab: (DockTab) -> Unit) {
    val haptics = LocalHapticFeedback.current
    val latestSelected by rememberUpdatedState(selected)
    val latestTab by rememberUpdatedState(onTab)
    // Dragging along the bar previews each tab and opens the one the finger lifts from.
    var scrub by remember { mutableStateOf<DockTab?>(null) }
    val shown = scrub ?: selected
    val index = tabs.indexOf(shown)
    val total = tabs.size - 1 + openWeight

    // The highlight's two edges, as shares of the bar. The one in front is quick and the other
    // follows, so it stretches from tab to tab and gathers itself on arrival.
    var previous by remember { mutableStateOf(index) }
    val forward = index >= previous
    if (index != previous) previous = index
    val still = ExpressiveMotion.reducedMotion()
    val quick = if (still) snap() else AppMotion.dockPillQuick
    val slow = if (still) snap() else AppMotion.dockPillSlow
    val left by animateFloatAsState(index.coerceAtLeast(0) / total, if (forward) slow else quick, label = "Highlight start")
    val right by animateFloatAsState((index.coerceAtLeast(0) + openWeight) / total, if (forward) quick else slow, label = "Highlight end")
    val highlight = MaterialTheme.colorScheme.primary
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    // Side by side as buttons under a video; bare icons with one highlight when the bar is small.
    val inset by animateDpAsState(if (filled) FILLED_GAP / 2 else 0.dp, if (still) snap() else AppMotion.dockWidthSpec, label = "Tab gap")
    val button by animateFloatAsState(if (filled) 0.12f else 0f, if (still) snap() else AppMotion.dockFadeSpec, label = "Tab button")
    val content = LocalContentColor.current
    val height by animateDpAsState(if (compact) 44.dp else 52.dp, if (still) snap() else AppMotion.dockWidthSpec, label = "Dock height")
    val animatedWidth by animateDpAsState(width.coerceAtLeast(0.dp), if (still) snap() else AppMotion.dockWidthSpec, label = "Tab bar width")

    Row(
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .padding(DOCK_PADDING)
            .width(animatedWidth.coerceAtLeast(0.dp))
            .height(height.coerceAtLeast(40.dp))
            .drawBehind {
                if (index < 0) return@drawBehind
                val from = minOf(left, right) * size.width
                val to = maxOf(left, right) * size.width
                drawRoundRect(
                    color = highlight,
                    topLeft = Offset((if (rtl) size.width - to else from) + inset.toPx(), 0f),
                    size = Size((to - from - inset.toPx() * 2).coerceAtLeast(0f), size.height),
                    cornerRadius = CornerRadius(size.height / 2f)
                )
            }
            .pointerInput(tabs) {
                fun at(x: Float): DockTab {
                    val share = (if (rtl) size.width - x else x) / size.width
                    return tabs[(share * tabs.size).toInt().coerceIn(0, tabs.lastIndex)]
                }
                detectHorizontalDragGestures(
                    onDragStart = { scrub = latestSelected },
                    onDragEnd = {
                        val target = scrub
                        scrub = null
                        if (target != null && target != latestSelected) latestTab(target)
                    },
                    onDragCancel = { scrub = null }
                ) { change, _ ->
                    change.consume()
                    val next = at(change.position.x)
                    if (next != scrub) {
                        scrub = next
                        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    }
                }
            }
    ) {
        tabs.forEach { tab ->
            val open = tab == shown
            val weight by animateFloatAsState(if (open) openWeight else 1f, quick, label = "Tab width")
            val tint by animateColorAsState(
                targetValue = if (open) MaterialTheme.colorScheme.onPrimary else LocalContentColor.current.copy(alpha = 0.8f),
                animationSpec = AppMotion.tabTintSpec,
                label = "Tab tint"
            )
            val fill by animateFloatAsState(if (open) 0f else button, ExpressiveMotion.effectsSpec(), label = "Tab fill")
            val name = stringResource(tab.label)
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(weight.coerceAtLeast(0.1f))
                    .height(52.dp)
                    .padding(horizontal = inset.coerceAtLeast(0.dp))
                    .clip(RoundedCornerShape(26.dp))
                    .drawBehind { drawRect(content, alpha = fill.coerceIn(0f, 1f)) }
                    .selectable(
                        selected = open,
                        interactionSource = remember { MutableInteractionSource() },
                        // The moving highlight is the press feedback; a ripple under it only muddies it.
                        indication = null,
                        role = Role.Tab
                    ) {
                        if (tab != latestSelected) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        onTab(tab)
                    }
            ) {
                Icon(
                    if (open) tab.selectedIcon else tab.icon,
                    // The open tab's name is written beside it, except when the bar is folded.
                    contentDescription = name.takeIf { !open || compact },
                    tint = tint,
                    modifier = Modifier.size(24.dp)
                )
                AnimatedVisibility(
                    visible = open && !compact,
                    enter = expandHorizontally() + fadeIn(),
                    exit = shrinkHorizontally() + fadeOut()
                ) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = tint,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }
        }
    }
}
