package `in`.iambhvsh.haze.presentation.tv

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** TV dimensions derived from the real window (960x540 dp reference canvas). Avoid raw dp/sp on TV screens. */
@Immutable
data class TvDimens(
    val scale: Float,
    val gutter: Dp,
    val gutterVertical: Dp,
    val gutterTight: Dp,
    val railGap: Dp,
    val rowGap: Dp,
    val topBarHeight: Dp,
    val posterCardWidth: Dp,
    val posterCardHeight: Dp,
    val landscapeCardWidth: Dp,
    val landscapeCardHeight: Dp,
    val cardTitleHeight: Dp,
    val heroHeight: Dp,
    val backdropHeroHeight: Dp,
    val buttonHeight: Dp,
    val chipHeight: Dp,
    val focusRingWidth: Dp,
    val focusScale: Float,
    val minTarget: Dp,
    val navRailWidth: Dp,
    val navRailItemHeight: Dp,
    val sidePanelWidth: Dp,
    val listRowHeight: Dp,
    val listRowGap: Dp,
    val paddingSmall: Dp,
    val paddingMedium: Dp,
    val paddingLarge: Dp,
    val cardElevation: Dp,
    val keyboardKeyWidth: Dp,
    val keyboardKeyHeight: Dp,
    val progressBarHeight: Dp,
    val avatarSize: Dp,
    val dividerThickness: Dp,
    val episodeThumbWidth: Dp,
    val episodeThumbHeight: Dp
) {
    companion object {
        /** How many full cards a rail shows before the next one peeks in. */
        const val POSTERS_PER_RAIL = 6
        const val LANDSCAPE_PER_RAIL = 4

        /** The peek: the fraction of a card that stays visible past the last full one. */
        private const val PEEK = 0.4f

        fun of(widthDp: Int, heightDp: Int): TvDimens {
            val scale = (widthDp / 960f).coerceIn(0.78f, 1.35f)
            val short = (heightDp / 540f).coerceIn(0.62f, 1.3f)
            val s = minOf(scale, short)

            fun v(base: Float): Dp = (base * s).dp

            // 5% of the window on each side is the overscan-safe band.
            val gutter = (widthDp * 0.05f).dp
            val railGap = v(12f)
            val safeWidth = widthDp.dp - gutter * 2
            // n full cards, n gaps (the last one sits before the peek) and the peek itself.
            val posterCardWidth = (safeWidth - railGap * POSTERS_PER_RAIL) / (POSTERS_PER_RAIL + PEEK)
            val landscapeCardWidth = (safeWidth - railGap * LANDSCAPE_PER_RAIL) / (LANDSCAPE_PER_RAIL + PEEK)
            val listRowHeight = v(64f)

            return TvDimens(
                scale = s,
                gutter = gutter,
                gutterVertical = (heightDp * 0.05f).dp,
                gutterTight = v(24f),
                railGap = railGap,
                rowGap = v(24f),
                topBarHeight = v(56f),
                posterCardWidth = posterCardWidth,
                posterCardHeight = posterCardWidth * 3 / 2,
                landscapeCardWidth = landscapeCardWidth,
                landscapeCardHeight = landscapeCardWidth * 9 / 16,
                cardTitleHeight = v(24f),
                heroHeight = (heightDp * 0.56f).dp,
                backdropHeroHeight = (heightDp * 0.42f).dp,
                buttonHeight = v(48f),
                chipHeight = v(40f),
                focusRingWidth = v(3f),
                focusScale = 1.09f,
                minTarget = v(48f),
                navRailWidth = v(104f),
                navRailItemHeight = v(64f),
                sidePanelWidth = v(420f),
                listRowHeight = listRowHeight,
                listRowGap = v(10f),
                paddingSmall = v(8f),
                paddingMedium = v(16f),
                paddingLarge = v(24f),
                cardElevation = v(16f),
                keyboardKeyWidth = v(64f),
                keyboardKeyHeight = v(52f),
                progressBarHeight = v(4f),
                avatarSize = v(72f),
                dividerThickness = v(1f),
                episodeThumbWidth = listRowHeight * 16 / 9,
                episodeThumbHeight = listRowHeight
            )
        }
    }
}

val LocalTvDimens = staticCompositionLocalOf { TvDimens.of(960, 540) }
