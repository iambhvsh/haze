package `in`.iambhvsh.haze.presentation.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.remote.model.AnimeDto
import `in`.iambhvsh.haze.domain.model.Profile
import `in`.iambhvsh.haze.presentation.components.onArtwork
import `in`.iambhvsh.haze.presentation.profiles.ProfileSwitchButton
import kotlin.math.abs

/** "Movie · Comedy · 2026", in words a person would use. */
@Composable
internal fun HeroFacts(item: AnimeDto, modifier: Modifier = Modifier) {
    val kind = stringResource(if (item.isMovie) R.string.details_movie else R.string.kind_series)
    val genres = item.genreIds.orEmpty().filter { it != 16 }.take(2).mapNotNull { genreName(it) }
    val year = item.date.take(4).takeIf { it.length == 4 }
    Text(
        text = buildList {
            add(kind)
            addAll(genres)
            year?.let(::add)
        }.joinToString("  ·  "),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = onArtwork.copy(alpha = 0.88f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

/** Dots for the titles, the current one stretched. Drawn, not laid out, so it follows the finger. */
@Composable
internal fun PageMarks(pager: PagerState, count: Int, modifier: Modifier = Modifier) {
    val color = onArtwork
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Box(
        modifier
            .size(width = (count * 12 + 18).dp, height = 6.dp)
            .clearAndSetSemantics { }
            .drawBehind {
                val dot = 6.dp.toPx()
                val gap = 6.dp.toPx()
                val at = pager.currentPage + pager.currentPageOffsetFraction
                var x = 0f
                repeat(count) { index ->
                    val near = (1f - abs(at - index)).coerceIn(0f, 1f)
                    val width = dot + 18.dp.toPx() * near
                    drawRoundRect(
                        color.copy(alpha = 0.35f + 0.65f * near),
                        topLeft = Offset(if (rtl) size.width - x - width else x, 0f),
                        size = Size(width, dot),
                        cornerRadius = CornerRadius(dot / 2f)
                    )
                    x += width + gap
                }
            }
    )
}

/** The app's name and the way to other profiles, floating over the artwork. */
@Composable
internal fun HomeTopBar(
    profile: Profile?,
    onSwitchProfile: () -> Unit,
    onKidsTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 20.dp, end = 12.dp, top = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Black,
            color = Color.White,
            modifier = Modifier.weight(1f)
        )
        ProfileSwitchButton(profile = profile, onSwitch = onSwitchProfile, onKidsTap = onKidsTap)
    }
}
