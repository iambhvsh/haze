# Client Integration Guide

Replace direct upstream base URLs in each Haze client with your `haze-cloud` origin (`BASE_URL`). Response bodies pass through unchanged except for `/updates/:platform`, which returns a normalized release object.

## URL Mapping

| Service | Old Upstream | Haze Cloud Route |
| --- | --- | --- |
| TMDB v3 | `https://api.themoviedb.org/3/*` | `GET {BASE_URL}/tmdb/*` |
| OpenSubtitles | `https://rest.opensubtitles.org/search/*` | `GET {BASE_URL}/subtitles/opensubtitles/*` |
| SubSource | `https://api.subsource.net/v1/*` | `GET {BASE_URL}/subtitles/subsource/*` |
| AniZip | `https://api.ani.zip/mappings` | `GET {BASE_URL}/anime/anizip/mappings` |
| AniSkip | `https://api.aniskip.com/v2/skip-times/:malId/:ep` | `GET {BASE_URL}/anime/aniskip/skip-times/:malId/:ep` |
| AniList GraphQL | `https://graphql.anilist.co` | Call directly from client (blocked on Worker egress IPs) |
| Cinemeta | `https://v3-cinemeta.strem.io/meta/*` | `GET {BASE_URL}/meta/cinemeta/*` |
| Extensions catalog | `raw.githubusercontent.com/.../extensions/index.json` | `GET {BASE_URL}/extensions` |
| App updates | `https://api.github.com/repos/<owner>/<repo>/releases` | `GET {BASE_URL}/updates/:platform` |

## Per-Platform Checklist

### Android
- Point TMDB client to `{BASE_URL}/tmdb` and remove client-side `api_key` and `include_adult` query params.
- Point `OpenSubtitlesRepository` to `{BASE_URL}/subtitles/opensubtitles` (User-Agent headers are added server-side).
- Point `SubSourceRepository` to `{BASE_URL}/subtitles/subsource`.
- Point `SkipTimesRepository` and `AnimeEpisodeMapper` to `{BASE_URL}/anime/anizip/mappings` and `{BASE_URL}/anime/aniskip/skip-times/...`. Keep AniList calls direct.
- Optionally check `{BASE_URL}/updates/android` once `GITHUB_REPO` is configured.

### Apple (macOS / iOS)
- Point `TMDB.swift` to `{BASE_URL}/tmdb` and drop client-side key injection.
- Point `Subtitles.swift` to `{BASE_URL}/subtitles/opensubtitles`.
- Point `IMDbEpisodes.swift` to `{BASE_URL}/meta/cinemeta`.
- Point `AnimeEpisodeMapper.swift` to `{BASE_URL}/anime/anizip/mappings` and `{BASE_URL}/anime/aniskip/skip-times/...`. Keep AniList calls direct.
- Point `Updates.swift` to `{BASE_URL}/updates/apple` once `GITHUB_REPO` is configured.

### Windows
- Point `TmdbClient.cs` to `{BASE_URL}/tmdb` and remove client-side `api_key`.
- Point `SubtitleService.cs` to `{BASE_URL}/subtitles/opensubtitles`.
- Point `SkipTimes.cs` to `{BASE_URL}/anime/anizip/mappings` and `{BASE_URL}/anime/aniskip/skip-times/...`. Keep AniList calls direct.
- Optionally check `{BASE_URL}/updates/windows` once `GITHUB_REPO` is configured.

## Client Best Practices

- Send an `X-Request-Id` header (UUID) on debug builds so Worker logs match client failures.
- Respect `429` and `Retry-After` with backoff.
- Keep user data (watch history, watchlists, settings) in the app's local JSON backup; `haze-cloud` does not store user state.
