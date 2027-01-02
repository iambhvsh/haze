package `in`.iambhvsh.haze.presentation.player.components.info

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.local.entity.DownloadEntity
import `in`.iambhvsh.haze.data.remote.model.AnimeDetailsDto
import `in`.iambhvsh.haze.data.remote.model.EpisodeDto
import `in`.iambhvsh.haze.domain.model.DownloadStatus
import `in`.iambhvsh.haze.presentation.details.ActionButton
import `in`.iambhvsh.haze.presentation.player.NextEpisodeTarget
import `in`.iambhvsh.haze.ui.theme.ExpressiveShapes

@Composable
internal fun PlayerInfoHeader(
    isMovie: Boolean,
    season: Int,
    episode: Int,
    details: AnimeDetailsDto?,
    currentEpisode: EpisodeDto?,
    onOpenDetails: () -> Unit
) {
    Column(modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp)) {
        if (!isMovie && details != null) {
            Row(
                modifier = Modifier
                    .clip(ExpressiveShapes.small)
                    .clickable(onClickLabel = stringResource(R.string.misc_open_title, details.name), onClick = onOpenDetails)
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = details.name,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Text(
            text = if (isMovie) details?.name.orEmpty() else currentEpisode?.name ?: stringResource(R.string.misc_episode_number, episode),
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Black,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .padding(top = 4.dp)
                .semantics { heading() }
        )
        val runtime = if (isMovie) details?.runtime else currentEpisode?.runtime ?: details?.typicalRuntime
        val runtimeText = runtime?.takeIf { it > 0 }?.let { formatMinutes(it) }
        MetaRow(
            parts = buildList {
                if (!isMovie) add(stringResource(R.string.episode_in_words, season, episode))
                runtimeText?.let { add(it) }
                (if (isMovie) details?.date else currentEpisode?.airDate)
                    ?.takeIf { it.isNotBlank() }
                    ?.let { add(formatDay(it)) }
            },
            rating = (if (isMovie) details?.voteAverage else currentEpisode?.voteAverage)?.takeIf { it > 0 }
        )
    }
}

@Composable
internal fun PlayerInfoActions(
    mediaType: String,
    isMovie: Boolean,
    season: Int,
    episode: Int,
    details: AnimeDetailsDto?,
    nextEpisode: NextEpisodeTarget?,
    download: DownloadEntity?,
    canDownload: Boolean,
    isSaved: Boolean,
    onPlayEpisode: (season: Int, episode: Int) -> Unit,
    onDownload: () -> Unit,
    onRemoveDownload: () -> Unit,
    onSave: () -> Unit,
    onOpenDetails: () -> Unit
) {
    val context = LocalContext.current
    Column(modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp)) {
        if (nextEpisode != null) {
            NextEpisodeCard(
                target = nextEpisode,
                sameSeason = nextEpisode.season == season,
                fallbackArt = details?.backdropPath,
                onClick = { onPlayEpisode(nextEpisode.season, nextEpisode.episode) }
            )
            Spacer(Modifier.height(20.dp))
        }
        // Close together on a wide window rather than spread across it.
        Row(Modifier.widthIn(max = 480.dp).fillMaxWidth()) {
            val (downloadIcon, downloadLabel, busy) = when (download?.status) {
                DownloadStatus.COMPLETED -> Triple(Icons.Default.DownloadDone, stringResource(R.string.cd_downloaded), false)
                DownloadStatus.RUNNING -> Triple(Icons.Default.Download, "${download.progress}%", true)
                DownloadStatus.RESOLVING, DownloadStatus.QUEUED -> Triple(Icons.Default.Download, stringResource(R.string.download_waiting), true)
                else -> Triple(Icons.Default.Download, stringResource(R.string.action_download), false)
            }
            ActionButton(
                icon = downloadIcon,
                label = downloadLabel,
                busy = busy,
                on = download?.status == DownloadStatus.COMPLETED,
                enabled = canDownload || download != null,
                onClick = if (download?.status == DownloadStatus.COMPLETED) onRemoveDownload else onDownload,
                clickLabel = if (download?.status == DownloadStatus.COMPLETED) stringResource(R.string.cd_delete_download) else stringResource(R.string.action_download)
            )
            ActionButton(
                icon = if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                label = if (isSaved) stringResource(R.string.nav_saved) else stringResource(R.string.action_save),
                on = isSaved,
                onClick = onSave
            )
            val resources = LocalResources.current
            ActionButton(
                icon = Icons.Default.Share,
                label = stringResource(R.string.action_share),
                on = false,
                onClick = {
                    val name = details?.name ?: return@ActionButton
                    val link = "https://www.themoviedb.org/$mediaType/${details.id}"
                    val text = if (isMovie) "$name\n$link" else "$name, ${resources.getString(R.string.episode_in_words, season, episode)}\n$link"
                    context.startActivity(
                        Intent.createChooser(
                            Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text),
                            resources.getString(R.string.share_title, name)
                        )
                    )
                }
            )
            ActionButton(
                icon = Icons.Default.Info,
                label = stringResource(R.string.st_details),
                on = false,
                onClick = onOpenDetails
            )
        }
    }
}
