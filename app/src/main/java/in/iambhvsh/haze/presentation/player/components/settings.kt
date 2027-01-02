@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.player.components

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import `in`.iambhvsh.haze.presentation.player.components.settings.PlayerSettingsActions
import `in`.iambhvsh.haze.presentation.player.components.settings.PlayerSettingsModel
import `in`.iambhvsh.haze.presentation.player.components.settings.PlayerSettingsPage
import `in`.iambhvsh.haze.presentation.player.components.touch.BoardPage
import `in`.iambhvsh.haze.presentation.player.components.touch.EpisodesPage
import `in`.iambhvsh.haze.presentation.player.components.touch.LanguagePage
import `in`.iambhvsh.haze.presentation.player.components.touch.QualityPage
import `in`.iambhvsh.haze.presentation.player.components.touch.SleepPage
import `in`.iambhvsh.haze.presentation.player.components.touch.SpeedPage
import `in`.iambhvsh.haze.presentation.player.components.touch.SubtitleLookPage
import `in`.iambhvsh.haze.presentation.player.components.touch.SubtitlesPage
import `in`.iambhvsh.haze.presentation.player.components.touch.VolumePage

/**
 * Playback settings on a phone or tablet. The first page is a board of tiles that says how
 * everything stands, with whatever was changed from normal lit up; each opens a page made for that
 * one thing. A TV has its own list, in `PlayerSettingsSheet.kt`.
 */
@Composable
internal fun TouchSettings(
    initialPage: PlayerSettingsPage,
    model: PlayerSettingsModel,
    actions: PlayerSettingsActions,
    onClose: (() -> Unit)?,
    onDismiss: () -> Unit,
    listModifier: Modifier
) {
    var page by remember(initialPage) { mutableStateOf(initialPage) }
    val sourceFilter = rememberSourceFilter()
    // Picking a source switches the stream, so the panel gets out of the way.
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
    // How subtitles look is reached from the subtitles.
    val goBack = { page = if (page == PlayerSettingsPage.CAPTIONS) PlayerSettingsPage.SUBTITLES else PlayerSettingsPage.MAIN }
    BackHandler(enabled = page != PlayerSettingsPage.MAIN, onBack = goBack)

    TouchPanelHeader(
        title = stringResource(page.titleRes),
        subtitle = if (page == PlayerSettingsPage.SOURCES) sourcesStatus(model.serversState) else null,
        onBack = goBack.takeIf { page != PlayerSettingsPage.MAIN },
        onClose = onClose
    ) { if (page == PlayerSettingsPage.SOURCES) SourcesRefreshAction(model.serversState, actions.sources.onRetry) }

    val fade = ExpressiveMotion.finiteEffectsSpec()
    AnimatedContent(
        targetState = page,
        transitionSpec = { (fadeIn(fade) + scaleIn(fade, initialScale = 0.94f)) togetherWith fadeOut(fade) using SizeTransform(clip = false) },
        label = "Settings page",
        modifier = listModifier
    ) { current ->
        when (current) {
            PlayerSettingsPage.MAIN -> BoardPage(model, actions, onOpen = { page = it })
            PlayerSettingsPage.SOURCES -> TouchSourcesPage(model.serversState, sourceFilter, sourceActions)
            PlayerSettingsPage.AUDIO -> LanguagePage(model, actions, sourceActions, onDone = goHome)
            PlayerSettingsPage.VOLUME_BOOST -> VolumePage(model, actions)
            PlayerSettingsPage.QUALITY -> QualityPage(model, actions, onDone = goHome, onOpenSources = { page = PlayerSettingsPage.SOURCES })
            PlayerSettingsPage.SPEED -> SpeedPage(model, actions)
            PlayerSettingsPage.SUBTITLES -> SubtitlesPage(model, actions, onOpenLook = { page = PlayerSettingsPage.CAPTIONS })
            PlayerSettingsPage.CAPTIONS -> SubtitleLookPage(model.captionSettings, actions.onCaptionSettingsChange)
            PlayerSettingsPage.SLEEP -> SleepPage(model, actions)
            PlayerSettingsPage.EPISODES -> EpisodesPage(model) { episode ->
                actions.onEpisodeSelected(episode)
                onDismiss()
            }
        }
    }
}

internal val PagePadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp)

@Composable
internal fun TouchPanelHeader(
    title: String,
    subtitle: String?,
    onBack: (() -> Unit)?,
    onClose: (() -> Unit)?,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, bottom = 12.dp)
    ) {
        if (onBack != null) FilledTonalIconButton(onClick = onBack, shapes = IconButtonDefaults.shapes(), modifier = Modifier.padding(end = 8.dp).size(48.dp)) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
        }
        Column(Modifier.weight(1f).padding(start = if (onBack == null) 8.dp else 0.dp)) {
            Text(
                title,
                style = if (onBack == null) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Black,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() }
            )
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        actions()
        if (onClose != null) FilledTonalIconButton(onClick = onClose, shapes = IconButtonDefaults.shapes(), modifier = Modifier.size(48.dp)) {
            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.action_close))
        }
    }
}

@Composable
internal fun ScrollingPage(spacing: Int = 8, content: @Composable ColumnScope.() -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(spacing.dp),
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(PagePadding),
        content = content
    )
}

// region The board
