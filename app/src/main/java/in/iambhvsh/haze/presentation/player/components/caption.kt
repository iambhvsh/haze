package `in`.iambhvsh.haze.presentation.player.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.presentation.player.components.settings.SUBTITLES_OFF
import `in`.iambhvsh.haze.presentation.player.components.settings.SubtitleLoadingState
import `in`.iambhvsh.haze.presentation.player.components.settings.SubtitleOption
import `in`.iambhvsh.haze.presentation.player.components.settings.sameLanguage

/** Temporary captions turned on by "What did they say?" until playback reaches [untilMs]. */
internal data class CaptionReplay(val option: SubtitleOption, val untilMs: Long) {
    fun isOver(positionMs: Long): Boolean = positionMs >= untilMs || positionMs < untilMs - FAR_MS

    companion object {
        const val BACK_MS = 10_000L
        // Keep captions briefly past the tap point so the interrupted line finishes.
        const val TAIL_MS = 1_500L
        const val WAIT_MS = 6_000L
        private const val FAR_MS = 90_000L
    }
}

/** Prefers embedded non-forced tracks matching [preferred], then [spoken], then English. */
internal fun captionForReplay(options: List<SubtitleOption>, preferred: String?, spoken: String?): SubtitleOption? {
    val usable = options.filterNot { it.isDisabled }
    return listOfNotNull(preferred.takeIf { it != SUBTITLES_OFF }, spoken, "en").firstNotNullOfOrNull { language ->
        usable.filter { sameLanguage(it.language, language) }
            .minByOrNull { (if (it.trackIndex == -1) 1 else 0) + (if (SIGNS_ONLY.containsMatchIn(it.label)) 2 else 0) }
    }
}

private val SIGNS_ONLY = Regex("\\b(forced|signs|songs)\\b", RegexOption.IGNORE_CASE)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun CaptionReplayPill(state: SubtitleLoadingState, onKeep: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.heightIn(min = 48.dp).padding(start = 16.dp, end = if (state == SubtitleLoadingState.ERROR) 20.dp else 4.dp)
        ) {
            if (state == SubtitleLoadingState.LOADING) LoadingIndicator(Modifier.size(24.dp))
            else Icon(Icons.Default.Hearing, contentDescription = null, modifier = Modifier.size(20.dp))
            Text(
                stringResource(
                    when (state) {
                        SubtitleLoadingState.LOADING -> R.string.replay_loading
                        SubtitleLoadingState.ERROR -> R.string.replay_failed
                        else -> R.string.replay_on
                    }
                ),
                style = MaterialTheme.typography.labelLarge
            )
            if (state != SubtitleLoadingState.ERROR) {
                TextButton(onClick = onKeep) { Text(stringResource(R.string.replay_keep), fontWeight = FontWeight.Bold) }
            }
        }
    }
}
