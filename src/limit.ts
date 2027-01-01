import type { MiddlewareHandler } from "hono";
import { type Env, parseEnv } from "./env";

interface Bucket {
  count: number;
  resetAt: number;
}

export interface RateLimiter {
  middleware: MiddlewareHandler<{ Bindings: Env }>;
  reset: () => void;
}

const PRUNE_THRESHOLD = 1000;
const MAX_BUCKETS = 5000;

export function createLimiter(): RateLimiter {
  const buckets = new Map<string, Bucket>();

  // Prune expired buckets above threshold, and evict oldest entries if still full to cap memory.
  const pruneExpired = (now: number): void => {
    if (buckets.size < PRUNE_THRESHOLD) {
      return;
    }
    for (const [key, bucket] of buckets) {
      if (now >= bucket.resetAt) {
        buckets.delete(key);
      }
    }
    while (buckets.size >= MAX_BUCKETS) {
      const oldestKey = buckets.keys().next().value;
      if (oldestKey === undefined) {
        break;
      }
      buckets.delete(oldestKey);
    }
  };

  const middleware: MiddlewareHandler<{ Bindings: Env }> = async (c, next) => {
    const config = parseEnv(c.env);
    // Use cf-connecting-ip when present; fall back to the first x-forwarded-for hop for local dev.
    const clientIp = c.req.header("cf-connecting-ip") ?? c.req.header("x-forwarded-for") ?? "local";
    const key = clientIp.split(",")[0]?.trim() || "local";

    // Prefer Cloudflare's native Rate Limiting binding in production.
    if (c.env.RATE_LIMITER) {
      const { success } = await c.env.RATE_LIMITER.limit({ key });
      if (!success) {
        c.header("Retry-After", "60");
        return c.json({ ok: false, error: "Too many requests" }, 429);
      }
      await next();
      return undefined;
    }

    const max = config.RATE_LIMIT_MAX;
    const windowMs = config.RATE_LIMIT_WINDOW_MS;
    const now = Date.now();

    pruneExpired(now);

    const existing = buckets.get(key);
    const bucket: Bucket =
      existing && now < existing.resetAt ? existing : { count: 0, resetAt: now + windowMs };

    bucket.count += 1;
    buckets.set(key, bucket);

    const remaining = Math.max(0, max - bucket.count);
    const resetSeconds = Math.ceil(bucket.resetAt / 1000);

    c.header("X-RateLimit-Limit", String(max));
    c.header("X-RateLimit-Remaining", String(remaining));
    c.header("X-RateLimit-Reset", String(resetSeconds));

    if (bucket.count > max) {
      const retryAfter = Math.max(1, Math.ceil((bucket.resetAt - now) / 1000));
      c.header("Retry-After", String(retryAfter));
      return c.json({ ok: false, error: "Too many requests" }, 429);
    }

    await next();
    return undefined;
  };

  return {
    middleware,
    reset: () => {
      buckets.clear();
    },
  };
}
