package `in`.iambhvsh.haze.presentation.profiles

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.domain.model.Profile
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import `in`.iambhvsh.haze.ui.theme.ExpressiveShapes
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

@Composable
internal fun KidsLabel() {
    Surface(shape = ExpressiveShapes.small, color = MaterialTheme.colorScheme.tertiaryContainer) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)) {
            Icon(Icons.Default.ChildCare, contentDescription = null, modifier = Modifier.size(14.dp))
            Text(stringResource(R.string.pf_kids), style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(start = 4.dp))
        }
    }
}

/**
 * The active profile's avatar in the Home top bar. Tap switches profile; on a kids profile it
 * takes a [KIDS_HOLD_MS] hold instead (a ring fills while holding), so children stay in.
 */
@Composable
fun ProfileSwitchButton(
    profile: Profile?,
    onSwitch: () -> Unit,
    onKidsTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var holding by remember { mutableStateOf(false) }
    // The fill tracks the finger, so its duration stays tied to the hold even with
    // reduced motion; only the release snap goes instant.
    val reducedHold = ExpressiveMotion.reducedMotion()
    val progress by animateFloatAsState(
        targetValue = if (holding) 1f else 0f,
        animationSpec = if (reducedHold && !holding) snap() else tween(if (holding) KIDS_HOLD_MS.toInt() else 150),
        label = "kidsHold"
    )
    val isKids = profile?.isKids == true
    val label = when {
        profile == null -> stringResource(R.string.st_profiles)
        isKids -> stringResource(R.string.pf_kids_tile_desc, profile.name)
        else -> stringResource(R.string.pf_profile_tile_desc, profile.name)
    }
    val exitKidsLabel = stringResource(R.string.pf_exit_kids)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(48.dp)
            .clip(ExpressiveShapes.extraLarge)
            .semantics {
                contentDescription = label
                if (isKids) onLongClick(exitKidsLabel) { onSwitch(); true }
            }
            .then(
                if (isKids) {
                    Modifier.pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown()
                            holding = true
                            var job: Job? = null
                            job = scope.launch {
                                delay(KIDS_HOLD_MS.milliseconds)
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                holding = false
                                onSwitch()
                            }
                            val up = waitForUpOrCancellation()
                            if (job.isActive) {
                                job.cancel()
                                holding = false
                                if (up != null) onKidsTap()
                            }
                        }
                    }
                } else {
                    Modifier.clickable(role = Role.Button, onClick = onSwitch)
                }
            )
    ) {
        if (progress > 0f) {
            CircularProgressIndicator(progress = { progress }, modifier = Modifier.size(44.dp), strokeWidth = 3.dp)
        }
        ProfileAvatarBadge(profile?.avatar.orEmpty(), size = SmallAvatar)
    }
}

/** How long a kids profile's avatar must be held to leave it. */
const val KIDS_HOLD_MS = 1_500L
