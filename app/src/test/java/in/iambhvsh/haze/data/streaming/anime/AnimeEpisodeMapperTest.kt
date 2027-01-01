package `in`.iambhvsh.haze.data.streaming.anime

import org.junit.Assert.assertEquals
import org.junit.Test

class AnimeEpisodeMapperTest {

    private fun bleachChain(): List<AnimeEpisodeMapper.Entry> = listOf(
        AnimeEpisodeMapper.Entry(
            anilistId = 269,
            malId = 269,
            titles = listOf("BLEACH", "Bleach"),
            episodeCount = 366,
            sequelId = 116674,
            episodes = listOf(
                AnimeEpisodeMapper.EpisodeMapping(
                    anilistEpisode = 40,
                    season = 2,
                    number = 20,
                    absoluteEpisode = 40,
                    airDate = "2005-07-12"
                )
            )
        ),
        AnimeEpisodeMapper.Entry(
            anilistId = 116674,
            malId = 41467,
            titles = listOf("BLEACH: Sennen Kessen-hen"),
            episodeCount = 13,
            sequelId = 159322,
            episodes = emptyList()
        ),
        AnimeEpisodeMapper.Entry(
            anilistId = 159322,
            malId = 53998,
            titles = listOf("BLEACH: Sennen Kessen-hen - Ketsubetsu-tan"),
            episodeCount = 13,
            sequelId = 169755,
            episodes = listOf(
                AnimeEpisodeMapper.EpisodeMapping(
                    anilistEpisode = 7,
                    season = 17,
                    number = 20,
                    absoluteEpisode = 386,
                    airDate = "2023-08-19"
                )
            )
        )
    )

    @Test
    fun airDateBeatsTvdbSeasonCollision() {
        val ref = AnimeEpisodeMapper.resolveChainEpisode(
            chain = bleachChain(),
            season = 2,
            episode = 20,
            airDate = "2023-08-19",
            absoluteEpisode = null
        )
        assertEquals(159322, ref?.anilistId)
        assertEquals(7, ref?.episode)
    }

    @Test
    fun airDateAllowsOneDayTimezoneShift() {
        val ref = AnimeEpisodeMapper.resolveChainEpisode(
            chain = bleachChain(),
            season = 2,
            episode = 20,
            airDate = "2023-08-20",
            absoluteEpisode = null
        )
        assertEquals(159322, ref?.anilistId)
        assertEquals(7, ref?.episode)
    }

    @Test
    fun cumulativeOffsetResolvesCourWithoutAirDate() {
        val ref = AnimeEpisodeMapper.resolveChainEpisode(
            chain = bleachChain(),
            season = 2,
            episode = 20,
            airDate = null,
            absoluteEpisode = 366 + 20
        )
        assertEquals(159322, ref?.anilistId)
        assertEquals(7, ref?.episode)
    }
}
