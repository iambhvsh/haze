package `in`.iambhvsh.haze.presentation.details

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.images.TmdbImages
import `in`.iambhvsh.haze.data.local.entity.DownloadEntity
import `in`.iambhvsh.haze.data.remote.model.EpisodeDto
import `in`.iambhvsh.haze.domain.model.DownloadStatus
import `in`.iambhvsh.haze.domain.model.WatchProgress

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun EpisodeStill(episode: EpisodeDto, watched: Boolean, big: Boolean, modifier: Modifier) {
    Box(
        modifier
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(if (big) 28.dp else 20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center
    ) {
        if (episode.stillPath == null) {
            Text(
                "${episode.episodeNumber}",
                style = if (big) MaterialTheme.typography.displayLarge else MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.primary
            )
        } else {
            AsyncImage(
                model = TmdbImages.url(if (big) "w780" else "w300", episode.stillPath),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        when {
            watched -> Surface(
                shape = MaterialShapes.Cookie9Sided.toShape(),
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp).size(28.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Check, contentDescription = stringResource(R.string.cd_watched), modifier = Modifier.size(18.dp))
                }
            }
            big && episode.isReleased() -> Surface(
                shape = MaterialShapes.Cookie9Sided.toShape(),
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(68.dp)
            ) {
                Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(36.dp)) }
            }
        }
    }
}

@Composable
internal fun EpisodeWords(episode: EpisodeDto, progress: WatchProgress?, released: Boolean, modifier: Modifier, big: Boolean) {
    val plainName = stringResource(R.string.misc_episode_number, episode.episodeNumber.toString())
    val name = episode.name.ifBlank { plainName }
    // TMDB calls unnamed episodes "Episode 5"; the number in front would say it twice.
    val title = if (name == plainName || name == "Episode ${episode.episodeNumber}") plainName else "${episode.episodeNumber}. $name"
    val started = progress != null && !progress.completed && progress.fraction > 0f
    val facts = when {
        !released -> episode.airDate?.takeIf { it.isNotBlank() }?.let { stringResource(R.string.coming_date, formatDate(it, "d MMMM")) } ?: stringResource(R.string.coming_soon)
        started -> stringResource(R.string.details_minutes_left, ((progress.durationMs - progress.positionMs) / 60_000L).coerceAtLeast(1L))
        else -> listOfNotNull(
            episode.runtime?.takeIf { it > 0 }?.let { formatRuntime(it) },
            episode.airDate?.takeIf { it.isNotBlank() }?.let { formatDate(it, "d MMM yyyy") }
        ).joinToString("  ·  ")
    }
    Column(modifier) {
        Text(
            title,
            style = if (big) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (facts.isNotEmpty()) {
            Text(
                facts,
                style = MaterialTheme.typography.bodyMedium,
                color = if (started) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (started) FontWeight.SemiBold else null,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

/** Download state for one episode: start, progress, or done. Failed downloads can be retried here. */
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun EpisodeDownloadAction(download: DownloadEntity?, onDownload: () -> Unit, onDownloadLongPress: () -> Unit) {
    val downloadingDescription = stringResource(R.string.cd_downloading_percent, download?.progress ?: 0)
    val haptics = LocalHapticFeedback.current
    when (download?.status) {
        DownloadStatus.COMPLETED -> Icon(
            Icons.Default.DownloadDone,
            contentDescription = stringResource(R.string.cd_downloaded),
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(12.dp)
        )
        DownloadStatus.RESOLVING, DownloadStatus.QUEUED -> LoadingIndicator(Modifier.padding(8.dp).size(32.dp))
        DownloadStatus.RUNNING -> CircularWavyProgressIndicator(
            progress = { download.progress / 100f },
            modifier = Modifier.padding(8.dp).size(32.dp).semantics { contentDescription = downloadingDescription }
        )
        else -> {
            val isRetry = download?.status == DownloadStatus.FAILED
            val isPaused = download?.status == DownloadStatus.PAUSED
            val label = stringResource(if (isRetry) R.string.action_try_again else if (isPaused) R.string.cd_resume else R.string.action_download)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .combinedClickable(
                        onClick = onDownload,
                        onLongClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onDownloadLongPress()
                        },
                        onClickLabel = label,
                        onLongClickLabel = stringResource(R.string.dl_choose_source),
                        role = Role.Button
                    )
            ) {
                Icon(if (isRetry) Icons.Default.Refresh else if (isPaused) Icons.Default.PlayArrow else Icons.Default.Download, contentDescription = label)
            }
        }
    }
}
