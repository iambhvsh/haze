# Changelog

All notable changes to `haze-cloud` are documented in this file.

## [1.0.0] - 2027-01-01

### Added
- `GET /tmdb/*` proxy with route allowlist, forced `include_adult=false`, keyless edge caching, and random-start round-robin key rotation via `TMDB_API_KEY` (single key or comma/newline separated keys) with single retry on upstream `429`.
- `GET /subtitles/opensubtitles/*` proxy with server-side `User-Agent` and `X-User-Agent` injection (`OPENSUBTITLES_USER_AGENT`, set to `Haze v1.0.0` in `wrangler.jsonc`).
- `GET /subtitles/subsource/*` proxy with route allowlist and query filtering.
- `GET /anime/anizip/mappings` and `GET /anime/aniskip/skip-times/:malId/:episode` proxies with strict parameter validation and sorted query keys (AniList stays direct on clients because its WAF blocks Worker egress IPs).
- `GET /meta/cinemeta/*` proxy for `series` and `movie` metadata.
- `GET /extensions` serving the bundled `data/extensions.json` catalog directly from the Worker.
- `GET /updates/:platform` (`apple`, `android`, `windows`) fetching GitHub releases from `GITHUB_REPO`, filtering stable releases by `<platform>-` tag prefix or `target_commitish` branch, with optional `GITHUB_TOKEN` rotation.
- Native Cloudflare `RATE_LIMITER` binding (`60` requests / `60s` per IP) in `wrangler.jsonc` with a bounded in-memory fallback (max 5000 buckets).
- Unified Worker-origin `caches.default` caching with `stale-while-revalidate`, `cacheTtlByStatus` (`404`: 60s, `5xx`: 0), and `X-Edge-Cache: HIT | MISS`.
- Weak `ETag` middleware (`hono/etag`) returning `304 Not Modified` on matching `If-None-Match`.
- `Server-Timing: app;dur=<ms>` header and structured JSON request logs with validated `X-Request-Id`.
- Upstream fetch hardening in `src/fetch.ts`: 10s timeouts, 2 MB streamed response body caps, sanitized `Retry-After` forwarding on `429`, and server-only logging of raw upstream status codes.
- Request hardening: 512-char URL length cap (`414`) and 10-param cap on forwarded query strings.
- `wrangler.jsonc` production config with `preview_urls: false`, `workers_dev: true`, and generated `worker-configuration.d.ts` types (replaces `@cloudflare/workers-types`).
- `.dev.vars.example` template for local Wrangler development (`.dev.vars` gitignored).
- Documentation in `README.md`, `docs/api.md`, `docs/architecture.md`, `docs/clients.md`, and `docs/deployment.md`.
- Unit and end-to-end Vitest suites across all modules.

## [0.1.0] - 2027-01-01

### Added
- Initial `haze-cloud` Cloudflare Worker setup with Hono, strict TypeScript, Zod, and Vitest (`88fe1bc`).
- `GET /health` endpoint with basic health test.
- SHA-pinned GitHub Actions workflow (`.github/workflows/cloud.yml`) for checks and Cloudflare deploy (`918d8b2`).
- Environment validation for Worker bindings with Zod (`4da2f4a`).
