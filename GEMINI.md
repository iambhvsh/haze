# Haze Cloud

Backend API and edge proxy for Haze on Cloudflare Workers (Hono, TypeScript strict, Zod, Vitest,
`pnpm`).

## Rules

- Plain, direct language. No AI slop, buzzwords, emojis, or em dashes.
- Single-word file names for new files (lowercase).
- Strict TypeScript end to end. No `any`, unchecked casts, non-null assertions (`!`), empty `catch`
  blocks, lint disables, or TODO stubs.
- Keep `observability.enabled` and `observability.traces.enabled` set to `true` in
  `wrangler.jsonc`.
- Run `wrangler types` after changing bindings in `wrangler.jsonc`.
- Never commit `.dev.vars`, API keys, or secrets.

## Verify

```sh
pnpm typecheck
pnpm test
```
