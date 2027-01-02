@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.player.components.touch

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import kotlin.math.roundToInt

/** One answer out of several. The chosen one is filled and fully rounded, so it stands out of its group. */
@Composable
internal fun ChoiceCard(
    title: String,
    selected: Boolean,
    first: Boolean,
    last: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
    /** For those who want to know; small. */
    finePrint: String? = null,
    tag: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme
    val big by animateDpAsState(if (selected) 30.dp else 24.dp, ExpressiveMotion.spatialSpec(), label = "Outer corner")
    val small by animateDpAsState(if (selected) 30.dp else 6.dp, ExpressiveMotion.spatialSpec(), label = "Inner corner")
    val top = (if (first) big else small).coerceAtLeast(0.dp)
    val bottom = (if (last) big else small).coerceAtLeast(0.dp)
    val isSelected = selected
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(top, top, bottom, bottom),
        color = if (selected) colors.primaryContainer else colors.surfaceContainerHighest,
        contentColor = if (selected) colors.onPrimaryContainer else colors.onSurface,
        modifier = modifier.fillMaxWidth().semantics { this.selected = isSelected }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.heightIn(min = 64.dp).padding(horizontal = if (leading == null) 20.dp else 12.dp, vertical = 10.dp)
        ) {
            leading?.invoke()
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (selected) FontWeight.Black else FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (tag != null) Text(
                        tag,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.onTertiaryContainer,
                        maxLines = 1,
                        modifier = Modifier.background(colors.tertiaryContainer, CircleShape).padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
                if (!detail.isNullOrBlank()) Text(detail, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (!finePrint.isNullOrBlank()) Text(finePrint, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (trailing != null) trailing()
            else if (selected) Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(26.dp))
        }
    }
}

@Composable
internal fun PageHeading(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(start = 8.dp, top = 12.dp, bottom = 6.dp).semantics { heading() }
    )
}

/** Something to say on a page that has little to show, and maybe a way on. */
@Composable
internal fun PageNote(title: String, body: String, modifier: Modifier = Modifier, action: String? = null, onAction: () -> Unit = {}) {
    Surface(
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        shape = RoundedCornerShape(28.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(20.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
            Text(body, style = MaterialTheme.typography.bodyMedium)
            if (action != null) FilledTonalButton(onClick = onAction, shapes = ButtonDefaults.shapes(), modifier = Modifier.padding(top = 12.dp).heightIn(min = 48.dp)) { Text(action) }
        }
    }
}

/** A value with a few stops, said in big letters, moved by a slider or one stop at a time. */
@Composable
internal fun <T> Dial(
    stops: List<T>,
    current: Int,
    normal: Int,
    label: @Composable (T) -> String,
    caption: String,
    onPick: (T) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val fade = ExpressiveMotion.finiteEffectsSpec()
    fun go(index: Int) {
        val target = index.coerceIn(stops.indices)
        if (target == current) return
        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        onPick(stops[target])
    }
    val spoken = label(stops[current])
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        AnimatedContent(current, transitionSpec = { (fadeIn(fade) + scaleIn(fade, initialScale = 0.8f)) togetherWith fadeOut(fade) }, label = "Value") { shown ->
            Text(
                label(stops[shown]),
                style = MaterialTheme.typography.displayLarge,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
        Text(
            caption,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        val sliderState = rememberSliderState(
            current.toFloat(),
            (stops.size - 2).coerceAtLeast(0),
            0f..stops.lastIndex.toFloat()
        )
        LaunchedEffect(current) {
            val target = current.toFloat()
            if (sliderState.value != target) sliderState.value = target
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(top = 20.dp)) {
            FilledTonalIconButton(onClick = { go(current - 1) }, enabled = current > 0, shapes = IconButtonDefaults.shapes(), modifier = Modifier.size(56.dp)) {
                Icon(Icons.Default.Remove, contentDescription = stringResource(R.string.set_less))
            }
            Slider(
                state = sliderState,
                onValueChange = {
                    sliderState.value = it
                    go(it.roundToInt())
                },
                onValueChangeFinished = null,
                modifier = Modifier.weight(1f).padding(horizontal = 12.dp).semantics { stateDescription = spoken }
            )
            FilledTonalIconButton(onClick = { go(current + 1) }, enabled = current < stops.lastIndex, shapes = IconButtonDefaults.shapes(), modifier = Modifier.size(56.dp)) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.set_more))
            }
        }
        FilledTonalButton(onClick = { go(normal) }, enabled = current != normal, shapes = ButtonDefaults.shapes(), modifier = Modifier.padding(top = 12.dp).heightIn(min = 48.dp)) {
            Text(stringResource(R.string.set_back_to_normal))
        }
    }
}

// endregion
