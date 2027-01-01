# Haze Cloud Unified Backend Design

## Intent

Make `haze-cloud` a single stateless Cloudflare Worker backend shared by the Haze Android, Apple (macOS/iOS), and Windows apps. Clients talk to one base URL for shared third-party APIs instead of calling upstream services directly with duplicated headers, keys, and rate limits.

## Goals

- Centralize read-only third-party API proxies for all three platforms behind one Worker.
- Keep API keys and custom headers server-side.
- Share edge caching (`Cache-Control` and Cloudflare `cf.cacheTtl`) and per-IP rate limiting across routes.
- Preserve upstream response shapes so Android, Apple, and Windows clients only need base URL changes.
- Keep new source files single-word, lowercase, strict TypeScript, with Zod validation and Vitest coverage.

## Non-goals

- User accounts, authentication, or sessions.
- Database storage or cross-device sync (apps handle backups via local JSON files).
- Normalizing upstream JSON into custom Haze schemas.
- Proxying arbitrary user-supplied URLs or video streams.

## Approaches Considered

1. **Stateless edge proxy + updates endpoint (selected)**
   - Organize routes into focused modules (`tmdb`, `subtitles`, `anime`, `meta`, `updates`) inside the existing Hono Worker.
   - Tradeoff: fast to ship, zero database/auth burden, existing client parsers keep working. Does not provide cross-device sync, which is not needed because apps save local JSON backups.
2. **Edge proxy + accounts and D1 sync**
   - Adds auth and Cloudflare D1 storage for watchlists and progress.
   - Tradeoff: adds auth, migrations, and conflict handling across three platforms without clear benefit right now.
3. **Full normalized BFF**
   - Merges upstream responses into custom Haze schemas.
   - Tradeoff: forces parser rewrites across Android, Apple, and Windows.

## Routes

### Health
- `GET /health` -> `{ ok: true, service: "haze-cloud" }` (existing, uncached, not rate limited).

### TMDB (`src/proxy.ts`)
- `GET /tmdb/*` -> `https://api.themoviedb.org/3/*` (existing).
- Injects `TMDB_API_KEY`, forces `include_adult=false`, allowlists roots (`configuration`, `discover`, `genre`, `movie`, `person`, `search`, `trending`, `tv`, `watch`).
- Cache TTL: `search/` 120s, `trending/` 300s, `genre/` and `configuration` 3600s, default 600s.

### Subtitles (`src/subtitles.ts`)
- `GET /subtitles/opensubtitles/*` -> `https://rest.opensubtitles.org/search/*`
  - Injects `User-Agent` and `X-User-Agent` from `OPENSUBTITLES_USER_AGENT` (defaults to `TemporaryUserAgent` / app agent).
  - Validates path segments (no `..`, `\`, `%`, bounded length).
  - Cache TTL: 3600s.
- `GET /subtitles/subsource/*` -> `https://api.subsource.net/v1/*`
  - Allowlists first segment (`subtitles`, `movies`, `movie`, `series`, `search`).
  - Sends browser-compatible `User-Agent`.
  - Validates path segments and query keys/lengths.
  - Cache TTL: 1800s.

### Anime and Skip Times (`src/anime.ts`)
- `GET /anime/anizip/mappings` -> `https://api.ani.zip/mappings`
  - Forwards validated query parameters (`tmdb_id`, `anilist_id`, `mal_id`, `thetvdb_id`, `imdb_id`, `type`).
  - Cache TTL: 86400s.
- `GET /anime/aniskip/skip-times/:malId/:episode` -> `https://api.aniskip.com/v2/skip-times/:malId/:episode`
  - Validates positive integer `malId` and `episode`.
  - Forwards allowlisted query params (`types`, `episodeLength`).
  - Cache TTL: 86400s.
- `POST /anime/anilist` -> `https://graphql.anilist.co`
  - Validates JSON body with Zod: `{ query: string (1..8000), variables?: record }`.
  - Rejects bodies over 16 KB.
  - Does not cache `POST` responses at the edge unless explicitly keyed; sets `Cache-Control: private, max-age=300` or `no-store`. (Builder call: keep `no-store` for `POST` initially for simplicity and safety.)

### Metadata (`src/meta.ts`)
- `GET /meta/cinemeta/*` -> `https://v3-cinemeta.strem.io/meta/*`
  - Allowlists root (`series`, `movie`) and validates remaining segments (e.g. `tt1234567.json`).
  - Cache TTL: 3600s.

### App Updates (`src/updates.ts`)
- `GET /updates/:platform` where `platform` is `apple`, `android`, or `windows`.
  - Reads optional repo slug env vars (`APPLE_REPO`, `ANDROID_REPO`, `WINDOWS_REPO`, validated as `owner/repo`).
  - Returns 404 when a platform repo is not configured.
  - Optional `GITHUB_TOKEN` env secret sent as `Authorization: Bearer` to avoid GitHub rate limits.
  - Fetches `https://api.github.com/repos/<repo>/releases/latest` and returns `{ ok: true, platform, tag, version, url, publishedAt, notes }`.
  - Cache TTL: 900s.

## Shared Infrastructure

- `src/fetch.ts`: small helper wrapping upstream `fetch` with a request timeout (`AbortSignal.timeout(10_000)`), safe error mapping (`404` -> `404`, other upstream errors -> `502`, timeout/network error -> `504`), and JSON response headers. Never leaks upstream secrets or API keys in errors or logs.
- `src/limit.ts`: existing per-IP rate limiter applied to `/tmdb/*`, `/subtitles/*`, `/anime/*`, `/meta/*`, and `/updates/*`.
- CORS in `src/index.ts`: expand `allowMethods` from `["GET", "OPTIONS"]` to `["GET", "POST", "OPTIONS"]` so `POST /anime/anilist` works from webviews and desktop clients.
- `src/env.ts`: add optional env fields (`OPENSUBTITLES_USER_AGENT`, `GITHUB_TOKEN`, `APPLE_REPO`, `ANDROID_REPO`, `WINDOWS_REPO`) while keeping `TMDB_API_KEY` required.
- Observability: keep `observability.enabled` and `observability.traces.enabled` set to `true` in `wrangler.jsonc`.

## Left to the Builder

- Exact Zod regexes for path segment validation on OpenSubtitles, SubSource, and Cinemeta (must support dots in `tt1234567.json` for Cinemeta and colons/hyphens used in OpenSubtitles search paths).
- Query key allowlists and max value lengths for each upstream.
- Whether to include `X-Request-Id` forwarding only to logs (do not leak to third-party upstreams).
- Unit tests for each new route module and end-to-end tests in `test/app.test.ts` using mocked `fetch`.

## Verification

- `pnpm typecheck`
- `pnpm test`
- Confirm `wrangler.jsonc` retains observability settings and no secrets are committed.
