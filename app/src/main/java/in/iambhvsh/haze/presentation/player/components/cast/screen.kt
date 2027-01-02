@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.player.components.cast

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import `in`.iambhvsh.haze.presentation.player.session.CastAudioOption
import `in`.iambhvsh.haze.presentation.player.session.CastError
import `in`.iambhvsh.haze.presentation.player.session.CastStreamOptions
import `in`.iambhvsh.haze.presentation.player.session.CastSubtitleOption
import `in`.iambhvsh.haze.presentation.player.session.CastSubtitles
import `in`.iambhvsh.haze.ui.theme.onScrim

@Composable
internal fun CastProblem(problem: CastError, onRetry: () -> Unit, onChooseSource: (() -> Unit)?) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = problem.message,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onScrim,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp).semantics { liveRegion = LiveRegionMode.Polite }
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), modifier = Modifier.padding(top = 8.dp)) {
            Button(onClick = onRetry, shapes = ButtonDefaults.shapes(), modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_retry))
            }
            if (onChooseSource != null && problem.fromStream) {
                FilledTonalButton(onClick = onChooseSource, shapes = ButtonDefaults.shapes(), modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.player_other_source))
                }
            }
        }
    }
}

/** A TV on its stand with [artworkUrl] on the screen. While it is [on], its light breathes on the wall behind it. */
@Composable
internal fun LittleTv(artworkUrl: String?, on: Boolean, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val still = ExpressiveMotion.reducedMotion()
    val light by animateFloatAsState(if (on) 1f else 0.25f, ExpressiveMotion.effectsSpec(), label = "TV light")
    val breath = if (on && !still) {
        rememberInfiniteTransition(label = "Glow").animateFloat(0.7f, 1f, infiniteRepeatable(tween(2_400), RepeatMode.Reverse), label = "Glow")
    } else null
    val glow = colors.primary
    val frame = colors.surfaceContainerHighest
    Box(
        modifier
            .aspectRatio(1.6f)
            .drawBehind {
                val reach = size.width * 0.75f
                val middle = Offset(size.width / 2, size.height * 0.45f)
                drawCircle(
                    Brush.radialGradient(listOf(glow.copy(alpha = 0.5f * light * (breath?.value ?: 0.85f)), Color.Transparent), middle, reach),
                    reach,
                    middle
                )
                // Its stand: a neck and a foot.
                val foot = size.height * 0.035f
                drawRect(frame, Offset(size.width * 0.46f, size.height * 0.88f), Size(size.width * 0.08f, size.height * 0.1f))
                drawRoundRect(frame, Offset(size.width * 0.34f, size.height - foot), Size(size.width * 0.32f, foot), CornerRadius(foot / 2))
            }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.9f)
                .clip(RoundedCornerShape(14.dp))
                .background(frame)
                .padding(4.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.primaryContainer)
        ) {
            Icon(Icons.Default.Tv, contentDescription = null, tint = colors.onPrimaryContainer, modifier = Modifier.size(32.dp))
            if (artworkUrl != null) AsyncImage(
                model = artworkUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().graphicsLayer { alpha = 0.45f + 0.55f * light }
            )
        }
    }
}

@Composable
internal fun CastRemoteSheets(
    showSubtitles: Boolean,
    showSettings: Boolean,
    subtitles: CastSubtitles,
    streamOptions: CastStreamOptions,
    onSelectSubtitle: (CastSubtitleOption?) -> Unit,
    onSelectQuality: (Int) -> Unit,
    onSelectAudio: (CastAudioOption) -> Unit,
    onChooseSource: (() -> Unit)?,
    onDismissSubtitles: () -> Unit,
    onDismissSettings: () -> Unit
) {
    // In the page's own colours, like every other sheet.
    if (showSubtitles) CastChoicesSheet(
        title = stringResource(R.string.player_subtitles_on_tv),
        groups = listOf(
            CastChoices(
                null,
                listOf(CastChoice(stringResource(R.string.misc_off), subtitles.activeId == null) { onSelectSubtitle(null) }) +
                    subtitles.options.map { option -> CastChoice(option.label, option.id == subtitles.activeId) { onSelectSubtitle(option) } }
            )
        ),
        onDismiss = onDismissSubtitles
    )
    if (showSettings) CastChoicesSheet(
        title = stringResource(R.string.cast_on_the_tv),
        groups = listOf(
            CastChoices(
                stringResource(R.string.sheet_quality),
                if (streamOptions.qualities.size < 2) emptyList()
                else listOf(CastChoice(stringResource(R.string.sheet_auto), streamOptions.selectedHeight == 0) { onSelectQuality(0) }) +
                    streamOptions.qualities.map { height -> CastChoice("${height}p", height == streamOptions.selectedHeight) { onSelectQuality(height) } }
            ),
            CastChoices(
                stringResource(R.string.sheet_audio),
                if (streamOptions.audios.size < 2) emptyList()
                else streamOptions.audios.map { option -> CastChoice(option.label, option.id == streamOptions.selectedAudioId) { onSelectAudio(option) } }
            )
        ),
        onChooseSource = onChooseSource,
        onDismiss = onDismissSettings
    )
}
