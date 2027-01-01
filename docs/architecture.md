# Architecture

`haze-cloud` is a stateless Cloudflare Worker built with Hono and Zod. It sits between the Haze client apps (Android, Apple, Windows) and third-party read APIs so keys, headers, validation, caching, and rate limits live in one place.

## Request Flow

```mermaid
flowchart LR
  C["Android / Apple / Windows"] --> M["Security headers + CORS + request ID log"]
  M --> L["Per-IP rate limiter"]
  L --> V["Module validator (Zod + allowlist)"]
  V --> F["fetchUpstream (10s timeout + edge cache)"]
  F --> U["TMDB / OpenSubtitles / SubSource / AniZip / AniSkip / Cinemeta / GitHub"]
```

`/health` skips the rate limiter and upstream fetch.

## Module Boundaries

| File | Responsibility |
| --- | --- |
| `src/index.ts` | Hono app wiring, middleware, route handlers, error handlers |
| `src/env.ts` | Zod environment parsing (`parseEnv`) and `Env` binding type |
| `src/fetch.ts` | Shared upstream `fetch` wrapper, timeout handling, status mapping |
| `src/keys.ts` | Multi-key parser and random-start round-robin key rotator |
| `src/limit.ts` | Per-IP fixed-window rate limiter (`RATE_LIMITER` binding + bounded fallback) |
| `src/proxy.ts` | TMDB URL builder, route allowlist, query filtering, TTL lookup |
| `src/subtitles.ts` | OpenSubtitles and SubSource URL builders and TTL constants |
| `src/anime.ts` | AniZip and AniSkip validation and URL builders |
| `src/meta.ts` | Cinemeta URL builder and TTL constant |
| `src/extensions.ts` | Serves bundled `data/extensions.json` catalog |
| `src/updates.ts` | Platform repo lookup and GitHub release formatter |

## Security Boundaries

- No open proxying: every upstream origin is hardcoded and every dynamic path passes a strict allowlist and segment regex.
- Path traversal protection: `..`, `\`, and `%` are rejected before URL construction.
- Query filtering: only allowlisted or safe alphanumeric keys pass through, with length caps on values.
- Server-side credentials: `TMDB_API_KEY`, `OPENSUBTITLES_USER_AGENT`, and `GITHUB_TOKEN` are injected inside the Worker and never echoed in responses or error logs.
- Adult content lock: `include_adult=false` is forced on every TMDB request.
- URL and header caps: request URLs over 512 chars return `414`, forwarded query params are capped at 10, `X-Request-Id` is validated against `/^[a-zA-Z0-9._-]{1,64}$/`, and `Retry-After` is sanitized before forwarding.
- Keyless cache keys: TMDB edge cache entries in `caches.default` exclude `api_key`, so rotated keys share one cache entry.
- Bounded fallback limiter: when `RATE_LIMITER` is absent, the in-memory bucket map caps at 5000 entries and evicts the oldest entries to prevent memory exhaustion.

## Caching

All GET proxy routes send `Cache-Control: public, max-age=<ttl>, stale-while-revalidate=<swr>` and use Cloudflare `cacheTtlByStatus` (`200-299`: route TTL, `404`: 60s, `500-599`: 0). Query parameters are sorted alphabetically before fetching so clients share cache entries.

## Rate Limiting

Production uses Cloudflare's native `RATE_LIMITER` binding declared in `wrangler.jsonc` (`60` requests per `60` seconds per IP). When the binding is absent (local dev or unit tests), `src/limit.ts` falls back to an in-memory per-isolate limiter.

| Upstream | TTL | Reason |
| --- | --- | --- |
| TMDB `search/` | 120s | Search results change frequently |
| TMDB `trending/` | 300s | Trending lists update periodically |
| TMDB default (`movie/`, `tv/`, `person/`, `discover/`, `watch/`) | 600s | Balances freshness and upstream load |
| TMDB `genre/`, `configuration` | 3600s | Rarely changes |
| OpenSubtitles | 3600s | Subtitle lists are relatively stable |
| SubSource | 1800s | Moderate freshness |
| Cinemeta | 3600s | Episode metadata changes infrequently |
| AniZip | 86400s | ID mappings rarely change |
| AniSkip | 86400s | OP/ED timestamps are static once published |
| GitHub releases (`/updates/:platform`) | 900s | Avoids burning GitHub API quota |
| Extensions catalog (`/extensions`) | 900s | Bundled `data/extensions.json` shared across all three apps (SWR 3600s) |

## Rate Limiting

The limiter runs in memory per Worker isolate with defaults of 60 requests per 60 seconds per IP. It uses `cf-connecting-ip` first, then the first `x-forwarded-for` entry.

If you need strict global limits across all Cloudflare edge POPs, swap `createLimiter()` for a Cloudflare Rate Limiting binding or Durable Object.
