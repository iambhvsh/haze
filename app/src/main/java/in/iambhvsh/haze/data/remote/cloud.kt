package `in`.iambhvsh.haze.data.remote

/** Single source of truth for the Haze Cloud Worker base URL and routes. */
object HazeCloud {
    const val HOST = "haze-cloud.iam-bhvsh.workers.dev"
    const val BASE_URL = "https://$HOST"
    const val TMDB_BASE_URL = "$BASE_URL/tmdb/"
    const val OPENSUBTITLES_URL = "$BASE_URL/subtitles/opensubtitles"
    const val SUBSOURCE_URL = "$BASE_URL/subtitles/subsource"
    const val ANIZIP_URL = "$BASE_URL/anime/anizip"
    const val ANISKIP_URL = "$BASE_URL/anime/aniskip"
    const val INTRODB_URL = "$BASE_URL/skip/introdb/segments"
    const val EXTENSIONS_URL = "$BASE_URL/extensions"
}
