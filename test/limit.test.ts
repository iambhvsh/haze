import { Hono } from "hono";
import { describe, expect, it } from "vitest";
import type { Env } from "../src/env";
import { createLimiter } from "../src/limit";

function makeTestApp() {
  const limiter = createLimiter();
  const app = new Hono<{ Bindings: Env }>();
  app.use("*", limiter.middleware);
  app.get("/ping", (c) => c.json({ ok: true }));
  return { app, limiter };
}

describe("createLimiter", () => {
  it("allows requests within limit and sets headers", async () => {
    const { app } = makeTestApp();
    const env: Env = { TMDB_API_KEY: "test-key", RATE_LIMIT_MAX: "2", RATE_LIMIT_WINDOW_MS: "60000" };

    const first = await app.request("/ping", { headers: { "cf-connecting-ip": "1.2.3.4" } }, env);
    expect(first.status).toBe(200);
    expect(first.headers.get("X-RateLimit-Limit")).toBe("2");
    expect(first.headers.get("X-RateLimit-Remaining")).toBe("1");

    const second = await app.request("/ping", { headers: { "cf-connecting-ip": "1.2.3.4" } }, env);
    expect(second.status).toBe(200);
    expect(second.headers.get("X-RateLimit-Remaining")).toBe("0");
  });

  it("returns 429 with Retry-After when limit is exceeded", async () => {
    const { app } = makeTestApp();
    const env: Env = { TMDB_API_KEY: "test-key", RATE_LIMIT_MAX: "1", RATE_LIMIT_WINDOW_MS: "60000" };

    await app.request("/ping", { headers: { "cf-connecting-ip": "5.6.7.8" } }, env);
    const blocked = await app.request("/ping", { headers: { "cf-connecting-ip": "5.6.7.8" } }, env);

    expect(blocked.status).toBe(429);
    expect(blocked.headers.get("Retry-After")).toBeTruthy();
    expect(await blocked.json()).toEqual({ ok: false, error: "Too many requests" });
  });

  it("tracks limits separately per client IP", async () => {
    const { app } = makeTestApp();
    const env: Env = { TMDB_API_KEY: "test-key", RATE_LIMIT_MAX: "1", RATE_LIMIT_WINDOW_MS: "60000" };

    const a = await app.request("/ping", { headers: { "cf-connecting-ip": "10.0.0.1" } }, env);
    const b = await app.request("/ping", { headers: { "cf-connecting-ip": "10.0.0.2" } }, env);

    expect(a.status).toBe(200);
    expect(b.status).toBe(200);
  });

  it("uses native RATE_LIMITER binding when available", async () => {
    const { app } = makeTestApp();
    let calls = 0;
    const env: Env = {
      TMDB_API_KEY: "test-key",
      RATE_LIMITER: {
        async limit() {
          calls += 1;
          return { success: calls === 1 };
        },
      },
    };

    const allowed = await app.request("/ping", { headers: { "cf-connecting-ip": "203.0.113.1" } }, env);
    const blocked = await app.request("/ping", { headers: { "cf-connecting-ip": "203.0.113.1" } }, env);

    expect(allowed.status).toBe(200);
    expect(blocked.status).toBe(429);
    expect(blocked.headers.get("Retry-After")).toBe("60");
  });
});
