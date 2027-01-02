@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.welcome

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.domain.model.ProfilePicture
import `in`.iambhvsh.haze.domain.model.StreamFace
import `in`.iambhvsh.haze.presentation.components.AppMark
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import `in`.iambhvsh.haze.presentation.profiles.ProfileAvatarBadge
import `in`.iambhvsh.haze.presentation.profiles.rememberFaceLife
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.time.Duration.Companion.milliseconds

@Composable
internal fun TopRow(at: Int, count: Int, short: Boolean, onSkip: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().heightIn(min = if (short) 48.dp else 56.dp).padding(start = 24.dp, end = 12.dp)) {
        val label = stringResource(R.string.welcome_step, at + 1, count)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.clearAndSetSemantics { contentDescription = label }) {
            repeat(count) { index ->
                val width by animateDpAsState(if (index == at) 32.dp else 10.dp, ExpressiveMotion.spatialSpec(), label = "Step")
                Box(Modifier.size(width.coerceAtLeast(0.dp), 10.dp).background(LocalContentColor.current.copy(alpha = if (index <= at) 1f else 0.25f), CircleShape))
            }
        }
        Spacer(Modifier.weight(1f))
        if (at < count - 1) TextButton(
            onClick = onSkip,
            colors = ButtonDefaults.textButtonColors(contentColor = LocalContentColor.current),
            modifier = Modifier.heightIn(min = 48.dp)
        ) { Text(stringResource(R.string.welcome_skip), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold) }
    }
}

@Composable
internal fun BottomRow(label: String, short: Boolean, onBack: (() -> Unit)?, onNext: () -> Unit) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = if (short) 4.dp else 12.dp)) {
        val height = if (short) 52.dp else 64.dp
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.widthIn(max = 560.dp)) {
            if (onBack != null) FilledTonalIconButton(onClick = onBack, shapes = IconButtonDefaults.shapes(), modifier = Modifier.size(height)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
            }
            Button(onClick = onNext, shapes = ButtonDefaults.shapes(), modifier = Modifier.weight(1f).heightIn(min = height)) {
                Text(label, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
            }
        }
    }
}

@Composable
internal fun Spread(
    wide: Boolean,
    art: @Composable () -> Unit,
    titleFirst: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    if (wide) Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp)
    ) {
        Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) { art() }
        Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.widthIn(max = 520.dp).verticalScroll(rememberScrollState())) {
                titleFirst?.invoke()
                content()
            }
        }
    } else Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.widthIn(max = 608.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp)
        ) {
            titleFirst?.invoke()
            art()
            content()
        }
    }
}

@Composable
internal fun Title(text: String, big: Boolean = false) {
    Text(
        text,
        style = if (big) MaterialTheme.typography.displayLarge else MaterialTheme.typography.displaySmall,
        fontWeight = FontWeight.Black,
        textAlign = TextAlign.Center,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(vertical = 8.dp).semantics { heading() }
    )
}

@Composable
internal fun Line(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, color = LocalContentColor.current.copy(alpha = 0.8f), textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 8.dp))
}

private val Company = listOf(0, 7, 3, 9, 10, 5, 11).map { StreamFace.Characters[it] }

@Composable
internal fun Cast() {
    val still = ExpressiveMotion.reducedMotion()
    val arrive = remember { Animatable(if (still) 1f else 0f) }
    LaunchedEffect(Unit) { arrive.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = 90f)) }
    BoxWithConstraints(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        val size = min(min(maxWidth, maxHeight), 380.dp)
        Box(Modifier.size(size).clearAndSetSemantics { }, contentAlignment = Alignment.Center) {
            AppMark(size * 0.38f, Modifier.graphicsLayer {
                val scale = 0.5f + 0.5f * arrive.value
                scaleX = scale
                scaleY = scale
            })
            Company.forEachIndexed { index, face ->
                CastMember(face, index, size, turn = { arrive.value })
            }
        }
    }
}

@Composable
private fun CastMember(face: StreamFace, index: Int, room: Dp, turn: () -> Float) {
    val still = ExpressiveMotion.reducedMotion()
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val life = rememberFaceLife()
    val pop = remember { Animatable(if (still) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (still) return@LaunchedEffect
        delay((200L + index * 90L).milliseconds)
        pop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 260f))
    }
    val radius = room * 0.375f
    ProfileAvatarBadge(
        avatar = remember(face) { ProfilePicture(face).encode() },
        size = room * 0.25f,
        life = life,
        modifier = Modifier
            .offset {
                val angle = (index * 2f / Company.size - 0.5f - 0.5f * (1f - turn())) * PI.toFloat()
                IntOffset((cos(angle) * radius.toPx()).toInt(), (sin(angle) * radius.toPx()).toInt())
            }
            .graphicsLayer {
                scaleX = pop.value
                scaleY = pop.value
            }
            .clickable(interactionSource = null, indication = null) {
                haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                life.poke(scope, still)
            }
    )
}

@Composable
internal fun GoodToKnow() {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(16.dp)) {
            ProfileAvatarBadge(remember { ProfilePicture(StreamFace.Characters.last()).encode() }, size = 72.dp, life = null)
            Column(Modifier.padding(start = 14.dp)) {
                Text(stringResource(R.string.player_not_everything), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                Text(stringResource(R.string.we_sources_changing), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 2.dp))
            }
        }
    }
}
