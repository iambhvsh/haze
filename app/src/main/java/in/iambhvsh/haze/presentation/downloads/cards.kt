@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.downloads

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.images.TmdbImages
import `in`.iambhvsh.haze.data.local.entity.DownloadEntity
import `in`.iambhvsh.haze.domain.model.DownloadStatus
import `in`.iambhvsh.haze.presentation.components.ArtworkTheme
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import `in`.iambhvsh.haze.presentation.settings.components.SpaceBar
import java.util.Locale

// What the Downloads page is made of: how full the device is, what is on its way, what is ready.

/** What downloads take up next to what is left. */
@Composable
internal fun SpaceCard(usedBytes: Long, freeBytes: Long, modifier: Modifier = Modifier) {
    val total = (usedBytes + freeBytes).coerceAtLeast(1).toFloat()
    val scheme = MaterialTheme.colorScheme
    Surface(shape = RoundedCornerShape(32.dp), color = scheme.surfaceContainerHigh, modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(formatBytes(usedBytes), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
                    Text(stringResource(R.string.down_space_used), style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(formatBytes(freeBytes), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.down_space_left), style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                }
            }
            SpaceBar(
                listOf(usedBytes / total to scheme.primary, freeBytes / total to scheme.surfaceContainerHighest),
                Modifier.padding(top = 14.dp)
            )
        }
    }
}

/**
 * Something being downloaded, in its poster's colours. The card itself fills up as it goes; the one
 * that is moving says how far in big numbers.
 */
@Composable
internal fun ActiveDownload(
    download: DownloadEntity,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRetry: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) = ArtworkTheme(download.posterPath) {
    val scheme = MaterialTheme.colorScheme
    val failed = download.status == DownloadStatus.FAILED
    val moving = download.status == DownloadStatus.RUNNING
    val fill by animateFloatAsState(if (failed) 0f else download.progress / 100f, ExpressiveMotion.effectsSpec(), label = "Download")
    Surface(shape = RoundedCornerShape(28.dp), color = scheme.surfaceContainerHigh, modifier = modifier.fillMaxWidth()) {
        Column(
            Modifier
                .drawBehind { drawRect(scheme.primaryContainer, size = size.copy(width = size.width * fill)) }
                .animateContentSize(ExpressiveMotion.finiteSizeSpec())
                .padding(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Still(download, Modifier.width(104.dp))
                Column(Modifier.weight(1f).padding(start = 14.dp, end = 4.dp)) {
                    Text(download.displayTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (download.mediaType != "movie") Text(
                        stringResource(R.string.episode_in_words, download.season, download.episode),
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!moving) Text(
                        text = when (download.status) {
                            DownloadStatus.RESOLVING -> stringResource(R.string.downloads_getting_ready)
                            DownloadStatus.PAUSED -> stringResource(R.string.dl_paused_percent, download.progress)
                            DownloadStatus.FAILED -> download.errorMessage ?: stringResource(R.string.dl_failed)
                            else -> stringResource(R.string.player_waiting_start)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (failed) scheme.error else scheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (download.isSmart) Text(
                        stringResource(R.string.dl_smart_tag),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = scheme.primary
                    )
                }
                if (!moving) ActiveButtons(download, onPause, onResume, onRetry, onCancel)
            }
            if (moving) Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 6.dp, top = 6.dp)) {
                Text(
                    stringResource(R.string.down_percent, download.progress),
                    style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = if (download.totalBytes > 0) {
                        stringResource(R.string.down_size_of, formatBytes(download.downloadedBytes), formatBytes(download.totalBytes))
                    } else formatBytes(download.downloadedBytes),
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    modifier = Modifier.weight(1f).padding(horizontal = 14.dp)
                )
                ActiveButtons(download, onPause, onResume, onRetry, onCancel)
            }
        }
    }
}

@Composable
private fun ActiveButtons(download: DownloadEntity, onPause: () -> Unit, onResume: () -> Unit, onRetry: () -> Unit, onCancel: () -> Unit) {
    val button: @Composable (ImageVector, Int, () -> Unit) -> Unit = { icon, label, onClick ->
        FilledIconButton(onClick = onClick, shapes = IconButtonDefaults.shapes(), modifier = Modifier.size(48.dp)) {
            Icon(icon, contentDescription = stringResource(label))
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        when (download.status) {
            DownloadStatus.RUNNING, DownloadStatus.QUEUED -> button(Icons.Default.Pause, R.string.cd_pause, onPause)
            DownloadStatus.PAUSED -> button(Icons.Default.PlayArrow, R.string.cd_resume, onResume)
            DownloadStatus.FAILED -> button(Icons.Default.Refresh, R.string.action_retry, onRetry)
            else -> LoadingIndicator(Modifier.size(48.dp))
        }
        IconButton(onClick = onCancel, shapes = IconButtonDefaults.shapes(), modifier = Modifier.size(48.dp)) {
            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.cd_cancel_download))
        }
    }
}

/** The episode's own picture, or the poster cut to fit. */
@Composable
internal fun Still(download: DownloadEntity, modifier: Modifier = Modifier) {
    AsyncImage(
        model = TmdbImages.url("w300", download.stillPath ?: download.posterPath),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier.aspectRatio(16f / 9f).clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surfaceContainerHighest)
    )
}

internal fun formatBytes(bytes: Long): String {
    if (bytes <= 0) return "0 MB"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1024) String.format(Locale.US, "%.1f GB", mb / 1024) else String.format(Locale.US, "%.0f MB", mb)
}
