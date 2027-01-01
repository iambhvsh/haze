# Haze Cloud

Backend API and TMDB proxy for Haze, built on Cloudflare Workers.

## Stack

- Runtime: Cloudflare Workers (`wrangler`)
- Framework: Hono
- Language: TypeScript (strict mode, no `any`)
- Validation: Zod
- Tests: Vitest
- Package manager: `pnpm`

## Commands

```sh
pnpm install
pnpm dev
pnpm typecheck
pnpm test
pnpm deploy
```

## Secrets

Set secrets with Wrangler (never commit `.dev.vars` or keys):

```sh
wrangler secret put TMDB_API_KEY
```

For local dev, create `.dev.vars`:

```env
TMDB_API_KEY=your_key_here
```
