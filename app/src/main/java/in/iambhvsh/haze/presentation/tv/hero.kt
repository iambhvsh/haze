package `in`.iambhvsh.haze.presentation.tv

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.OutlinedButton
import androidx.tv.material3.Surface
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.remote.model.AnimeDetailsDto
import `in`.iambhvsh.haze.data.remote.model.EpisodeDto
import `in`.iambhvsh.haze.domain.model.WatchProgress

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun DetailsHeader(
    details: AnimeDetailsDto,
    isMovie: Boolean,
    isSaved: Boolean,
    resumeTarget: WatchProgress?,
    playRequester: FocusRequester,
    onPlay: () -> Unit,
    onToggleSaved: () -> Unit
) {
    Column(Modifier.width(500.dp)) {
        Text(text = details.name, style = MaterialTheme.typography.displayMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(10.dp))
        val runtime = details.runtime ?: details.episodeRunTime?.firstOrNull()
        Text(
            text = listOfNotNull(
                details.date.take(4).takeIf { it.isNotBlank() },
                details.voteAverage.takeIf { it > 0 }?.let { "★ %.1f".format(it) },
                if (isMovie) runtime?.let { "${it / 60}h ${it % 60}m".removePrefix("0h ") }
                else details.numberOfSeasons?.let {
                    if (it == 1) stringResource(R.string.season_count_one) else stringResource(R.string.season_count_other, it)
                },
                details.genres.orEmpty().take(3).joinToString(", ") { it.name }.takeIf { it.isNotBlank() }
            ).joinToString("  ·  "),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (details.overview.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            Text(text = details.overview, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 4, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = onPlay, modifier = Modifier.focusRequester(playRequester), contentPadding = ButtonDefaults.ButtonWithIconContentPadding) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                androidx.tv.material3.Text(
                    when {
                        resumeTarget == null -> stringResource(R.string.details_play)
                        isMovie -> stringResource(R.string.cd_resume)
                        else -> stringResource(R.string.cd_resume) + "  " + stringResource(R.string.li_episode_code, resumeTarget.season, resumeTarget.episode)
                    }
                )
            }
            OutlinedButton(onClick = onToggleSaved, contentPadding = ButtonDefaults.ButtonWithIconContentPadding) {
                Icon(if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                androidx.tv.material3.Text(stringResource(if (isSaved) R.string.cd_saved else R.string.action_save))
            }
        }
    }
}

@Composable
internal fun TvEpisodeCard(episode: EpisodeDto, progress: WatchProgress?, onClick: () -> Unit) {
    Box {
        TvLandscapeCard(
            title = stringResource(R.string.li_episode_short, episode.episodeNumber) + " · " + episode.name,
            subtitle = episode.runtime?.let { stringResource(R.string.misc_runtime_min, it) },
            imageUrl = episode.stillPath?.let { "$TV_STILL_BASE$it" },
            progress = progress?.takeIf { !it.completed }?.fraction?.takeIf { it > 0f },
            onClick = onClick
        )
        if (progress?.completed == true) {
            Icon(
                Icons.Default.CheckCircle,
                contentDescription = stringResource(R.string.cd_watched),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).size(20.dp)
            )
        }
    }
}

internal fun AnimeDetailsDto.firstPlayableSeason(): Int =
    seasons?.filter { it.seasonNumber > 0 && it.episodeCount > 0 }?.minByOrNull { it.seasonNumber }?.seasonNumber
        ?: seasons?.firstOrNull()?.seasonNumber
        ?: 1

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun SeasonTab(label: String, selected: Boolean, onFocused: () -> Unit, onClick: () -> Unit, icon: ImageVector? = null) {
    Surface(
        onClick = onClick,
        modifier = Modifier.onFocusChanged { if (it.isFocused) onFocused() },
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(50)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.Transparent,
            contentColor = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            focusedContainerColor = MaterialTheme.colorScheme.onSurface,
            focusedContentColor = MaterialTheme.colorScheme.surface
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.05f)
    ) {
        Box {
            Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                if (icon != null) {
                    Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                }
                androidx.tv.material3.Text(text = label, style = MaterialTheme.typography.titleMedium.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium))
            }
            Box(
                Modifier.align(Alignment.BottomCenter).padding(bottom = 3.dp).width(24.dp).height(3.dp)
                    .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent, RoundedCornerShape(2.dp))
            )
        }
    }
}
