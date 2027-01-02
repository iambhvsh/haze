@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.profiles

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.domain.model.Profile
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

internal val FaceGap = 16.dp

/** Name and labels under a face. */
private val FaceLabelRoom = 92.dp

internal class FaceLayout(val columns: Int, val size: Dp)

/** The arrangement that makes the faces as big as they can be; past that, the page scrolls. */
internal fun faceLayout(count: Int, width: Dp, height: Dp): FaceLayout {
    val most = ((width + FaceGap) / (112.dp + FaceGap)).toInt().coerceIn(1, count.coerceAtLeast(1))
    return (1..most).map { columns ->
        val rows = (count + columns - 1) / columns
        val across = (width - FaceGap * (columns - 1)) / columns
        FaceLayout(columns, minOf(across, height / rows.coerceAtLeast(1) - FaceLabelRoom).coerceIn(112.dp, 232.dp))
    }.maxBy { it.size.value }
}

@Composable
internal fun FaceTile(
    profile: Profile,
    size: Dp,
    selected: Boolean,
    away: Boolean,
    /** Its place in line, so they arrive one after another. */
    order: Int,
    onPlaced: (LayoutCoordinates) -> Unit,
    onClick: () -> Unit
) {
    val still = ExpressiveMotion.reducedMotion()
    val arrive = remember { Animatable(if (still) 1f else 0f) }
    LaunchedEffect(Unit) {
        delay((order * 70L).milliseconds)
        arrive.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 260f))
    }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press by animateFloatAsState(if (pressed) 1f else 0f, ExpressiveMotion.spatialSpec(), label = "Face press")
    // Whoever watched last sways a little, as if it already knows.
    val sway = if (selected && !still) {
        rememberInfiniteTransition(label = "Sway").animateFloat(-5f, 5f, infiniteRepeatable(tween(2_200), RepeatMode.Reverse), label = "Sway")
    } else null
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(size)
            .clickable(
                interactionSource = interaction,
                // The shape itself answers the finger.
                indication = null,
                role = Role.Button,
                onClickLabel = stringResource(R.string.pf_watch_as, profile.name),
                onClick = onClick
            )
            .padding(bottom = 8.dp)
    ) {
        ProfileAvatarBadge(
            avatar = profile.avatar,
            size = size,
            modifier = Modifier
                .onGloballyPositioned(onPlaced)
                .graphicsLayer {
                    val scale = (arrive.value * (1f - 0.08f * press)).coerceAtLeast(0f)
                    scaleX = scale
                    scaleY = scale
                    alpha = if (away) 0f else 1f
                    rotationZ = (sway?.value ?: 0f) + 8f * press - 50f * (1f - arrive.value)
                }
        )
        Text(
            text = profile.name,
            style = if (size >= 160.dp) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge,
            fontWeight = if (selected) FontWeight.Black else FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 10.dp).graphicsLayer { alpha = arrive.value.coerceIn(0f, 1f) }
        )
        if (profile.isKids || profile.hasPin) Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(top = 4.dp).graphicsLayer { alpha = arrive.value.coerceIn(0f, 1f) }
        ) {
            if (profile.isKids) KidsLabel()
            if (profile.hasPin) Icon(
                Icons.Default.Lock,
                contentDescription = stringResource(R.string.pin_on),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
