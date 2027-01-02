@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.player.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.presentation.player.components.settings.PlayerSettingsActions
import `in`.iambhvsh.haze.presentation.player.components.settings.PlayerSettingsModel
import `in`.iambhvsh.haze.presentation.player.components.settings.PlayerSettingsPage
import `in`.iambhvsh.haze.presentation.player.components.settings.audioPage
import `in`.iambhvsh.haze.presentation.player.components.settings.captionsPage
import `in`.iambhvsh.haze.presentation.player.components.settings.episodesPage
import `in`.iambhvsh.haze.presentation.player.components.settings.mainPage
import `in`.iambhvsh.haze.presentation.player.components.settings.qualityPage
import `in`.iambhvsh.haze.presentation.player.components.settings.sleepPage
import `in`.iambhvsh.haze.presentation.player.components.settings.speedPage
import `in`.iambhvsh.haze.presentation.player.components.settings.subtitlesPage
import `in`.iambhvsh.haze.presentation.player.components.settings.volumeBoostPage
import `in`.iambhvsh.haze.presentation.player.components.sources.sourcesPage

@Composable
fun PlayerSettingsHost(
    visible: Boolean,
    isFullscreen: Boolean,
    initialPage: PlayerSettingsPage,
    model: PlayerSettingsModel,
    actions: PlayerSettingsActions,
    onDismiss: () -> Unit,
    tvControls: Boolean = false
) {
    PlayerPanelHost(
        visible = visible,
        isFullscreen = isFullscreen,
        onDismiss = onDismiss,
        tvControls = tvControls
    ) { listModifier, onClose ->
        if (tvControls) SettingsContent(
            initialPage = initialPage,
            model = model,
            actions = actions,
            onClose = onClose,
            onDismiss = onDismiss,
            listModifier = listModifier
        ) else TouchSettings(
            initialPage = initialPage,
            model = model,
            actions = actions,
            onClose = onClose,
            onDismiss = onDismiss,
            listModifier = listModifier
        )
    }
}

@Composable
private fun ColumnScope.SettingsContent(
    initialPage: PlayerSettingsPage,
    model: PlayerSettingsModel,
    actions: PlayerSettingsActions,
    onClose: (() -> Unit)?,
    onDismiss: () -> Unit,
    listModifier: Modifier
) {
    var page by remember(initialPage) { mutableStateOf(initialPage) }
    val sourceFilter = rememberSourceFilter()
    val sourceActions = remember(actions, onDismiss) {
        SourcesPageActions(
            onSelect = { server ->
                actions.sources.onSelect(server)
                onDismiss()
            },
            onRetry = actions.sources.onRetry,
            onDownload = actions.sources.onDownload
        )
    }
    val goHome = { page = PlayerSettingsPage.MAIN }
    BackHandler(enabled = page != PlayerSettingsPage.MAIN, onBack = goHome)

    PanelHeader(
        title = stringResource(page.titleRes),
        subtitle = if (page == PlayerSettingsPage.SOURCES) sourcesStatus(model.serversState) else null,
        onClose = onClose,
        onBack = goHome.takeIf { page != PlayerSettingsPage.MAIN },
        actions = {
            if (page == PlayerSettingsPage.SOURCES) SourcesRefreshAction(model.serversState, actions.sources.onRetry)
        }
    )

    AnimatedContent(
        targetState = page,
        transitionSpec = {
            val forward = targetState != PlayerSettingsPage.MAIN
            (slideInHorizontally { if (forward) it / 3 else -it / 3 } + fadeIn()) togetherWith
                (slideOutHorizontally { if (forward) -it / 3 else it / 3 } + fadeOut()) using
                SizeTransform(clip = false)
        },
        label = "SettingsPage",
        modifier = listModifier
    ) { current ->
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
        ) {
            when (current) {
                PlayerSettingsPage.MAIN -> mainPage(model, actions, onNavigate = { page = it })
                PlayerSettingsPage.SOURCES -> sourcesPage(model.serversState, sourceFilter, sourceActions)
                PlayerSettingsPage.AUDIO -> audioPage(model, actions, sourceActions, onDone = goHome)
                PlayerSettingsPage.VOLUME_BOOST -> volumeBoostPage(model, actions)
                PlayerSettingsPage.QUALITY -> qualityPage(
                    model = model,
                    actions = actions,
                    onDone = goHome,
                    onOpenSources = { page = PlayerSettingsPage.SOURCES }
                )
                PlayerSettingsPage.SPEED -> speedPage(model, actions)
                PlayerSettingsPage.SUBTITLES -> subtitlesPage(model, actions, onDone = goHome)
                PlayerSettingsPage.CAPTIONS -> captionsPage(model, actions)
                PlayerSettingsPage.SLEEP -> sleepPage(model, actions, onDone = goHome)
                PlayerSettingsPage.EPISODES -> episodesPage(model, onSelect = { episode ->
                    actions.onEpisodeSelected(episode)
                    onDismiss()
                })
            }
        }
    }
}
