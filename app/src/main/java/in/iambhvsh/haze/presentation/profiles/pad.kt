package `in`.iambhvsh.haze.presentation.profiles

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.utf16CodePoint
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.settings.ProfilePin
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

/**
 * Asks for a PIN with big round keys, beside each other on a wide, short window. A wrong one shakes
 * its head; too many count down until the keys work again. A real keyboard works too.
 *
 * @param onColor it sits on the profile's own colour rather than on a sheet.
 */
@Composable
internal fun PinPad(
    title: String,
    /** Whose PIN it is. Their face looks away while it is typed. */
    avatar: String?,
    onColor: Boolean,
    check: suspend (String) -> PinAnswer,
    onAccepted: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    /** Help for who can't remember it; null where there is none to give. */
    onForgot: (() -> Unit)? = null
) {
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val still = ExpressiveMotion.reducedMotion()
    val wrong = stringResource(R.string.pin_wrong)
    var pin by remember { mutableStateOf("") }
    var problem by remember { mutableStateOf<String?>(null) }
    var lockedFor by remember { mutableLongStateOf(0L) }
    var checking by remember { mutableStateOf(false) }
    val shake = remember { Animatable(0f) }
    val locked = lockedFor > 0
    val ready = !locked && !checking && ProfilePin.isValidPin(pin)

    LaunchedEffect(lockedFor) {
        if (lockedFor > 0) {
            delay(1.seconds)
            lockedFor -= 1
        }
    }

    fun type(digit: Char) {
        if (locked || checking || pin.length >= ProfilePin.MAX_LENGTH) return
        haptics.performHapticFeedback(HapticFeedbackType.KeyboardTap)
        pin += digit
        problem = null
    }

    fun erase(all: Boolean = false) {
        if (locked || checking || pin.isEmpty()) return
        haptics.performHapticFeedback(if (all) HapticFeedbackType.LongPress else HapticFeedbackType.KeyboardTap)
        pin = if (all) "" else pin.dropLast(1)
        problem = null
    }

    fun submit() {
        if (!ready) return
        checking = true
        scope.launch {
            val answer = check(pin)
            if (answer != PinAnswer.Accepted) pin = ""
            checking = false
            when (answer) {
                PinAnswer.Accepted -> {
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                    onAccepted()
                }
                is PinAnswer.Refused -> {
                    problem = answer.reason ?: wrong
                    haptics.performHapticFeedback(HapticFeedbackType.Reject)
                    if (!still) shake.animateTo(0f, keyframes {
                        durationMillis = 380
                        -14f at 50
                        12f at 120
                        -8f at 190
                        5f at 260
                    })
                }
                is PinAnswer.Locked -> {
                    problem = null
                    lockedFor = answer.seconds
                    haptics.performHapticFeedback(HapticFeedbackType.Reject)
                }
            }
        }
    }

    val keyboard = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { keyboard.requestFocus() } }
    val scheme = MaterialTheme.colorScheme
    val ink = if (onColor) scheme.onPrimaryContainer else scheme.onSurface
    val keyColor = if (onColor) scheme.surface.copy(alpha = 0.5f) else scheme.surfaceContainerHighest

    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .focusRequester(keyboard)
            .onKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                val typed = event.utf16CodePoint.toChar()
                when {
                    typed in '0'..'9' -> type(typed)
                    event.key == Key.Backspace -> erase()
                    event.key == Key.Enter || event.key == Key.NumPadEnter -> submit()
                    else -> return@onKeyEvent false
                }
                true
            }
            .focusable()
    ) {
        val beside = maxWidth > maxHeight && maxHeight < 560.dp
        val face = when {
            avatar == null -> 0.dp
            beside -> 84.dp
            maxHeight < 640.dp -> 72.dp
            else -> 112.dp
        }
        // What the face and the words above the keys need is taken off first.
        val key = if (beside) ((maxHeight - 30.dp) / 4).coerceIn(48.dp, 76.dp) else ((maxHeight - face - 262.dp) / 4).coerceIn(52.dp, 84.dp)

        val words: @Composable () -> Unit = {
            PinWords(title, avatar, face, pin, problem, locked, lockedFor, ink) { shake.value }
        }
        val keys: @Composable () -> Unit = {
            PinKeys(key, keyColor, ink, locked, pin.isNotEmpty(), ready, ::type, ::erase, ::submit)
        }
        val cancel: @Composable () -> Unit = {
            PinCancelRow(ink, onCancel, onForgot)
        }

        if (beside) Row(verticalAlignment = Alignment.CenterVertically) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                words()
                cancel()
            }
            Spacer(Modifier.width(48.dp))
            keys()
        } else Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.verticalScroll(rememberScrollState())) {
            words()
            Spacer(Modifier.height(16.dp))
            keys()
            cancel()
        }
    }
}
