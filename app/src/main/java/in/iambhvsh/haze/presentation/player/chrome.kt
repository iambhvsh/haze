package `in`.iambhvsh.haze.presentation.player

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.data.local.entity.DownloadEntity
import `in`.iambhvsh.haze.data.remote.model.AnimeDetailsDto
import `in`.iambhvsh.haze.data.remote.model.EpisodeDto
import `in`.iambhvsh.haze.domain.model.VideoServer
import `in`.iambhvsh.haze.domain.model.WatchProgress
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import `in`.iambhvsh.haze.presentation.player.components.PlayerInfoPanel
import `in`.iambhvsh.haze.presentation.player.components.PlayerInfoSections
import `in`.iambhvsh.haze.presentation.player.components.UpNextOverlay
import `in`.iambhvsh.haze.presentation.player.components.moments.UpNextTakeover

/**
 * How far into a title a resume has to be before the chip offers to start over. A few seconds in is
 * not a decision the viewer made, and a chip for it would only be in the way.
 */
internal const val RESUME_CHIP_MIN_MS = 15_000L

@Composable
internal fun BoxScope.PlayerUpNextSection(
    target: NextEpisodeTarget,
    season: Int,
    fallbackArt: String?,
    tvControls: Boolean,
    isFullscreen: Boolean,
    onPlayNext: () -> Unit,
    onCancel: () -> Unit
) {
    // Composed after the player's own handler, so Back dismisses this first.
    BackHandler { onCancel() }
    if (tvControls) {
        UpNextOverlay(
            target = target,
            onPlayNow = onPlayNext,
            onCancel = onCancel,
            autoAdvance = false,
            dpadControls = true,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(if (isFullscreen) 32.dp else 12.dp)
        )
    } else {
        UpNextTakeover(
            target = target,
            sameSeason = target.season == season,
            fallbackArt = fallbackArt,
            onPlayNow = onPlayNext,
            onCancel = onCancel
        )
    }
}

@Composable
internal fun PlayerInfoSection(
    visible: Boolean,
    modifier: Modifier,
    mediaType: String,
    season: Int,
    episode: Int,
    details: AnimeDetailsDto?,
    currentEpisode: EpisodeDto?,
    seasonEpisodes: List<EpisodeDto>,
    isLoadingEpisodes: Boolean,
    episodeProgress: Map<Pair<Int, Int>, WatchProgress>,
    nextEpisode: NextEpisodeTarget?,
    download: DownloadEntity?,
    canDownload: Boolean,
    isSaved: Boolean,
    onPlayEpisode: (season: Int, episode: Int) -> Unit,
    onDownload: () -> Unit,
    onRemoveDownload: () -> Unit,
    onSave: () -> Unit,
    onOpenDetails: () -> Unit,
    onOpenTitle: (id: Int, mediaType: String) -> Unit,
    sections: PlayerInfoSections
) {
    val infoFade = ExpressiveMotion.finiteEffectsSpec()
    val infoSlide = ExpressiveMotion.finiteSpatialSpec()
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(infoFade) + slideInVertically(infoSlide) { it / 4 },
        exit = fadeOut(infoFade) + slideOutVertically(infoSlide) { it / 4 }
    ) {
        PlayerInfoPanel(
            mediaType = mediaType,
            season = season,
            episode = episode,
            details = details,
            currentEpisode = currentEpisode,
            seasonEpisodes = seasonEpisodes,
            isLoadingEpisodes = isLoadingEpisodes,
            episodeProgress = episodeProgress,
            nextEpisode = nextEpisode,
            download = download,
            canDownload = canDownload,
            isSaved = isSaved,
            onPlayEpisode = onPlayEpisode,
            onDownload = onDownload,
            onRemoveDownload = onRemoveDownload,
            onSave = onSave,
            onOpenDetails = onOpenDetails,
            onOpenTitle = onOpenTitle,
            sections = sections
        )
    }
}
