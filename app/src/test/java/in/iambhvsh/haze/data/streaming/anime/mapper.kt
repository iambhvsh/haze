package `in`.iambhvsh.haze.data.streaming.anime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AnimeEpisodeMapperTest {

    private fun multiCourChain(): List<AnimeEpisodeMapper.Entry> = listOf(
        AnimeEpisodeMapper.Entry(
            anilistId = 100,
            malId = 100,
            titles = listOf("SAMPLE SERIES", "Sample Series"),
            episodeCount = 366,
            sequelId = 200,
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
            anilistId = 200,
            malId = 201,
            titles = listOf("Sample Series: Arc One"),
            episodeCount = 13,
            sequelId = 300,
            episodes = emptyList()
        ),
        AnimeEpisodeMapper.Entry(
            anilistId = 300,
            malId = 301,
            titles = listOf("Sample Series: Arc Two"),
            episodeCount = 13,
            sequelId = 400,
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
            chain = multiCourChain(),
            season = 2,
            episode = 20,
            airDate = "2023-08-19",
            absoluteEpisode = null
        )
        assertEquals(300, ref?.anilistId)
        assertEquals(7, ref?.episode)
    }

    @Test
    fun airDateAllowsOneDayTimezoneShift() {
        val ref = AnimeEpisodeMapper.resolveChainEpisode(
            chain = multiCourChain(),
            season = 2,
            episode = 20,
            airDate = "2023-08-20",
            absoluteEpisode = null
        )
        assertEquals(300, ref?.anilistId)
        assertEquals(7, ref?.episode)
    }

    @Test
    fun cumulativeOffsetResolvesCourWithoutAirDate() {
        val ref = AnimeEpisodeMapper.resolveChainEpisode(
            chain = multiCourChain(),
            season = 2,
            episode = 20,
            airDate = null,
            absoluteEpisode = 366 + 20
        )
        assertEquals(300, ref?.anilistId)
        assertEquals(7, ref?.episode)
    }

    @Test
    fun truncatedChainRejectsWrongEraTvdbFallback() {
        val ref = AnimeEpisodeMapper.resolveChainEpisode(
            chain = listOf(multiCourChain().first()),
            season = 2,
            episode = 20,
            airDate = "2023-08-19",
            absoluteEpisode = 366 + 20
        )
        assertNull(ref)
    }

    @Test
    fun multiCourOffsetResolvesStandaloneCourEntry() {
        val ref = AnimeEpisodeMapper.resolveChainEpisode(
            chain = multiCourChain(),
            season = 2,
            episode = 26,
            airDate = "2023-09-30",
            absoluteEpisode = 366 + 26
        )
        assertEquals(300, ref?.anilistId)
        assertEquals(13, ref?.episode)
        assertEquals("Sample Series: Arc Two", ref?.titles?.firstOrNull())
    }

    @Test
    fun sameDayDoubleEpisodeDisambiguatesByAbsoluteOrSeasonNumber() {
        val chain = listOf(
            AnimeEpisodeMapper.Entry(
                anilistId = 100,
                malId = 100,
                titles = listOf("Sample Series"),
                episodeCount = 366,
                sequelId = 200,
                episodes = emptyList()
            ),
            AnimeEpisodeMapper.Entry(
                anilistId = 200,
                malId = 201,
                titles = listOf("Sample Series: Arc One"),
                episodeCount = 13,
                sequelId = 300,
                episodes = emptyList()
            ),
            AnimeEpisodeMapper.Entry(
                anilistId = 300,
                malId = 301,
                titles = listOf("Sample Series: Arc Two"),
                episodeCount = 13,
                sequelId = 400,
                episodes = listOf(
                    AnimeEpisodeMapper.EpisodeMapping(
                        anilistEpisode = 12,
                        season = 17,
                        number = 25,
                        absoluteEpisode = 391,
                        airDate = "2023-09-30"
                    ),
                    AnimeEpisodeMapper.EpisodeMapping(
                        anilistEpisode = 13,
                        season = 17,
                        number = 26,
                        absoluteEpisode = 392,
                        airDate = "2023-09-30"
                    )
                )
            )
        )

        val second = AnimeEpisodeMapper.resolveChainEpisode(
            chain = chain,
            season = 2,
            episode = 26,
            airDate = "2023-09-30",
            absoluteEpisode = 366 + 26
        )
        assertEquals(300, second?.anilistId)
        assertEquals(13, second?.episode)

        val first = AnimeEpisodeMapper.resolveChainEpisode(
            chain = chain,
            season = 2,
            episode = 25,
            airDate = "2023-09-30",
            absoluteEpisode = 366 + 25
        )
        assertEquals(300, first?.anilistId)
        assertEquals(12, first?.episode)
    }
}
