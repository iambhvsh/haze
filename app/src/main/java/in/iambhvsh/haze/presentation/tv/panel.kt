package `in`.iambhvsh.haze.presentation.tv

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.OutlinedButton
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.remote.model.AnimeDto
import `in`.iambhvsh.haze.data.remote.model.distinctTitles
import `in`.iambhvsh.haze.data.remote.model.listKey
import `in`.iambhvsh.haze.domain.model.WatchProgress
import `in`.iambhvsh.haze.presentation.home.HomeRail

internal fun HomeFocus?.backdropUrl(lowPerf: Boolean = false): String? {
    val base = if (lowPerf) TV_BACKDROP_LOW_BASE else TV_BACKDROP_BASE
    return when (this) {
        is HomeFocus.Title -> (item.backdropPath ?: item.posterPath)?.let { "$base$it" }
        is HomeFocus.Resume -> (progress.backdropPath ?: progress.stillPath)?.let { "$base$it" }
        null -> null
    }
}

@Composable
internal fun InfoPanel(shown: HomeFocus?) {
    if (LocalTvReducedMotion.current) {
        InfoPanelContent(shown)
    } else {
        AnimatedContent(
            targetState = shown,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            contentKey = {
                when (it) {
                    is HomeFocus.Title -> "t${it.item.id}"
                    is HomeFocus.Resume -> "r${it.progress.tmdbId}"
                    null -> "none"
                }
            },
            label = "info"
        ) { target ->
            InfoPanelContent(target)
        }
    }
}

@Composable
private fun InfoPanelContent(target: HomeFocus?) {
    Column(Modifier.width(460.dp)) {
            when (target) {
                is HomeFocus.Title -> {
                    val item = target.item
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.displaySmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(8.dp))
                    MetaLine(
                        listOfNotNull(
                            item.date.take(4).takeIf { it.isNotBlank() },
                            item.voteAverage?.takeIf { it > 0 }?.let { "★ %.1f".format(it) },
                            stringResource(if (item.isMovie) R.string.details_movie else R.string.search_filter_series)
                        )
                    )
                    item.overview?.takeIf { it.isNotBlank() }?.let { overview ->
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = overview,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                is HomeFocus.Resume -> {
                    val progress = target.progress
                    Text(
                        text = progress.title,
                        style = MaterialTheme.typography.displaySmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(8.dp))
                    MetaLine(
                        listOfNotNull(
                            if (progress.isMovie) null else stringResource(R.string.li_episode_code, progress.season, progress.episode),
                            progress.episodeTitle?.takeIf { it.isNotBlank() },
                            stringResource(R.string.home_continue_watching)
                        )
                    )
                }
            null -> Unit
        }
    }
}

@Composable
private fun MetaLine(parts: List<String>) {
    Text(
        text = parts.joinToString("  ·  "),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
internal fun FeaturedButtons(
    progress: WatchProgress?,
    playRequester: FocusRequester,
    onPlay: () -> Unit,
    onDetails: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Button(
            onClick = onPlay,
            modifier = Modifier.focusRequester(playRequester),
            contentPadding = ButtonDefaults.ButtonWithIconContentPadding
        ) {
            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
            Spacer(Modifier.width(ButtonDefaults.IconSpacing))
            androidx.tv.material3.Text(
                if (progress != null && !progress.isMovie) {
                    stringResource(R.string.cd_resume) + "  " +
                        stringResource(R.string.li_episode_code, progress.season, progress.episode)
                } else {
                    stringResource(if (progress != null) R.string.cd_resume else R.string.details_play)
                }
            )
        }
        OutlinedButton(
            onClick = onDetails,
            contentPadding = ButtonDefaults.ButtonWithIconContentPadding
        ) {
            Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
            Spacer(Modifier.width(ButtonDefaults.IconSpacing))
            androidx.tv.material3.Text(stringResource(R.string.st_details))
        }
    }
}

@Composable
internal fun ContinueCard(progress: WatchProgress, onClick: () -> Unit, onFocused: () -> Unit) {
    TvLandscapeCard(
        title = progress.title,
        subtitle = if (progress.isMovie) null else {
            stringResource(R.string.li_episode_code, progress.season, progress.episode) +
                (progress.episodeTitle?.takeIf { it.isNotBlank() }?.let { " · $it" } ?: "")
        },
        imageUrl = (progress.stillPath ?: progress.backdropPath)?.let { "$TV_STILL_BASE$it" },
        progress = progress.fraction.takeIf { it > 0f },
        onClick = onClick,
        onFocused = onFocused
    )
}

@Composable
internal fun TitleRail(rail: HomeRail, onOpen: (AnimeDto) -> Unit, onFocused: (AnimeDto) -> Unit) {
    TvRail(title = rail.title) {
        items(rail.items.distinctTitles(), key = { "${rail.key}:${it.listKey()}" }) { item ->
            TvPosterCard(
                title = item.name,
                posterPath = item.posterPath,
                onClick = { onOpen(item) },
                onFocused = { onFocused(item) }
            )
        }
    }
}
