@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.player.components.exo

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.presentation.player.session.StreamConnection
import `in`.iambhvsh.haze.ui.theme.ExpressiveShapes
import `in`.iambhvsh.haze.presentation.player.components.CaptionReplayPill
import `in`.iambhvsh.haze.presentation.player.components.PlayerNote
import `in`.iambhvsh.haze.presentation.player.components.settings.SubtitleLoadingState

@Composable
internal fun BoxScope.SpeedBoostPill(
    visible: Boolean,
    boostSpeed: Float
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier
            .align(Alignment.TopCenter)
            .padding(top = 24.dp)
    ) {
        FeedbackPill(shape = ExpressiveShapes.extraLarge, color = Color.Black.copy(alpha = 0.62f)) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.FastForward, contentDescription = null, modifier = Modifier.size(20.dp))
                Text(
                    // The rate the hold is actually running at, which a slide changes.
                    text = formatBoostRate(boostSpeed),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
internal fun BoxScope.CaptionReplayOverlay(
    visible: Boolean,
    areControlsVisible: Boolean,
    touchHeaderHeight: Dp,
    state: SubtitleLoadingState,
    onKeep: () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier
            .align(Alignment.TopCenter)
            .padding(top = if (areControlsVisible) touchHeaderHeight + 8.dp else 20.dp)
    ) {
        CaptionReplayPill(
            state = state,
            onKeep = onKeep
        )
    }
}

@Composable
internal fun BoxScope.ConnectionNoteOverlays(
    connection: StreamConnection,
    isInPictureInPicture: Boolean,
    areControlsVisible: Boolean,
    touchHeaderHeight: Dp,
    offerLighter: Boolean,
    lighterLabel: String?,
    dpadControls: Boolean,
    isLocked: Boolean,
    captionReplayActive: Boolean,
    onUseLighter: () -> Unit
) {
    val noteTop = if (areControlsVisible) touchHeaderHeight + 8.dp else 20.dp
    AnimatedVisibility(
        visible = connection == StreamConnection.OFFLINE && !isInPictureInPicture,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.align(Alignment.TopCenter).padding(horizontal = 16.dp).padding(top = noteTop)
    ) {
        PlayerNote(Icons.Default.WifiOff, stringResource(R.string.player_waiting_for_internet))
    }

    // Phones and tablets: the remote has the quality button one press away.
    AnimatedVisibility(
        visible = offerLighter && lighterLabel != null && connection == StreamConnection.FINE &&
            !dpadControls && !isLocked && !isInPictureInPicture && !captionReplayActive,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.align(Alignment.TopCenter).padding(horizontal = 16.dp).padding(top = noteTop)
    ) {
        PlayerNote(
            icon = Icons.Default.NetworkCheck,
            text = stringResource(R.string.player_slow_connection),
            action = stringResource(R.string.player_switch_to_quality, lighterLabel.orEmpty()),
            onAction = onUseLighter
        )
    }
}

@Composable
internal fun BoxScope.BufferingOverlay(
    visible: Boolean,
    sourceLabel: String?
) {
    // Buffering indicator overlay -- drawn AFTER controls so it renders on top
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.align(Alignment.Center)
    ) {
        Box(contentAlignment = Alignment.Center) {
            FeedbackPill(shape = ExpressiveShapes.large, color = Color.Black.copy(alpha = 0.72f)) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LoadingIndicator(modifier = Modifier.size(32.dp))
                    Column {
                        Text(
                            stringResource(R.string.player_connecting),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        sourceLabel?.let {
                            Text(
                                it,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.7f)
                            )
                        }
                    }
                }
            }
        }
    }
}
