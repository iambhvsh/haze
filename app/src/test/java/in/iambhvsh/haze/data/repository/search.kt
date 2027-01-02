package `in`.iambhvsh.haze.data.repository

import `in`.iambhvsh.haze.data.remote.model.AnimeDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AnimeSearchResultsTest {
    @Test
    fun `keeps Japanese animation from both TV and movie title searches`() {
        val results = AnimeSearchResults.prepare(
            tvShows = listOf(anime(id = 1, name = "Frieren")),
            movies = listOf(anime(id = 2, name = "Spirited Away")),
            sortBy = "unknown"
        )

        assertEquals(listOf("tv", "movie"), results.map(AnimeDto::mediaType))
        assertEquals(listOf("Frieren", "Spirited Away"), results.map(AnimeDto::name))
    }

    @Test
    fun `keeps every kind of title, not only anime`() {
        val results = AnimeSearchResults.prepare(
            tvShows = listOf(
                anime(id = 1, name = "Naruto"),
                anime(id = 2, name = "Random drama", genres = listOf(18)),
                anime(id = 3, name = "Western animation", language = "en")
            ),
            movies = emptyList(),
            sortBy = "popularity.desc"
        )

        assertEquals(listOf("Naruto", "Random drama", "Western animation"), results.map(AnimeDto::name))
    }

    @Test
    fun `sorts combined results using the selected option`() {
        val results = AnimeSearchResults.prepare(
            tvShows = listOf(
                anime(id = 1, name = "Older", popularity = 10.0),
                anime(id = 2, name = "Popular", popularity = 90.0)
            ),
            movies = emptyList(),
            sortBy = "popularity.desc"
        )

        assertEquals(listOf("Popular", "Older"), results.map(AnimeDto::name))
        assertTrue(results.all { it.mediaType == "tv" })
    }

    @Test
    fun `filters items without poster and making-of documentaries`() {
        val results = AnimeSearchResults.prepare(
            tvShows = emptyList(),
            movies = listOf(
                anime(id = 1, name = "Mulholland Drive", genres = listOf(53, 18), voteCount = 6500),
                anime(id = 2, name = "No Poster Entry", genres = listOf(18), posterPath = null),
                anime(id = 3, name = "The Making of Mulholland Drive", genres = listOf(99), voteCount = 30),
                anime(id = 4, name = "Return to Mulholland Drive", genres = listOf(99), voteCount = 5),
                anime(id = 5, name = "My Mulholland", genres = listOf(99), voteCount = 2),
                anime(id = 6, name = "Free Solo", genres = listOf(99), voteCount = 2100)
            ),
            sortBy = "relevance",
            query = "mulholland"
        )

        assertEquals(listOf("Mulholland Drive", "Free Solo"), results.map(AnimeDto::name))
    }

    @Test
    fun `keeps exact documentary match when searched directly`() {
        val results = AnimeSearchResults.prepare(
            tvShows = emptyList(),
            movies = listOf(
                anime(id = 1, name = "Return to Mulholland Drive", genres = listOf(99), voteCount = 5)
            ),
            sortBy = "relevance",
            query = "return to mulholland drive"
        )

        assertEquals(listOf("Return to Mulholland Drive"), results.map(AnimeDto::name))
    }

    private fun anime(
        id: Int,
        name: String,
        genres: List<Int> = listOf(16),
        language: String = "ja",
        popularity: Double = 1.0,
        posterPath: String? = "/poster.jpg",
        voteCount: Int? = 100
    ) = AnimeDto(
        id = id,
        tvName = name,
        genreIds = genres,
        originalLanguage = language,
        popularity = popularity,
        posterPath = posterPath,
        voteCount = voteCount
    )
}
