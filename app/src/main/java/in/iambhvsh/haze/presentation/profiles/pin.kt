package `in`.iambhvsh.haze.presentation.profiles

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.settings.ProfilePin

/** What became of a PIN. */
internal sealed interface PinAnswer {
    data object Accepted : PinAnswer

    /** @param reason said under the dots; null for the usual "Wrong PIN". */
    class Refused(val reason: String?) : PinAnswer
    class Locked(val seconds: Long) : PinAnswer
}

@Composable
internal fun PinWords(
    title: String,
    avatar: String?,
    face: Dp,
    pin: String,
    problem: String?,
    locked: Boolean,
    lockedFor: Long,
    ink: Color,
    shake: () -> Float
) {
    val scheme = MaterialTheme.colorScheme
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.widthIn(max = 340.dp)) {
        if (avatar != null) ProfileAvatarBadge(
            avatar = avatar,
            size = face,
            mood = when {
                locked -> FaceMood.Dizzy
                problem != null -> FaceMood.Startled
                pin.isNotEmpty() -> FaceMood.EyesShut
                else -> null
            }
        )
        Text(
            title,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Black,
            color = ink,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp).semantics { heading() }
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(top = 20.dp).height(22.dp).graphicsLayer { translationX = shake().dp.toPx() }
        ) {
            // The shortest PIN's worth of places, and one more for each digit past it.
            repeat(maxOf(ProfilePin.MIN_LENGTH, pin.length)) { place -> PinDot(place < pin.length, ink) }
        }
        Text(
            text = if (locked) stringResource(R.string.pin_locked_seconds, lockedFor) else problem ?: stringResource(R.string.pin_hint_digits),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (locked || problem != null) FontWeight.Bold else FontWeight.Normal,
            color = if (locked || problem != null) scheme.error else ink.copy(alpha = 0.8f),
            textAlign = TextAlign.Center,
            // Announced when it goes wrong, not at every second of the countdown.
            modifier = Modifier.padding(top = 12.dp).heightIn(min = 28.dp)
                .semantics { if (!locked) liveRegion = LiveRegionMode.Polite }
        )
    }
}

@Composable
internal fun PinKeys(
    key: Dp,
    keyColor: Color,
    ink: Color,
    locked: Boolean,
    hasPin: Boolean,
    ready: Boolean,
    onDigit: (Char) -> Unit,
    onErase: (Boolean) -> Unit,
    onSubmit: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.alpha(if (locked) 0.4f else 1f)) {
        listOf("123", "456", "789").forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                row.forEach { digit -> PinKey(digit.toString(), key, keyColor, ink, !locked, onClick = { onDigit(digit) }) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            PinKey(
                stringResource(R.string.pin_backspace), key, Color.Transparent, ink, !locked && hasPin,
                icon = Icons.AutoMirrored.Filled.Backspace,
                onLongClick = { onErase(true) },
                onLongClickLabel = stringResource(R.string.pin_clear),
                onClick = { onErase(false) }
            )
            PinKey("0", key, keyColor, ink, !locked, onClick = { onDigit('0') })
            PinKey(stringResource(R.string.pin_submit), key, scheme.primary, scheme.onPrimary, ready, icon = Icons.Default.Check, onClick = onSubmit)
        }
    }
}

@Composable
internal fun PinCancelRow(ink: Color, onCancel: () -> Unit, onForgot: (() -> Unit)?) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = onCancel, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(R.string.action_cancel), color = ink, style = MaterialTheme.typography.titleSmall)
        }
        if (onForgot != null) TextButton(onClick = onForgot, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(R.string.pin_forgot), color = ink, style = MaterialTheme.typography.titleSmall)
        }
    }
}
