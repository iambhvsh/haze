package `in`.iambhvsh.haze.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenSubtitlesRankingTest {

    @Test
    fun matchesExactSeasonEpisodeFormats() {
        assertTrue(OpenSubtitlesRepository.matchesSeasonEpisode("Sample.Series.S02E20.1080p.WEB.H264", 2, 20))
        assertTrue(OpenSubtitlesRepository.matchesSeasonEpisode("Sample Series S2E20", 2, 20))
        assertTrue(OpenSubtitlesRepository.matchesSeasonEpisode("Sample.Series.2x20.720p", 2, 20))
        assertFalse(OpenSubtitlesRepository.matchesSeasonEpisode("[Group] Sample Series - 220", 2, 20))
        assertFalse(OpenSubtitlesRepository.matchesSeasonEpisode("Sample.Series.S02E200.1080p", 2, 20))
    }

    @Test
    fun boostsExactMatchOverAbsoluteNumberWhenSeasonGreaterThanOne() {
        val ranked = OpenSubtitlesRepository.rankSubtitles(
            subtitles = listOf(
                OpenSubtitlesRepository.OpenSubtitle(
                    fileId = "1",
                    url = "https://example.com/1.srt.gz",
                    format = "srt",
                    languageName = "English",
                    languageCode = "en",
                    hearingImpaired = false,
                    downloads = 5000,
                    release = "[Group] Sample Series - 220"
                ),
                OpenSubtitlesRepository.OpenSubtitle(
                    fileId = "2",
                    url = "https://example.com/2.srt.gz",
                    format = "srt",
                    languageName = "English",
                    languageCode = "en",
                    hearingImpaired = false,
                    downloads = 120,
                    release = "Sample.Series.Arc2.S02E20.1080p.WEB-DL"
                )
            ),
            season = 2,
            episode = 20
        )

        assertEquals(listOf("2", "1"), ranked.map { it.fileId })
    }
}
