@file:OptIn(ExperimentalMaterial3Api::class)

package `in`.iambhvsh.haze.presentation.settings.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import `in`.iambhvsh.haze.presentation.player.components.touch.ChoiceCard
import `in`.iambhvsh.haze.presentation.profiles.PinAnswer
import `in`.iambhvsh.haze.presentation.profiles.PinPad

/** One answer from a long list, such as a language. Opens at the one in use. */
@Composable
internal fun <T> PickerSheet(title: String, options: List<Pair<T, String>>, current: T, onSelect: (T) -> Unit, onDismiss: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
        )
    ) {
        SheetHeading(title)
        val start = (options.indexOfFirst { it.first == current } - 2).coerceAtLeast(0)
        LazyColumn(
            state = rememberLazyListState(start),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            modifier = Modifier.navigationBarsPadding().selectableGroup()
        ) {
            itemsIndexed(options) { index, (value, label) ->
                ChoiceCard(
                    title = label,
                    selected = value == current,
                    first = index == 0,
                    last = index == options.lastIndex,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                        onSelect(value)
                    }
                )
            }
        }
    }
}

@Composable
private fun SheetHeading(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Black,
        modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 16.dp).semantics { heading() }
    )
}

private enum class LockPage { ON, NEW_PIN, SAME_PIN }

/**
 * Sets the parental PIN, typed twice, or changes or removes the one there is. It is asked for
 * before a kids profile can switch to one without its own PIN, or manage profiles.
 */
@Composable
internal fun KidsLockSheet(hasLock: Boolean, avatar: String?, onSet: (String) -> Unit, onRemove: () -> Unit, onDismiss: () -> Unit) {
    var page by remember { mutableStateOf(if (hasLock) LockPage.ON else LockPage.NEW_PIN) }
    var first by remember { mutableStateOf("") }
    val mismatch = stringResource(R.string.pin_mismatch)
    val fade = ExpressiveMotion.finiteEffectsSpec()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
        )
    ) {
        AnimatedContent(page, transitionSpec = { fadeIn(fade) togetherWith fadeOut(fade) }, label = "Kids lock") { shown ->
            if (shown == LockPage.ON) Column(Modifier.navigationBarsPadding().padding(bottom = 24.dp)) {
                SheetHeading(stringResource(R.string.st_kids_lock))
                Text(stringResource(R.string.st_kids_lock_on_body), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(horizontal = 24.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 24.dp)) {
                    FilledTonalButton(onClick = onRemove, shapes = ButtonDefaults.shapes(), modifier = Modifier.weight(1f).heightIn(min = 56.dp)) {
                        Text(stringResource(R.string.st_kids_lock_turn_off), fontWeight = FontWeight.Bold)
                    }
                    Button(onClick = { page = LockPage.NEW_PIN }, shapes = ButtonDefaults.shapes(), modifier = Modifier.weight(1f).heightIn(min = 56.dp)) {
                        Text(stringResource(R.string.st_kids_lock_change), fontWeight = FontWeight.Bold)
                    }
                }
            } else Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxWidth().heightIn(max = 640.dp).navigationBarsPadding().padding(horizontal = 24.dp, vertical = 8.dp)
            ) {
                PinPad(
                    title = stringResource(if (shown == LockPage.NEW_PIN) R.string.pin_enter_new else R.string.pin_confirm),
                    avatar = avatar,
                    onColor = false,
                    check = { pin ->
                        when {
                            shown == LockPage.NEW_PIN -> {
                                first = pin
                                PinAnswer.Accepted
                            }
                            pin == first -> PinAnswer.Accepted
                            else -> PinAnswer.Refused(mismatch)
                        }
                    },
                    onAccepted = { if (shown == LockPage.NEW_PIN) page = LockPage.SAME_PIN else onSet(first) },
                    onCancel = { if (hasLock) page = LockPage.ON else onDismiss() }
                )
            }
        }
    }
}
