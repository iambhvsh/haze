# Deployment and Operations

## Local Development

1. Install dependencies:

   ```sh
   pnpm install
   ```

2. Create `.dev.vars` (gitignored, never commit it):

   ```env
   # Single key or comma-separated keys for round-robin rotation
   TMDB_API_KEY=your_tmdb_v3_key
   # Optional overrides
   RATE_LIMIT_MAX=60
   RATE_LIMIT_WINDOW_MS=60000
   OPENSUBTITLES_USER_AGENT=Haze/1.0
   GITHUB_REPO=owner/repo
   # Single token or comma-separated tokens for round-robin rotation
   GITHUB_TOKEN=your_github_token
   ```

3. Start the local Worker:

   ```sh
   pnpm dev
   ```

4. Check health:

   ```sh
   curl http://localhost:8787/health
   ```

## Production Secrets and Variables

Set sensitive values as Wrangler secrets:

```sh
wrangler secret put TMDB_API_KEY
wrangler secret put GITHUB_TOKEN
```

Non-secret configuration (`RATE_LIMIT_MAX`, `RATE_LIMIT_WINDOW_MS`, `OPENSUBTITLES_USER_AGENT`, `GITHUB_REPO`) can be set as Wrangler vars or in the Cloudflare dashboard under Worker Settings > Variables and Secrets.

After changing bindings in `wrangler.jsonc`, run:

```sh
pnpm types
```

Keep `observability.enabled` and `observability.traces.enabled` set to `true` in `wrangler.jsonc`.

## CI/CD

GitHub Actions (`.github/workflows/cloud.yml`) runs:

- `pnpm typecheck`
- `pnpm test`

On pushes to the `cloud` branch, it deploys with Wrangler when these repository secrets exist:

- `CLOUDFLARE_API_TOKEN`
- `CLOUDFLARE_ACCOUNT_ID`

## Manual Deploy

```sh
pnpm typecheck && pnpm test && pnpm deploy
```

## Troubleshooting

- `500 Internal server error` on `/tmdb/*`: verify `TMDB_API_KEY` is set in `.dev.vars` (local) or Wrangler secrets (prod).
- `404 Updates repository not configured` on `/updates/:platform`: set `GITHUB_REPO` to a valid `owner/repo` slug.
- `429 Too many requests`: wait for `Retry-After` seconds or raise `RATE_LIMIT_MAX`.
- `504 Upstream request timed out`: upstream did not respond within 10 seconds. Check upstream status and Worker logs by `X-Request-Id`.
