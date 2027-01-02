package `in`.iambhvsh.haze.presentation.details

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Theaters
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.domain.model.WatchProgress
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import `in`.iambhvsh.haze.presentation.components.squish

/** The one thing most people came for, sized to match: it says what will play and how much is left. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun BigPlayButton(isMovie: Boolean, resume: WatchProgress?, onPlay: () -> Unit, modifier: Modifier = Modifier) {
    val haptics = LocalHapticFeedback.current
    val started = resume != null && resume.fraction > 0f
    val label = when {
        resume == null && isMovie -> stringResource(R.string.details_play)
        resume == null -> stringResource(R.string.action_start_watching)
        resume.isUpNext && !isMovie -> stringResource(R.string.play_next_up)
        else -> stringResource(R.string.hero_keep_watching)
    }
    val minutesLeft = resume?.let { ((it.durationMs - it.positionMs) / 60_000L).coerceAtLeast(1L) }
    val detail = when {
        resume == null -> null
        isMovie -> if (started) stringResource(R.string.details_minutes_left, minutesLeft ?: 1L) else null
        started && !resume.isUpNext -> stringResource(R.string.episode_in_words, resume.season, resume.episode) +
            "  ·  " + stringResource(R.string.details_minutes_left, minutesLeft ?: 1L)
        else -> stringResource(R.string.episode_in_words, resume.season, resume.episode)
    }
    Button(
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
            onPlay()
        },
        shapes = ButtonDefaults.shapesFor(88.dp),
        contentPadding = PaddingValues(horizontal = 28.dp, vertical = 14.dp),
        modifier = modifier.fillMaxWidth().heightIn(min = 80.dp)
    ) {
        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(40.dp))
        Column(Modifier.padding(start = 12.dp).weight(1f, fill = started)) {
            Text(label, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (detail != null) Text(detail, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (started) {
                LinearWavyProgressIndicator(
                    progress = { resume.fraction },
                    color = LocalContentColor.current,
                    trackColor = LocalContentColor.current.copy(alpha = 0.28f),
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 2.dp)
                )
            }
        }
    }
}

internal data class DownloadAction(
    val label: String,
    val busy: Boolean,
    val done: Boolean,
    val onClick: () -> Unit,
    val onLongClick: () -> Unit
)

/** Save, download, watched and trailer: always these four, always with their names. */
@Composable
internal fun ActionRow(
    saved: Boolean,
    onSave: () -> Unit,
    download: DownloadAction,
    watched: Boolean,
    watchedBusy: Boolean,
    onToggleWatched: () -> Unit,
    onTrailer: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Top) {
        ActionButton(
            icon = if (saved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
            label = stringResource(if (saved) R.string.cd_saved else R.string.action_save),
            on = saved,
            onClick = onSave
        )
        ActionButton(
            icon = if (download.done) Icons.Default.DownloadDone else Icons.Default.Download,
            label = download.label,
            on = download.done,
            busy = download.busy,
            onClick = download.onClick,
            onLongClick = download.onLongClick.takeIf { !download.busy },
            longClickLabel = stringResource(R.string.dl_choose_source)
        )
        ActionButton(
            icon = if (watched) Icons.Default.DoneAll else Icons.Default.Done,
            label = stringResource(if (watched) R.string.details_watched else R.string.action_seen_it),
            on = watched,
            busy = watchedBusy,
            onClick = onToggleWatched
        )
        if (onTrailer != null) {
            ActionButton(icon = Icons.Default.Theaters, label = stringResource(R.string.details_trailer), on = false, onClick = onTrailer)
        }
    }
}

/** A round button with its name below. Turning it on squares its corners and sets off a small burst. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun RowScope.ActionButton(
    icon: ImageVector,
    label: String,
    on: Boolean,
    onClick: () -> Unit,
    busy: Boolean = false,
    enabled: Boolean = true,
    /** Says what a tap does where the name is a state, such as "Downloaded". */
    clickLabel: String? = null,
    onLongClick: (() -> Unit)? = null,
    longClickLabel: String? = null
) {
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val corner by animateDpAsState(if (on || pressed) 20.dp else 30.dp, ExpressiveMotion.spatialSpec(), label = "Action corner")
    val container by animateColorAsState(
        if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer,
        ExpressiveMotion.effectsSpec(),
        label = "Action colour"
    )
    val content = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .weight(1f)
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClickLabel = clickLabel,
                onLongClickLabel = longClickLabel,
                onLongClick = onLongClick?.let {
                    {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        it()
                    }
                },
                onClick = onClick
            )
            .semantics(mergeDescendants = true) { selected = on }
            .alpha(if (enabled) 1f else 0.4f)
            .padding(vertical = 4.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(corner.coerceAtLeast(0.dp)),
            color = container,
            contentColor = content,
            modifier = Modifier.burst(on, MaterialTheme.colorScheme.primary).squish(interaction, 0.9f).size(60.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (busy) LoadingIndicator(color = content, modifier = Modifier.size(36.dp)) else Icon(icon, contentDescription = null, modifier = Modifier.size(26.dp))
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 8.dp, start = 2.dp, end = 2.dp)
        )
    }
}
