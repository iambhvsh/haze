@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.profiles

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.domain.model.Profile
import `in`.iambhvsh.haze.domain.model.ProfilePicture
import `in`.iambhvsh.haze.presentation.components.SeedTheme

@Composable
internal fun WatchingFaceGrid(
    profiles: List<Profile>,
    activeId: Long?,
    openingId: Long?,
    onPlaced: (Long, LayoutCoordinates) -> Unit,
    onProfileClick: (Profile) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val short = maxHeight < 420.dp
        val titleRoom = if (short) 64.dp else 128.dp
        val layout = remember(profiles.size, maxWidth, maxHeight) { faceLayout(profiles.size, maxWidth, maxHeight - titleRoom) }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
        ) {
            Text(
                text = stringResource(R.string.pf_who_watching),
                style = if (short) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .padding(top = if (short) 12.dp else 40.dp, bottom = if (short) 8.dp else 24.dp)
                    .semantics { heading() }
            )
            // Fills what the title leaves, so few profiles sit in the middle of it.
            Column(
                verticalArrangement = Arrangement.SpaceEvenly,
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.heightIn(min = this@BoxWithConstraints.maxHeight - titleRoom)
            ) {
                profiles.withIndex().chunked(layout.columns).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(FaceGap)) {
                        row.forEach { (index, profile) ->
                            FaceTile(
                                profile = profile,
                                size = layout.size,
                                selected = profile.id == activeId,
                                // Its picture is on its way to the middle.
                                away = openingId == profile.id,
                                order = index,
                                onPlaced = { face -> onPlaced(profile.id, face) },
                                onClick = { onProfileClick(profile) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun WatchingGateOverlay(
    current: Gate,
    origin: Rect?,
    grow: () -> Float,
    shown: Boolean,
    kidsLocked: Boolean,
    forgot: Boolean,
    viewModel: ProfilesViewModel,
    onAccepted: () -> Unit,
    onForgot: () -> Unit,
    onDismissForgot: () -> Unit,
    onNewProfile: () -> Unit,
    onBackProgress: (Float) -> Unit,
    onBackCancelled: () -> Unit,
    onClose: () -> Unit
) {
    val picture = remember(current) { ProfilePicture.decode(current.from.avatar) }
    SeedTheme(picture.face.colors.accent) {
        val colors = MaterialTheme.colorScheme
        GrowingShape(picture, colors.primaryContainer, origin, grow, Modifier.fillMaxSize())
        if (current is Gate.Open) Welcome(current.from, origin, grow, colors.onPrimaryContainer)
        else PinPage(
            gate = current,
            shown = shown,
            check = { pin ->
                (if (current is Gate.KidsLock) viewModel.checkKidsLock(pin) else viewModel.checkPin(current.from, pin)).toAnswer()
            },
            // The colour already covers the screen, so it goes straight in.
            onAccepted = onAccepted,
            onForgot = if (current is Gate.OwnPin) onForgot else null,
            onBackProgress = onBackProgress,
            onBackCancelled = onBackCancelled,
            onClose = onClose
        )
    }
    if (forgot) PinSheet(
        profile = current.from,
        viewModel = viewModel,
        forgotten = true,
        onOpened = onAccepted,
        onDismiss = onDismissForgot,
        // A new profile would be a way out of a kids one, so the parents' PIN goes first there.
        onNewProfile = if (kidsLocked) null else onNewProfile
    )
}
