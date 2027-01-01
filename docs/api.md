# Haze Cloud API Reference

Base URL is your deployed Worker origin (or `http://localhost:8787` during `pnpm dev`).

## Common Headers

- `X-Request-Id` - echoed from request or generated per request
- `X-RateLimit-Limit` - max requests allowed in the current window
- `X-RateLimit-Remaining` - remaining requests in the current window
- `X-RateLimit-Reset` - unix timestamp in seconds when the window resets
- `Retry-After` - seconds until retry (on `429`)

## Error Format

```json
{ "ok": false, "error": "Human-readable message" }
```

Status codes:

- `400` - invalid path, query parameter, platform, or JSON body
- `404` - unknown route, unconfigured updates repo, or upstream 404
- `413` - request body exceeds route limit
- `429` - rate limit exceeded
- `500` - unexpected server error
- `502` - upstream failure or malformed upstream payload
- `504` - upstream request timed out (10s default)

## Endpoints

### Health

- `GET /health`
  - Not rate limited, uncached.
  - Returns `{ "ok": true, "service": "haze-cloud" }`.

### TMDB

- `GET /tmdb/*`
  - Upstream: `https://api.themoviedb.org/3/*`
  - Injects `api_key` and forces `include_adult=false`.
  - Allowlisted roots: `configuration`, `discover`, `genre`, `movie`, `person`, `search`, `trending`, `tv`, `watch`.
  - Cache TTL: `search/` 120s, `trending/` 300s, `genre/` and `configuration` 3600s, default 600s.

### Subtitles

- `GET /subtitles/opensubtitles/*`
  - Upstream: `https://rest.opensubtitles.org/search/*`
  - Injects `User-Agent` and `X-User-Agent` from `OPENSUBTITLES_USER_AGENT`.
  - Example: `GET /subtitles/opensubtitles/imdbid-0137523/sublanguageid-eng`
  - Cache TTL: 3600s.

- `GET /subtitles/subsource/*`
  - Upstream: `https://api.subsource.net/v1/*`
  - Allowlisted roots: `subtitles`, `movies`, `movie`, `series`, `search`.
  - Cache TTL: 1800s.

### Anime and Skip Times

- `GET /anime/anizip/mappings`
  - Upstream: `https://api.ani.zip/mappings`
  - Allowed query params (at least one required): `tmdb_id`, `themoviedb_id`, `anilist_id`, `mal_id`, `thetvdb_id`, `imdb_id`, `type`.
  - Cache TTL: 86400s.

- `GET /anime/aniskip/skip-times/:malId/:episode`
  - Upstream: `https://api.aniskip.com/v2/skip-times/:malId/:episode`
  - `malId` and `episode` must be positive integers.
  - Allowed query params: `types` (repeatable), `episodeLength`.
  - Cache TTL: 86400s.

Note: AniList (`https://graphql.anilist.co`) blocks Cloudflare Worker egress IPs with `403`, so clients call AniList directly (no API key required).

### Metadata

- `GET /meta/cinemeta/*`
  - Upstream: `https://v3-cinemeta.strem.io/meta/*`
  - Allowlisted roots: `series`, `movie` (requires at least one segment after root).
  - Example: `GET /meta/cinemeta/series/tt0903747.json`
  - Cache TTL: 3600s.

### Extensions Catalog

- `GET /extensions`
  - Source: bundled `data/extensions.json` (no external upstream fetch).
  - Cache TTL: 900s (SWR 3600s).

### App Updates

- `GET /updates/:platform`
  - `platform`: `apple`, `android`, or `windows`.
  - Upstream: `https://api.github.com/repos/<repo>/releases?per_page=20`
  - Picks the latest stable release matching tag prefix `<platform>-` or `target_commitish` branch `<platform>`, falling back to the latest stable release when using per-platform repos.
  - Uses `GITHUB_REPO`.
  - Returns `404` when the platform repo is not configured.
  - Response:
    ```json
    {
      "ok": true,
      "platform": "apple",
      "tag": "v1.4.2",
      "version": "1.4.2",
      "url": "https://github.com/...",
      "publishedAt": "2027-01-01T00:00:00Z",
      "notes": "..."
    }
    ```
  - Cache TTL: 900s.

## Quick Examples

```sh
curl "http://localhost:8787/health"
curl "http://localhost:8787/tmdb/movie/550?language=en-US"
curl "http://localhost:8787/subtitles/opensubtitles/imdbid-0137523/sublanguageid-eng"
curl "http://localhost:8787/anime/anizip/mappings?anilist_id=20"
curl "http://localhost:8787/anime/aniskip/skip-times/20/1?types=op&types=ed&episodeLength=0"
curl "http://localhost:8787/meta/cinemeta/series/tt0903747.json"
curl "http://localhost:8787/extensions"
curl "http://localhost:8787/updates/apple"
```
