@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.downloads

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.images.TmdbImages
import `in`.iambhvsh.haze.data.local.entity.DownloadEntity
import `in`.iambhvsh.haze.domain.model.WatchProgress
import `in`.iambhvsh.haze.presentation.components.ArtworkTheme
import `in`.iambhvsh.haze.presentation.components.squish
import `in`.iambhvsh.haze.presentation.player.components.touch.PageHeading

/** A finished title: its poster opens what can be done with it, the button plays it straight away. */
@Composable
internal fun ReadyPoster(group: DownloadGroup, seen: Float, onOpen: () -> Unit, onPlay: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier
            .squish(interaction)
            .clickable(interaction, indication = null, onClickLabel = stringResource(R.string.misc_open_title, group.title), onClick = onOpen)
    ) {
        ArtworkTheme(group.posterPath) { Column {
            Box(Modifier.fillMaxWidth().aspectRatio(0.68f).clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.surfaceContainerHighest)) {
                AsyncImage(
                    model = TmdbImages.url("w342", group.posterPath),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                FilledIconButton(
                    onClick = onPlay,
                    shape = MaterialShapes.Cookie9Sided.toShape(),
                    modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp).size(48.dp)
                ) { Icon(Icons.Default.PlayArrow, contentDescription = stringResource(R.string.down_play_title, group.title), modifier = Modifier.size(26.dp)) }
            }
            if (seen > 0f) SeenBar(seen, Modifier.padding(start = 6.dp, end = 6.dp, top = 8.dp))
        } }
        Text(
            group.title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 6.dp, end = 6.dp, top = 8.dp)
        )
        Text(
            if (group.isMovie) formatBytes(group.totalBytes) else episodeCount(group.items.size),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 6.dp)
        )
    }
}

/** How much of a video has been seen. */
@Composable
internal fun SeenBar(seen: Float, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(6.dp).background(MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape)) {
        Box(Modifier.fillMaxWidth(seen.coerceIn(0.05f, 1f)).height(6.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
    }
}

/** Everything about one finished title, in its poster's colours: play it, its subtitles, or let it go. */
@Composable
internal fun ReadySheet(
    group: DownloadGroup,
    next: DownloadEntity,
    progress: (DownloadEntity) -> WatchProgress?,
    subtitleCount: (DownloadEntity) -> Int,
    onPlay: (DownloadEntity) -> Unit,
    onSubtitles: (DownloadEntity) -> Unit,
    onDelete: (DownloadEntity) -> Unit,
    onDeleteAll: () -> Unit,
    onDismiss: () -> Unit
) = ArtworkTheme(group.posterPath) {
    var opened by rememberSaveable(group.key) { mutableStateOf<String?>(null) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
        )
    ) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
            modifier = Modifier.navigationBarsPadding()
        ) {
            item(key = "title") {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 16.dp)) {
                    AsyncImage(
                        model = TmdbImages.url("w342", group.posterPath),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.width(96.dp).aspectRatio(0.68f).clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    )
                    Column(Modifier.padding(start = 18.dp)) {
                        Text(
                            group.title,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Black,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            if (group.isMovie) formatBytes(group.totalBytes)
                            else stringResource(R.string.dl_episodes_size, episodeCount(group.items.size), formatBytes(group.totalBytes)),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            item(key = "play") {
                val started = progress(next)?.let { !it.completed && it.positionMs > 0 } == true
                Button(onClick = { onPlay(next) }, shapes = ButtonDefaults.shapes(), modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp)) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(28.dp))
                    Text(
                        text = when {
                            started && group.isMovie -> stringResource(R.string.down_carry_on)
                            started -> stringResource(R.string.down_carry_on_episode, next.episode)
                            group.isMovie -> stringResource(R.string.details_play)
                            else -> stringResource(R.string.down_play_episode, next.episode)
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }
            if (group.isMovie) item(key = "movie") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                    progress(next)?.let { watchedLine(it) }?.let {
                        Text(it, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    }
                    FileButtons(subtitleCount(next), onSubtitles = { onSubtitles(next) }, onDelete = { onDelete(next) })
                }
            } else {
                val seasons = group.items.groupBy { it.season }
                seasons.forEach { (season, episodes) ->
                    item(key = "season:$season") {
                        PageHeading(stringResource(R.string.down_season, season), Modifier.padding(top = 8.dp))
                    }
                    itemsIndexed(episodes, key = { _, item -> item.downloadId }) { index, episode ->
                        EpisodeCard(
                            episode = episode,
                            index = index,
                            count = episodes.size,
                            progress = progress(episode),
                            subtitles = subtitleCount(episode),
                            open = opened == episode.downloadId,
                            onOpenChange = { opened = if (it) episode.downloadId else null },
                            onPlay = { onPlay(episode) },
                            onSubtitles = { onSubtitles(episode) },
                            onDelete = { onDelete(episode) },
                            modifier = Modifier.animateItem()
                        )
                    }
                }
                if (group.items.size > 1) item(key = "delete-all") {
                    TextButton(onClick = onDeleteAll, shapes = ButtonDefaults.shapes(), modifier = Modifier.fillMaxWidth().padding(top = 8.dp).heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.down_delete_show), color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
