package `in`.iambhvsh.haze.presentation.player

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.data.local.dao.CustomListSummary
import `in`.iambhvsh.haze.data.remote.model.AnimeDetailsDto
import `in`.iambhvsh.haze.presentation.lists.AddToListSheet
import `in`.iambhvsh.haze.presentation.player.components.CastDeviceSheet
import `in`.iambhvsh.haze.presentation.player.session.CastStatus

@Composable
internal fun BoxScope.PlayerLayoutOverlays(
    showListSheet: Boolean,
    showCastSheet: Boolean,
    mediaDetails: AnimeDetailsDto?,
    isSaved: Boolean,
    saveLists: List<CustomListSummary>,
    memberOf: Set<Long>,
    castStatus: CastStatus,
    snackbarHostState: SnackbarHostState,
    viewModel: PlayerViewModel,
    onShowListSheet: (Boolean) -> Unit,
    onShowCastSheet: (Boolean) -> Unit
) {
    val listTitle = mediaDetails?.name
    if (showListSheet && listTitle != null) {
        AddToListSheet(
            titleName = listTitle,
            lists = saveLists,
            memberOf = memberOf,
            isInWatchLater = isSaved,
            onToggleWatchLater = viewModel::toggleSaved,
            onToggleList = viewModel::setInList,
            onCreateList = viewModel::createListWithTitle,
            onDismiss = { onShowListSheet(false) }
        )
    }

    if (showCastSheet) {
        CastDeviceSheet(
            selector = viewModel.castRouteSelector,
            status = castStatus,
            onStopCasting = viewModel::stopCasting,
            onDismiss = { onShowCastSheet(false) }
        )
    }

    SnackbarHost(
        hostState = snackbarHostState,
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 16.dp)
    )
}
