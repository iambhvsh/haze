@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.player.components.cast

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

internal class CastChoice(val label: String, val selected: Boolean, val onPick: () -> Unit)

internal class CastChoices(val title: String?, val options: List<CastChoice>)

/** Things to change about what the TV plays. Picking one closes the sheet; the one in use does nothing. */
@Composable
internal fun CastChoicesSheet(title: String, groups: List<CastChoices>, onDismiss: () -> Unit, onChooseSource: (() -> Unit)? = null) {
    val state = rememberBottomSheetState(initialValue = SheetValue.Hidden, enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded))
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    fun close(then: () -> Unit) {
        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        scope.launch { state.hide() }.invokeOnCompletion {
            onDismiss()
            then()
        }
    }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = state) {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp)
        ) {
            item { SheetTitle(title) }
            if (onChooseSource != null) item {
                ChoiceRow(stringResource(R.string.player_other_source), Icons.Default.Dns, selected = false, first = true, last = true) { close(onChooseSource) }
            }
            groups.filter { it.options.isNotEmpty() }.forEach { group ->
                if (group.title != null) item {
                    Text(
                        group.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 12.dp, top = 16.dp, bottom = 6.dp).semantics { heading() }
                    )
                }
                itemsIndexed(group.options) { index, option ->
                    ChoiceRow(
                        option.label,
                        icon = if (option.selected) Icons.Default.Check else null,
                        selected = option.selected,
                        first = index == 0,
                        last = index == group.options.lastIndex
                    ) { close { if (!option.selected) option.onPick() } }
                }
            }
            item { Box(Modifier.size(16.dp)) }
        }
    }
}

@Composable
private fun ChoiceRow(label: String, icon: ImageVector?, selected: Boolean, first: Boolean, last: Boolean, onClick: () -> Unit) {
    val top = if (first) 24.dp else 6.dp
    val bottom = if (last) 24.dp else 6.dp
    Surface(
        onClick = onClick,
        shape = if (selected) RoundedCornerShape(24.dp) else RoundedCornerShape(top, top, bottom, bottom),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = Modifier.fillMaxWidth().semantics { this.selected = selected }
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = 60.dp).padding(horizontal = 20.dp, vertical = 8.dp)) {
            Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = if (selected) FontWeight.Black else FontWeight.Medium, modifier = Modifier.weight(1f))
            if (icon != null) Icon(icon, contentDescription = null, modifier = Modifier.padding(start = 12.dp))
        }
    }
}

@Composable
internal fun SheetTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Black,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(start = 8.dp, end = 8.dp, bottom = 16.dp).semantics { heading() }
    )
}

/** Rings going out from a TV, and after a while what to check. */
@Composable
internal fun LookingForTvs() {
    var takingLong by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(8.seconds)
        takingLong = true
    }
    val still = ExpressiveMotion.reducedMotion()
    val wave = if (still) null else rememberInfiniteTransition(label = "Looking")
        .animateFloat(0f, 1f, infiniteRepeatable(tween(2_600, easing = LinearEasing)), label = "Rings")
    val colors = MaterialTheme.colorScheme
    val ring = colors.primary
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(200.dp).drawBehind {
            val from = 40.dp.toPx()
            val reach = size.minDimension / 2 - from
            repeat(3) { index ->
                val at = ((wave?.value ?: 0.2f) + index / 3f) % 1f
                drawCircle(ring.copy(alpha = (1f - at) * 0.5f), from + reach * at, style = Stroke(3.dp.toPx()))
            }
        }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(88.dp).clip(MaterialShapes.Cookie9Sided.toShape()).background(colors.primary)
        ) { Icon(Icons.Default.Tv, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(40.dp)) }
    }
    Text(
        stringResource(if (takingLong) R.string.cast_none_yet else R.string.cast_looking),
        style = MaterialTheme.typography.bodyLarge,
        color = colors.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp).semantics { liveRegion = LiveRegionMode.Polite }
    )
}

@Composable
internal fun Tip(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp)) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 16.dp))
    }
}
