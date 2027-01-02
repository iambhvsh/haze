package `in`.iambhvsh.haze.presentation.tv

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.local.entity.DownloadEntity
import `in`.iambhvsh.haze.domain.model.DownloadStatus
import `in`.iambhvsh.haze.presentation.downloads.DownloadGroup
import `in`.iambhvsh.haze.presentation.downloads.formatBytes

@Composable
internal fun ShowRail(
    group: DownloadGroup,
    firstModifier: Modifier,
    onPlay: (DownloadEntity) -> Unit,
    onDelete: (DownloadEntity) -> Unit
) {
    val episodes = if (group.items.size == 1) stringResource(R.string.dl_episode_one)
    else stringResource(R.string.dl_episodes_other, group.items.size)
    TvRail(title = "${group.title}  ·  $episodes  ·  ${formatBytes(group.totalBytes)}") {
        items(group.items, key = { it.downloadId }) { download ->
            TvLandscapeCard(
                title = download.episodeLabel(),
                subtitle = download.sizeBytes.takeIf { it > 0 }?.let { formatBytes(it) },
                imageUrl = (download.stillPath ?: download.posterPath)?.let { "$TV_STILL_BASE$it" },
                modifier = if (download == group.items.first()) firstModifier else Modifier,
                onClick = { onPlay(download) },
                onLongClick = { onDelete(download) }
            )
        }
    }
}

/** A download still on its way: its progress on the card and its state in words. */
@Composable
internal fun InProgressCard(
    download: DownloadEntity,
    modifier: Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Box {
        TvLandscapeCard(
            title = download.label(),
            subtitle = download.statusLine(),
            imageUrl = (download.stillPath ?: download.posterPath)?.let { "$TV_STILL_BASE$it" },
            progress = (download.progress / 100f).coerceIn(0f, 1f),
            modifier = modifier,
            onClick = onClick,
            onLongClick = onLongClick
        )
        val badge = when (download.status) {
            DownloadStatus.FAILED -> Icons.Default.Refresh
            DownloadStatus.PAUSED -> Icons.Default.Pause
            else -> null
        }
        if (badge != null) {
            Icon(
                badge,
                contentDescription = null,
                tint = if (download.status == DownloadStatus.FAILED) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .size(20.dp)
            )
        }
    }
}

/** "Show · S2 E4" for episodes, the title for movies. */
internal fun DownloadEntity.label(): String =
    if (mediaType == "movie") displayTitle else "$displayTitle · S$season E$episode"

/** "S2 E4 · The One", or just the code when the episode has no name. */
internal fun DownloadEntity.episodeLabel(): String {
    val code = "S$season E$episode"
    val name = episodeTitle?.takeIf { it.isNotBlank() && it != code }
    return if (name != null) "$code · $name" else code
}

@Composable
internal fun DownloadEntity.statusLine(): String = when (status) {
    DownloadStatus.RESOLVING -> stringResource(R.string.dl_finding_source)
    DownloadStatus.QUEUED -> stringResource(R.string.dl_queued)
    DownloadStatus.RUNNING -> if (totalBytes > 0) {
        stringResource(R.string.dl_progress_full, progress, formatBytes(downloadedBytes), formatBytes(totalBytes))
    } else {
        stringResource(R.string.dl_progress_short, progress, formatBytes(downloadedBytes))
    }
    DownloadStatus.PAUSED -> stringResource(R.string.dl_paused_percent, progress)
    DownloadStatus.FAILED -> errorMessage?.takeIf { it.isNotBlank() } ?: stringResource(R.string.dl_failed_retry)
    else -> stringResource(R.string.dl_stored_device)
}
