@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.player.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.mediarouter.media.MediaRouteSelector
import androidx.mediarouter.media.MediaRouter
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import `in`.iambhvsh.haze.presentation.components.squish
import `in`.iambhvsh.haze.presentation.player.session.CastStatus
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.seconds
import `in`.iambhvsh.haze.presentation.player.components.cast.LittleTv
import `in`.iambhvsh.haze.presentation.player.components.cast.LookingForTvs
import `in`.iambhvsh.haze.presentation.player.components.cast.SheetTitle
import `in`.iambhvsh.haze.presentation.player.components.cast.Tip

/** Scans for Cast receivers while open and stays visible until the selected TV responds. */
@Composable
fun CastDeviceSheet(
    selector: MediaRouteSelector?,
    status: CastStatus,
    onStopCasting: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val router = remember(context) { MediaRouter.getInstance(context.applicationContext) }
    var routes by remember { mutableStateOf<List<MediaRouter.RouteInfo>>(emptyList()) }

    DisposableEffect(selector) {
        if (selector == null) return@DisposableEffect onDispose {}
        fun refresh() {
            routes = router.routes.filter { !it.isDefault && !it.isBluetooth && it.isEnabled && it.matchesSelector(selector) }
        }
        val callback = object : MediaRouter.Callback() {
            override fun onRouteAdded(router: MediaRouter, route: MediaRouter.RouteInfo) = refresh()
            override fun onRouteRemoved(router: MediaRouter, route: MediaRouter.RouteInfo) = refresh()
            override fun onRouteChanged(router: MediaRouter, route: MediaRouter.RouteInfo) = refresh()
            override fun onRouteSelected(router: MediaRouter, route: MediaRouter.RouteInfo, reason: Int) = refresh()
        }
        router.addCallback(selector, callback, MediaRouter.CALLBACK_FLAG_PERFORM_ACTIVE_SCAN)
        refresh()
        onDispose { router.removeCallback(callback) }
    }

    var waitingFor by remember { mutableStateOf<Pair<String, String>?>(null) }
    var unreachable by remember { mutableStateOf<String?>(null) }
    var wasConnecting by remember { mutableStateOf(false) }
    val latestDismiss by rememberUpdatedState(onDismiss)
    LaunchedEffect(status, waitingFor) {
        val waiting = waitingFor ?: return@LaunchedEffect
        when {
            status.isCasting -> {
                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                latestDismiss()
            }
            status.connecting -> wasConnecting = true
            else -> {
                // Shorter grace period after connecting started; longer if it never started.
                delay(if (wasConnecting) 2.seconds else 15.seconds)
                haptics.performHapticFeedback(HapticFeedbackType.Reject)
                unreachable = waiting.second
                waitingFor = null
                wasConnecting = false
            }
        }
    }

    // Phone only; TV never opens CastDeviceSheet.
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden, enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded))) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp)
                .animateContentSize(ExpressiveMotion.finiteSizeSpec())
        ) {
            if (status.isCasting) {
                LittleTv(artworkUrl = null, on = true, modifier = Modifier.width(200.dp).padding(vertical = 12.dp))
                SheetTitle(stringResource(R.string.player_playing_on, status.deviceName.orEmpty()))
                Tip(Icons.AutoMirrored.Filled.VolumeUp, stringResource(R.string.cast_volume_tip))
                Tip(Icons.Default.Wifi, stringResource(R.string.player_cast_phone_wifi))
                Button(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                        onStopCasting()
                        onDismiss()
                    },
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.padding(top = 20.dp).fillMaxWidth().heightIn(min = 60.dp)
                ) { Text(stringResource(R.string.action_stop_casting), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                return@Column
            }

            SheetTitle(stringResource(R.string.cast_where))
            unreachable?.let {
                Text(
                    stringResource(R.string.cast_unreachable, it),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(bottom = 12.dp).semantics { liveRegion = LiveRegionMode.Polite }
                )
            }
            if (routes.isEmpty()) LookingForTvs()
            else Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                routes.forEach { route ->
                    DeviceCard(
                        route,
                        connecting = waitingFor?.first == route.id || route.connectionState == MediaRouter.RouteInfo.CONNECTION_STATE_CONNECTING,
                        enabled = waitingFor == null
                    ) {
                        haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                        unreachable = null
                        waitingFor = route.id to route.name
                        router.selectRoute(route)
                    }
                }
            }
        }
    }
}

@Composable
private fun DeviceCard(route: MediaRouter.RouteInfo, connecting: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interaction,
        shape = RoundedCornerShape(32.dp),
        color = if (connecting) colors.primaryContainer else colors.surfaceContainerHighest,
        modifier = Modifier.fillMaxWidth().squish(interaction, 0.98f)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(14.dp)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(60.dp).clip(MaterialShapes.Cookie9Sided.toShape()).background(colors.primary)
            ) {
                if (connecting) LoadingIndicator(color = colors.onPrimary, modifier = Modifier.size(40.dp))
                else Icon(
                    if (route.deviceType == MediaRouter.RouteInfo.DEVICE_TYPE_TV) Icons.Default.Tv else Icons.Default.Cast,
                    contentDescription = null,
                    tint = colors.onPrimary
                )
            }
            Column(Modifier.weight(1f).padding(horizontal = 16.dp)) {
                Text(route.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                (if (connecting) stringResource(R.string.cast_connecting) else route.description)?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
