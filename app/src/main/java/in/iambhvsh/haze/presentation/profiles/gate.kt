@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.profiles

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.domain.model.Profile
import `in`.iambhvsh.haze.domain.model.ProfilePicture
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.hypot
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay

/** What the shape that has grown over the picker is for. It always grows out of [from]. */
internal sealed interface Gate {
    val from: Profile

    /** On the way in. */
    class Open(override val from: Profile) : Gate

    /** [from] asks for its own PIN; [then] is where they were going besides into it. */
    class OwnPin(override val from: Profile, val then: () -> Unit = {}) : Gate

    /** Leaving the kids profile [from] asks for the parents' PIN; [then] is where they were going. */
    class KidsLock(override val from: Profile, val then: () -> Unit) : Gate
}

/** Someone's shape on its way from their picture to covering everything, turning from their colour to the page's. */
@Composable
internal fun GrowingShape(picture: ProfilePicture, page: Color, from: Rect?, progress: () -> Float, modifier: Modifier) {
    val shape = picture.face.polygon.toShape()
    val fill = picture.face.colors.fill
    val photo = rememberPhoto(picture) != null
    Box(
        modifier
            .pointerInput(Unit) { detectTapGestures { } }
            .drawBehind {
                val t = progress()
                if (t <= 0f) return@drawBehind
                val middle = Offset(size.width / 2, size.height / 2)
                val picked = from ?: Rect(middle, 0f)
                // A face leaves room for its ears; a photo fills its shape.
                val start = if (photo) picked else Rect(
                    Offset(picked.left + picked.width * BODY_LEFT, picked.top + picked.height * BODY_TOP),
                    Size(picked.width * BODY, picked.height * BODY)
                )
                // Twice the diagonal, and more for a heart: even its notch ends up off screen.
                val across = start.width + (hypot(size.width, size.height) * 2.6f - start.width) * t
                val at = lerp(start.center, middle, t)
                rotate(70f * t, at) {
                    translate(at.x - across / 2, at.y - across / 2) {
                        drawOutline(shape.createOutline(Size(across, across), layoutDirection, this), lerp(fill, page, (t * 1.6f).coerceAtMost(1f)))
                    }
                }
            }
    )
}

/** Their picture travels to the middle while their colour fills the screen, and is greeted there. */
@Composable
internal fun Welcome(profile: Profile, from: Rect?, progress: () -> Float, color: Color) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(140.milliseconds)
        shown = true
    }
    val fade = ExpressiveMotion.finiteEffectsSpec()
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val middle = Offset(constraints.maxWidth / 2f, constraints.maxHeight / 2f - with(LocalDensity.current) { 40.dp.toPx() })
        ProfileAvatarBadge(
            avatar = profile.avatar,
            size = 200.dp,
            life = null,
            modifier = Modifier.offset(y = (-40).dp).graphicsLayer {
                val t = progress()
                val start = from ?: return@graphicsLayer
                val scale = start.width / size.width + (1f - start.width / size.width) * t
                scaleX = scale
                scaleY = scale
                translationX = (start.center.x - middle.x) * (1f - t)
                translationY = (start.center.y - middle.y) * (1f - t)
            }
        )
        AnimatedVisibility(shown, enter = fadeIn(fade) + scaleIn(fade, initialScale = 0.8f), exit = fadeOut(fade), modifier = Modifier.offset(y = 110.dp)) {
            Text(
                stringResource(R.string.pf_hey, profile.name),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Black,
                color = color,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
        }
    }
}

@Composable
internal fun PinPage(
    gate: Gate,
    shown: Boolean,
    check: suspend (String) -> PinAnswer,
    onAccepted: () -> Unit,
    onForgot: (() -> Unit)?,
    onBackProgress: (Float) -> Unit,
    onBackCancelled: () -> Unit,
    onClose: () -> Unit
) {
    val fade = ExpressiveMotion.finiteEffectsSpec()
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(shown) { visible = shown }
    PredictiveBackHandler(enabled = shown) { progress ->
        try {
            progress.collect { onBackProgress(it.progress) }
            onClose()
        } catch (cancelled: CancellationException) {
            onBackCancelled()
            throw cancelled
        }
    }
    AnimatedVisibility(visible, enter = fadeIn(fade) + scaleIn(fade, initialScale = 0.92f), exit = fadeOut(fade)) {
        Box(Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp), contentAlignment = Alignment.Center) {
            PinPad(
                title = if (gate is Gate.KidsLock) stringResource(R.string.st_kids_lock_enter) else stringResource(R.string.pin_for_name, gate.from.name),
                avatar = gate.from.avatar,
                onColor = true,
                check = check,
                onAccepted = onAccepted,
                onCancel = onClose,
                onForgot = onForgot
            )
        }
    }
}
