package `in`.iambhvsh.haze.presentation.details

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.remote.model.AnimeDetailsDto
import `in`.iambhvsh.haze.data.remote.model.EpisodeDto
import `in`.iambhvsh.haze.presentation.components.SkeletonBox
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

internal fun AnimeDetailsDto.firstPlayableSeason(): Int =
    seasons?.filter { it.seasonNumber > 0 && it.episodeCount > 0 }?.minByOrNull { it.seasonNumber }?.seasonNumber
        ?: seasons?.firstOrNull()?.seasonNumber
        ?: 1

/** Movies download through the same path as episodes, as season 1 episode 1. */
internal fun AnimeDetailsDto.asMovieEpisode() = EpisodeDto(
    id = id,
    name = name,
    overview = overview,
    voteAverage = voteAverage,
    voteCount = voteCount ?: 0,
    airDate = date,
    episodeNumber = 1,
    seasonNumber = 1,
    stillPath = backdropPath,
    productionCode = "",
    runtime = runtime,
    showId = id
)

internal fun EpisodeDto.isReleased(): Boolean {
    val date = airDate?.takeIf { it.isNotBlank() } ?: return true
    return runCatching { !LocalDate.parse(date).isAfter(LocalDate.now()) }.getOrDefault(true)
}

internal fun formatDate(isoDate: String, pattern: String): String =
    runCatching { LocalDate.parse(isoDate).format(DateTimeFormatter.ofPattern(pattern, Locale.getDefault())) }
        .getOrDefault(isoDate)

/** "Today", "Tomorrow", "Friday", then the date. */
@Composable
internal fun friendlyDate(isoDate: String): String {
    val date = runCatching { LocalDate.parse(isoDate) }.getOrNull() ?: return isoDate
    val locale = LocalLocale.current.platformLocale
    return when (ChronoUnit.DAYS.between(LocalDate.now(), date)) {
        0L -> stringResource(R.string.hi_today)
        1L -> stringResource(R.string.day_tomorrow)
        in 2L..6L -> date.format(DateTimeFormatter.ofPattern("EEEE", locale))
        else -> date.format(DateTimeFormatter.ofPattern(if (date.year == LocalDate.now().year) "d MMMM" else "d MMMM yyyy", locale))
    }
}

@Composable
internal fun formatRuntime(minutes: Int): String =
    if (minutes >= 60) stringResource(R.string.misc_duration_hm, minutes / 60, minutes % 60)
    else stringResource(R.string.misc_duration_m, minutes)

/** Pulling the page down past its top closes it back into the card it opened from. */
private class PullToClose(
    private val thresholdPx: Float,
    private val scope: kotlinx.coroutines.CoroutineScope,
    private val onClose: () -> Unit
) {
    private val offset = androidx.compose.animation.core.Animatable(0f)
    val distance: Float get() = offset.value
    private var closing = false

    val connection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            if (available.y < 0f && offset.value > 0f && !closing) {
                val used = maxOf(available.y, -offset.value)
                scope.launch { offset.snapTo(offset.value + used) }
                return Offset(0f, used)
            }
            return Offset.Zero
        }

        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
            if (source == NestedScrollSource.UserInput && available.y > 0f && !closing) {
                val next = (offset.value + available.y * 0.45f).coerceAtMost(thresholdPx * 1.6f)
                scope.launch { offset.snapTo(next) }
                return Offset(0f, available.y)
            }
            return Offset.Zero
        }

        override suspend fun onPreFling(available: Velocity): Velocity {
            if (offset.value <= 0f) return Velocity.Zero
            if (offset.value > thresholdPx || (available.y > 2_000f && offset.value > thresholdPx / 3f)) {
                closing = true
                // Pop immediately so the shared-element poster flies back to its source card
                // from the finger's release point instead of jumping off the bottom edge first.
                onClose()
            } else {
                offset.animateTo(
                    targetValue = 0f,
                    initialVelocity = available.y.coerceAtMost(0f) * 0.25f,
                    animationSpec = androidx.compose.animation.core.spring(
                        dampingRatio = androidx.compose.animation.core.Spring.DampingRatioNoBouncy,
                        stiffness = androidx.compose.animation.core.Spring.StiffnessMedium
                    )
                )
            }
            return available
        }
    }
}

@Composable
private fun rememberPullToClose(onClose: () -> Unit): PullToClose {
    val latestClose by rememberUpdatedState(onClose)
    val scope = rememberCoroutineScope()
    val thresholdPx = with(LocalDensity.current) { 120.dp.toPx() }
    return remember(thresholdPx, scope) { PullToClose(thresholdPx, scope) { latestClose() } }
}

/** Shown when nothing is known yet, as when a link opens the app. */
@Composable
internal fun DetailsSkeleton() {
    Column(Modifier.fillMaxSize()) {
        SkeletonBox(Modifier.fillMaxWidth().height(detailsHeroHeight), shape = RoundedCornerShape(bottomStart = 40.dp, bottomEnd = 40.dp))
        DetailsBodySkeleton()
    }
}

/** The Play button, the four actions and the text, in their places. */
@Composable
internal fun DetailsBodySkeleton() {
    Column(Modifier.widthIn(max = 720.dp).padding(horizontal = 16.dp, vertical = 8.dp)) {
        SkeletonBox(Modifier.fillMaxWidth().height(80.dp), shape = CircleShape)
        Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth().padding(top = 22.dp)) {
            repeat(4) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    SkeletonBox(Modifier.size(60.dp), shape = CircleShape)
                    SkeletonBox(Modifier.padding(top = 10.dp).size(width = 48.dp, height = 12.dp), shape = CircleShape)
                }
            }
        }
        repeat(4) { line ->
            SkeletonBox(Modifier.padding(top = if (line == 0) 32.dp else 12.dp).fillMaxWidth(if (line == 3) 0.55f else 1f).height(14.dp), shape = CircleShape)
        }
    }
}
