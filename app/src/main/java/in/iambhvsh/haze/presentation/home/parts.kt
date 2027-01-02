package `in`.iambhvsh.haze.presentation.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.remote.model.AnimeDto
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import `in`.iambhvsh.haze.presentation.components.LibraryEmptyState
import `in`.iambhvsh.haze.presentation.components.SkeletonBox
import `in`.iambhvsh.haze.presentation.components.rememberArtworkScheme
import `in`.iambhvsh.haze.presentation.components.rememberArtworkSeed
import `in`.iambhvsh.haze.ui.theme.ExpressiveShapes
import `in`.iambhvsh.haze.ui.theme.LocalAmoledBlack

internal const val HERO_GONE = 100_000f

@Composable
internal fun heroGlow(items: List<AnimeDto>, pager: PagerState, scrolled: () -> Float): DrawScope.() -> Unit {
    val background = MaterialTheme.colorScheme.background
    val strength = if (LocalAmoledBlack.current) 0.3f else 0.62f
    val glows = items.map { item ->
        key(item.titleKey) {
            val scheme = rememberArtworkScheme(item.posterPath)
            val known = rememberArtworkSeed(item.posterPath) != null
            animateColorAsState(
                if (known) lerp(background, scheme.primaryContainer, strength) else background,
                ExpressiveMotion.effectsSpec(),
                label = "Glow"
            )
        }
    }
    val height = heroHeight
    return glow@{
        val hero = height.toPx()
        val end = hero + 420.dp.toPx()
        val top = -scrolled()
        if (top + end <= 0f) return@glow
        val at = (pager.currentPage + pager.currentPageOffsetFraction).coerceIn(0f, glows.lastIndex.toFloat())
        val from = at.toInt()
        val color = lerp(glows[from].value, glows[(from + 1).coerceAtMost(glows.lastIndex)].value, at - from)
        drawRect(Brush.verticalGradient(0f to color, hero / end to color, 1f to color.copy(alpha = 0f), startY = top, endY = top + end))
    }
}

@Composable
fun SectionHeader(title: String, topPadding: Dp = 28.dp) {
    Text(
        text = title,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Black,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = topPadding, bottom = 14.dp).semantics { heading() }
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun HomeError(onRetry: () -> Unit, onOpenDownloads: () -> Unit) {
    Box(Modifier.fillMaxSize().padding(bottom = 96.dp), contentAlignment = Alignment.Center) {
        LibraryEmptyState(
            icon = Icons.Default.CloudOff,
            title = stringResource(R.string.home_error_title),
            body = stringResource(R.string.home_error_body),
            action = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onRetry, shapes = ButtonDefaults.shapes(), modifier = Modifier.heightIn(min = 56.dp)) {
                        Text(stringResource(R.string.action_try_again), style = MaterialTheme.typography.titleMedium)
                    }
                    TextButton(onClick = onOpenDownloads) { Text(stringResource(R.string.home_error_downloads)) }
                }
            }
        )
    }
}

@Composable
internal fun genreName(id: Int): String? = when (id) {
    16 -> stringResource(R.string.genre_animation)
    10759 -> stringResource(R.string.genre_action_adventure)
    28 -> stringResource(R.string.genre_action)
    12 -> stringResource(R.string.genre_adventure)
    35 -> stringResource(R.string.genre_comedy)
    18 -> stringResource(R.string.genre_drama)
    10765 -> stringResource(R.string.genre_scifi_fantasy)
    14 -> stringResource(R.string.genre_fantasy)
    878 -> stringResource(R.string.genre_scifi)
    9648 -> stringResource(R.string.genre_mystery)
    10749 -> stringResource(R.string.genre_romance)
    80 -> stringResource(R.string.genre_crime)
    27 -> stringResource(R.string.genre_horror)
    53 -> stringResource(R.string.genre_thriller)
    10751 -> stringResource(R.string.genre_family)
    10762 -> stringResource(R.string.genre_kids)
    36 -> stringResource(R.string.genre_history)
    10402 -> stringResource(R.string.genre_music)
    else -> null
}

@Composable
internal fun HomeSkeleton() {
    Column(modifier = Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxWidth().height(heroHeight)) {
            SkeletonBox(Modifier.fillMaxSize(), shape = RoundedCornerShape(bottomStart = 40.dp, bottomEnd = 40.dp))
            val quiet = MaterialTheme.colorScheme.surfaceContainer
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 34.dp)
            ) {
                Box(Modifier.size(width = 230.dp, height = 58.dp).clip(RoundedCornerShape(20.dp)).background(quiet))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.size(width = 148.dp, height = 56.dp).clip(CircleShape).background(quiet))
                    Box(Modifier.size(width = 112.dp, height = 56.dp).clip(CircleShape).background(quiet))
                }
            }
        }
        SkeletonBox(
            modifier = Modifier.padding(start = 20.dp, top = 32.dp, bottom = 16.dp).size(width = 200.dp, height = 26.dp),
            shape = ExpressiveShapes.small
        )
        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            repeat(3) { SkeletonBox(modifier = Modifier.size(width = 132.dp, height = 194.dp), shape = RoundedCornerShape(22.dp)) }
        }
    }
}
