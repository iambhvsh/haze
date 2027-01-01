# Haze Cloud

Unified stateless backend for Haze (Android, Apple, and Windows), built on Cloudflare Workers.

## Stack

- Runtime: Cloudflare Workers (`wrangler`)
- Framework: Hono
- Language: TypeScript (strict mode, no `any`)
- Validation: Zod
- Tests: Vitest
- Package manager: `pnpm`

## Project Layout

```text
data/
  extensions.json  Bundled shared extensions catalog
src/
  index.ts       Hono app wiring, CORS, logging, error handlers
  env.ts         Environment schema and parsing
  fetch.ts       Shared upstream fetch helper (timeouts, error mapping)
  keys.ts        Multi-key parsing and random-start round-robin rotation
  limit.ts       Per-IP rate limiting middleware
  proxy.ts       TMDB v3 proxy URL builder and cache TTLs
  subtitles.ts   OpenSubtitles and SubSource URL builders
  anime.ts       AniZip and AniSkip URL builders
  meta.ts        Cinemeta metadata URL builder
  extensions.ts  Serves bundled data/extensions.json catalog
  updates.ts     GitHub latest-release lookup for client updates
test/
  app.test.ts    End-to-end route tests
  env.test.ts    Environment validation tests
  keys.test.ts   Key parsing and round-robin rotation tests
  limit.test.ts  Rate limiter tests
  proxy.test.ts  TMDB builder tests
  subtitles.test.ts
  anime.test.ts
  meta.test.ts
  updates.test.ts
docs/
  api.md           Endpoint reference for Android, Apple, and Windows clients
  architecture.md  Request flow, security boundaries, and caching
  clients.md       Per-platform migration checklist
  deployment.md    Local setup, secrets, CI/CD, and troubleshooting
  superpowers/specs/
```

## Documentation

- [API reference](docs/api.md) - endpoints, query rules, cache TTLs, and error format
- [Architecture](docs/architecture.md) - request flow, module boundaries, security, and caching
- [Client integration](docs/clients.md) - base URL migration guide for Android, Apple, and Windows
- [Deployment and ops](docs/deployment.md) - local dev, Wrangler secrets, CI/CD, and troubleshooting
- [Design spec](docs/superpowers/specs/2027-01-01-unified-backend-design.md) - initial design decisions

## Commands

```sh
pnpm install
pnpm dev
pnpm typecheck
pnpm test
pnpm deploy
```

## Environment and Secrets

Required secret:

- `TMDB_API_KEY` - single TMDB v3 API key, or comma/newline separated keys rotated round-robin with random start

Optional variables and secrets:

- `RATE_LIMIT_MAX` - max requests per window per IP (default `60`)
- `RATE_LIMIT_WINDOW_MS` - rate limit window in ms (default `60000`)
- `OPENSUBTITLES_USER_AGENT` - User-Agent sent to OpenSubtitles (default `TemporaryUserAgent`)
- `GITHUB_TOKEN` - single GitHub token, or comma/newline separated tokens rotated round-robin for release checks
- `GITHUB_REPO` - GitHub `owner/repo` slug for `/updates/:platform` (branches: `apple`, `android`, `windows`)

Set secrets with Wrangler (never commit `.dev.vars` or keys):

```sh
wrangler secret put TMDB_API_KEY
```

For local dev, create `.dev.vars`:

```env
TMDB_API_KEY=your_key_here
```

## Rate Limiting

All proxy routes (`/tmdb/*`, `/subtitles/*`, `/anime/*`, `/meta/*`, `/updates/*`) enforce per-IP limits with `X-RateLimit-Limit`, `X-RateLimit-Remaining`, `X-RateLimit-Reset`, and `429` + `Retry-After`.

In-memory rate limiting runs per Worker isolate. For strict global enforcement across Cloudflare POPs, attach a Cloudflare Rate Limiting binding or Durable Object.

## CI and Deployment

GitHub Actions (`.github/workflows/cloud.yml`) runs `pnpm typecheck` and `pnpm test` on pushes and pull requests to `cloud`. Deploys run automatically on pushes to `cloud` once these repository secrets are set:

- `CLOUDFLARE_API_TOKEN`
- `CLOUDFLARE_ACCOUNT_ID`
