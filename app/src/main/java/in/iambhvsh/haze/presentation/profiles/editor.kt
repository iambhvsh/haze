@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.profiles

import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.domain.model.Profile
import `in`.iambhvsh.haze.domain.model.ProfilePicture
import `in`.iambhvsh.haze.domain.model.StreamFace
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import `in`.iambhvsh.haze.presentation.components.SeedTheme

private enum class EditorPage { PROFILE, NEW_PIN, SAME_PIN }

@Composable
internal fun ProfileEditorSheet(
    initial: Profile?,
    onPickPhoto: suspend (Uri) -> String?,
    onSave: (name: String, avatar: String, isKids: Boolean) -> Unit,
    onDismiss: () -> Unit,
    onSavePin: (String) -> Unit = {},
    onRemovePin: () -> Unit = {},
    onDelete: (() -> Unit)? = null
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var picture by remember { mutableStateOf(initial?.let { ProfilePicture.decode(it.avatar) } ?: ProfilePicture(StreamFace.random())) }
    var isKids by remember { mutableStateOf(initial?.isKids ?: false) }
    var hasPin by remember { mutableStateOf(initial?.hasPin ?: false) }
    var page by remember { mutableStateOf(EditorPage.PROFILE) }
    var firstPin by remember { mutableStateOf("") }
    val mismatch = stringResource(R.string.pin_mismatch)
    val fade = ExpressiveMotion.finiteEffectsSpec()

    SeedTheme(picture.face.colors.accent) {
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = rememberBottomSheetState(
                initialValue = SheetValue.Hidden,
                enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
            ),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            AnimatedContent(page, transitionSpec = { fadeIn(fade) togetherWith fadeOut(fade) }, label = "Editor page") { shown ->
                when (shown) {
                    EditorPage.PROFILE -> Column(Modifier.fillMaxWidth().navigationBarsPadding().imePadding()) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f, fill = false).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp)
                        ) {
                            Text(
                                stringResource(if (initial == null) R.string.st_new_profile else R.string.st_edit_profile),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.semantics { heading() }
                            )
                            LivePicture(picture)
                            PhotoButtons(picture, onPickPhoto, onChange = { picture = it })
                            OutlinedTextField(
                                value = name,
                                onValueChange = { name = it.take(24) },
                                label = { Text(stringResource(R.string.pf_name)) },
                                singleLine = true,
                                shape = RoundedCornerShape(24.dp),
                                textStyle = MaterialTheme.typography.titleLarge,
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                                modifier = Modifier.fillMaxWidth()
                            )
                            FaceMaker(picture, onChange = { picture = it }, Modifier.padding(top = 16.dp))
                            Surface(color = MaterialTheme.colorScheme.surfaceContainerHighest, shape = RoundedCornerShape(28.dp), modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
                                EditorRow(
                                    icon = { Icon(Icons.Default.ChildCare, contentDescription = null) },
                                    title = stringResource(R.string.pf_kids_profile),
                                    detail = stringResource(R.string.pf_kids_hint),
                                    modifier = Modifier.toggleable(isKids, role = Role.Switch) { isKids = it }
                                ) { Switch(checked = isKids, onCheckedChange = null) }
                            }
                            if (initial != null) Surface(color = MaterialTheme.colorScheme.surfaceContainerHighest, shape = RoundedCornerShape(28.dp), modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                                EditorRow(
                                    icon = { Icon(Icons.Default.Lock, contentDescription = null) },
                                    title = stringResource(if (hasPin) R.string.pin_on else R.string.pf_pin_off),
                                    detail = stringResource(R.string.pf_pin_hint)
                                ) {
                                    if (hasPin) TextButton(onClick = { hasPin = false; onRemovePin() }) { Text(stringResource(R.string.pin_remove)) }
                                    else FilledTonalButton(onClick = { page = EditorPage.NEW_PIN }, shapes = ButtonDefaults.shapes()) { Text(stringResource(R.string.pin_set)) }
                                }
                            }
                            if (onDelete != null) TextButton(
                                onClick = onDelete,
                                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier.padding(top = 8.dp).heightIn(min = 48.dp)
                            ) { Text(stringResource(R.string.pf_delete_this)) }
                        }
                        Button(
                            onClick = { onSave(name.trim(), picture.encode(), isKids) },
                            enabled = name.isNotBlank(),
                            shapes = ButtonDefaults.shapes(),
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp).heightIn(min = 60.dp)
                        ) { Text(stringResource(R.string.action_save), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                    }
                    EditorPage.NEW_PIN, EditorPage.SAME_PIN -> Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxWidth().heightIn(max = 640.dp).navigationBarsPadding().padding(horizontal = 24.dp, vertical = 8.dp)
                    ) {
                        PinPad(
                            title = stringResource(if (shown == EditorPage.NEW_PIN) R.string.pin_enter_new else R.string.pin_confirm),
                            avatar = picture.encode(),
                            onColor = false,
                            check = { pin ->
                                when {
                                    shown == EditorPage.NEW_PIN -> { firstPin = pin; PinAnswer.Accepted }
                                    pin == firstPin -> PinAnswer.Accepted
                                    else -> PinAnswer.Refused(mismatch)
                                }
                            },
                            onAccepted = {
                                if (shown == EditorPage.NEW_PIN) page = EditorPage.SAME_PIN
                                else { hasPin = true; onSavePin(firstPin); page = EditorPage.PROFILE }
                            },
                            onCancel = { page = EditorPage.PROFILE }
                        )
                    }
                }
            }
        }
    }
}
