@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.profiles

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.domain.model.Profile
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import `in`.iambhvsh.haze.presentation.components.rememberBackPeek
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

/** Profile picker grid; [onBack] is null when a selection is required before proceeding. */
@Composable
fun WhoIsWatchingScreen(
    profiles: List<Profile>,
    activeId: Long?,
    locked: Boolean,
    viewModel: ProfilesViewModel,
    onSelect: (Profile) -> Unit,
    onManage: () -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null
) {
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val still = ExpressiveMotion.reducedMotion()
    val latestSelect by rememberUpdatedState(onSelect)

    // Kids lock guards leaving a kids profile for an un-PIN'd profile or managing profiles.
    val hasKidsLock by viewModel.hasKidsLock.collectAsState()
    val active = profiles.firstOrNull { it.id == activeId }
    val kidsLocked = hasKidsLock && active?.isKids == true

    var gate by remember { mutableStateOf<Gate?>(null) }
    val grow = remember { Animatable(0f) }
    val growSpec = if (still) snap<Float>() else tween(460, easing = FastOutSlowInEasing)
    var root by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val faces = remember { mutableStateMapOf<Long, Rect>() }

    fun open(next: Gate) {
        if (gate != null) return
        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
        gate = next
        scope.launch {
            grow.animateTo(1f, growSpec)
            if (next is Gate.Open) {
                // Long enough to read a name, short enough not to be waited for.
                if (!still) delay(160.milliseconds)
                latestSelect(next.from)
            }
        }
    }

    fun close() {
        scope.launch {
            grow.animateTo(0f, growSpec)
            gate = null
        }
    }

    var forgot by remember { mutableStateOf(false) }
    var adding by remember { mutableStateOf(false) }

    fun enter(passed: Gate) {
        if (passed is Gate.KidsLock) passed.then() else onSelect(passed.from)
        if (passed is Gate.OwnPin) passed.then()
    }

    fun guarded(action: () -> Unit, otherwise: () -> Unit) {
        if (kidsLocked) open(Gate.KidsLock(active, action)) else otherwise()
    }

    // Nobody to choose between, so it starts at the PIN.
    LaunchedEffect(profiles.size) {
        val only = profiles.singleOrNull()
        if (locked && only?.hasPin == true && gate == null) {
            gate = Gate.OwnPin(only)
            grow.snapTo(1f)
        }
    }

    val peek = rememberBackPeek(enabled = gate == null && onBack != null) { onBack?.invoke() }

    val background = MaterialTheme.colorScheme.background
    val glow = avatarColors((active ?: profiles.firstOrNull())?.avatar).first
    Box(
        modifier
            .fillMaxSize()
            .then(peek)
            .background(background)
            .background(Brush.verticalGradient(0f to glow.copy(alpha = 0.55f), 0.6f to glow.copy(alpha = 0f)))
            // Nothing behind the picker takes a touch that misses a face.
            .pointerInput(Unit) { detectTapGestures { } }
            .onGloballyPositioned { root = it }
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 16.dp)
        ) {
            WatchingFaceGrid(
                profiles = profiles,
                activeId = activeId,
                openingId = (gate as? Gate.Open)?.from?.id,
                onPlaced = { id, face -> root?.takeIf { it.isAttached }?.let { faces[id] = it.localBoundingBoxOf(face) } },
                onProfileClick = { profile ->
                    when {
                        profile.hasPin && (locked || profile.id != activeId) -> open(Gate.OwnPin(profile))
                        profile.isKids || profile.id == activeId -> open(Gate.Open(profile))
                        else -> guarded(action = { onSelect(profile) }) { open(Gate.Open(profile)) }
                    }
                },
                modifier = Modifier.weight(1f)
            )
            FilledTonalButton(
                onClick = {
                    guarded(action = onManage) {
                        if (locked && active != null) open(Gate.OwnPin(active, then = onManage)) else onManage()
                    }
                },
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier.padding(top = 8.dp, bottom = 20.dp).heightIn(min = 52.dp)
            ) {
                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.st_manage_profiles), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
        }

        gate?.let { current ->
            WatchingGateOverlay(
                current = current,
                origin = faces[current.from.id],
                grow = { grow.value },
                shown = grow.targetValue == 1f,
                kidsLocked = kidsLocked,
                forgot = forgot,
                viewModel = viewModel,
                onAccepted = {
                    forgot = false
                    enter(current)
                },
                onForgot = { forgot = true },
                onDismissForgot = { forgot = false },
                onNewProfile = {
                    forgot = false
                    adding = true
                },
                onBackProgress = { held -> if (!still) scope.launch { grow.snapTo(1f - 0.45f * held) } },
                onBackCancelled = { scope.launch { grow.animateTo(1f, growSpec) } },
                onClose = ::close
            )
        }
        if (adding) ProfileEditorSheet(
            initial = null,
            onPickPhoto = viewModel::addPhoto,
            onSave = { name, avatar, kids ->
                adding = false
                viewModel.create(name, avatar, kids) { latestSelect(it) }
            },
            onDismiss = { adding = false }
        )
    }
}
