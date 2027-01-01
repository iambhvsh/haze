import { afterEach, describe, expect, it, vi } from "vitest";
import type { Env } from "../src/env";
import { createApp } from "../src/index";

const baseEnv: Env = {
  TMDB_API_KEY: "super-secret-tmdb-key",
  RATE_LIMIT_MAX: "20",
  RATE_LIMIT_WINDOW_MS: "60000",
};

describe("haze-cloud end-to-end", () => {
  afterEach(() => {
    vi.restoreAllMocks();
  });

  it("returns ok on /health with security and request ID headers", async () => {
    const { app } = createApp();
    const res = await app.request("/health", {}, baseEnv);

    expect(res.status).toBe(200);
    expect(await res.json()).toEqual({ ok: true, service: "haze-cloud" });
    expect(res.headers.get("X-Request-Id")).toBeTruthy();
    expect(res.headers.get("X-Content-Type-Options")).toBe("nosniff");
  });

  it("proxies valid TMDB GET routes without leaking api_key", async () => {
    const fetchSpy = vi.spyOn(globalThis, "fetch").mockResolvedValue(
      new Response(JSON.stringify({ id: 550, title: "Fight Club" }), {
        status: 200,
        headers: { "Content-Type": "application/json" },
      }),
    );

    const { app } = createApp();
    const res = await app.request(
      "/tmdb/movie/550?language=en-US",
      { headers: { "cf-connecting-ip": "192.0.2.1" } },
      baseEnv,
    );

    expect(res.status).toBe(200);
    expect(res.headers.get("Cache-Control")).toBe("public, max-age=600, stale-while-revalidate=1200");
    expect(res.headers.get("X-RateLimit-Remaining")).toBe("19");
    const body = await res.text();
    expect(body).toContain("Fight Club");
    expect(body).not.toContain("super-secret-tmdb-key");

    const calledUrl = String(fetchSpy.mock.calls[0]?.[0]);
    expect(calledUrl).toContain("https://api.themoviedb.org/3/movie/550");
    expect(calledUrl).toContain("api_key=super-secret-tmdb-key");
    expect(calledUrl).toContain("include_adult=false");
  });

  it("rejects disallowed TMDB routes with 400", async () => {
    const fetchSpy = vi.spyOn(globalThis, "fetch");
    const { app } = createApp();
    const res = await app.request(
      "/tmdb/account/123",
      { headers: { "cf-connecting-ip": "192.0.2.2" } },
      baseEnv,
    );

    expect(res.status).toBe(400);
    expect(fetchSpy).not.toHaveBeenCalled();
  });

  it("proxies OpenSubtitles with User-Agent and X-User-Agent headers", async () => {
    const fetchSpy = vi.spyOn(globalThis, "fetch").mockResolvedValue(
      new Response(JSON.stringify([]), { status: 200 }),
    );
    const { app } = createApp();
    const env: Env = { ...baseEnv, OPENSUBTITLES_USER_AGENT: "HazeTest/1.0" };

    const res = await app.request(
      "/subtitles/opensubtitles/imdbid-0137523/sublanguageid-eng",
      { headers: { "cf-connecting-ip": "192.0.2.10" } },
      env,
    );

    expect(res.status).toBe(200);
    expect(res.headers.get("Cache-Control")).toBe("public, max-age=3600, stale-while-revalidate=7200");
    const calledInit = fetchSpy.mock.calls[0]?.[1];
    expect(String(fetchSpy.mock.calls[0]?.[0])).toBe(
      "https://rest.opensubtitles.org/search/imdbid-0137523/sublanguageid-eng",
    );
    expect(calledInit?.headers).toMatchObject({
      "User-Agent": "HazeTest/1.0",
      "X-User-Agent": "HazeTest/1.0",
    });
  });

  it("proxies SubSource and rejects disallowed SubSource routes", async () => {
    vi.spyOn(globalThis, "fetch").mockResolvedValue(
      new Response(JSON.stringify({ results: [] }), { status: 200 }),
    );
    const { app } = createApp();

    const okRes = await app.request(
      "/subtitles/subsource/movies/search?q=inception",
      { headers: { "cf-connecting-ip": "192.0.2.11" } },
      baseEnv,
    );
    expect(okRes.status).toBe(200);

    const badRes = await app.request(
      "/subtitles/subsource/users/me",
      { headers: { "cf-connecting-ip": "192.0.2.11" } },
      baseEnv,
    );
    expect(badRes.status).toBe(400);
  });

  it("proxies AniZip mappings and AniSkip skip-times", async () => {
    const fetchSpy = vi.spyOn(globalThis, "fetch").mockImplementation(
      async () => new Response(JSON.stringify({ ok: true }), { status: 200 }),
    );
    const { app } = createApp();

    const zipRes = await app.request(
      "/anime/anizip/mappings?anilist_id=20",
      { headers: { "cf-connecting-ip": "192.0.2.12" } },
      baseEnv,
    );
    expect(zipRes.status).toBe(200);
    expect(String(fetchSpy.mock.calls[0]?.[0])).toBe("https://api.ani.zip/mappings?anilist_id=20");

    const skipRes = await app.request(
      "/anime/aniskip/skip-times/20/1?types=op&types=ed&episodeLength=0",
      { headers: { "cf-connecting-ip": "192.0.2.12" } },
      baseEnv,
    );
    expect(skipRes.status).toBe(200);
    expect(String(fetchSpy.mock.calls[1]?.[0])).toBe(
      "https://api.aniskip.com/v2/skip-times/20/1?episodeLength=0&types=op&types=ed",
    );
  });

  it("proxies Cinemeta metadata routes", async () => {
    const fetchSpy = vi.spyOn(globalThis, "fetch").mockResolvedValue(
      new Response(JSON.stringify({ meta: { id: "tt0903747" } }), { status: 200 }),
    );
    const { app } = createApp();

    const res = await app.request(
      "/meta/cinemeta/series/tt0903747.json",
      { headers: { "cf-connecting-ip": "192.0.2.14" } },
      baseEnv,
    );
    expect(res.status).toBe(200);
    expect(String(fetchSpy.mock.calls[0]?.[0])).toBe(
      "https://v3-cinemeta.strem.io/meta/series/tt0903747.json",
    );
  });

  it("serves the bundled extensions catalog from /extensions", async () => {
    const { app } = createApp();
    const res = await app.request(
      "/extensions",
      { headers: { "cf-connecting-ip": "192.0.2.16" } },
      baseEnv,
    );

    expect(res.status).toBe(200);
    expect(res.headers.get("Cache-Control")).toBe(
      "public, max-age=900, stale-while-revalidate=3600",
    );
    expect(res.headers.get("Server-Timing")).toMatch(/^app;dur=\d+$/);
    const etagHeader = res.headers.get("ETag");
    expect(etagHeader).toBeTruthy();

    if (etagHeader) {
      const notModified = await app.request(
        "/extensions",
        {
          headers: {
            "cf-connecting-ip": "192.0.2.16",
            "If-None-Match": etagHeader,
          },
        },
        baseEnv,
      );
      expect(notModified.status).toBe(304);
    }
    const body: unknown = await res.json();
    expect(body).toMatchObject({ manifestVersion: 1 });
    expect(typeof body === "object" && body !== null && "extensions" in body).toBe(true);
    if (typeof body === "object" && body !== null && "extensions" in body && Array.isArray(body.extensions)) {
      expect(body.extensions.length).toBeGreaterThan(0);
    }
  });

  it("forwards upstream 429 with Retry-After", async () => {
    vi.spyOn(globalThis, "fetch").mockResolvedValueOnce(
      new Response("rate limited", { status: 429, headers: { "Retry-After": "42" } }),
    );
    const { app } = createApp();

    const res = await app.request(
      "/tmdb/movie/550",
      { headers: { "cf-connecting-ip": "192.0.2.17" } },
      baseEnv,
    );
    expect(res.status).toBe(429);
    expect(res.headers.get("Retry-After")).toBe("42");
  });

  it("rotates TMDB keys and retries once with the next key on 429", async () => {
    const fetchSpy = vi
      .spyOn(globalThis, "fetch")
      .mockResolvedValueOnce(new Response("rate limited", { status: 429 }))
      .mockResolvedValueOnce(new Response(JSON.stringify({ id: 550 }), { status: 200 }));

    const { app } = createApp();
    const env: Env = { ...baseEnv, TMDB_API_KEY: "key-a,key-b" };

    const res = await app.request(
      "/tmdb/movie/550",
      { headers: { "cf-connecting-ip": "192.0.2.18" } },
      env,
    );
    expect(res.status).toBe(200);
    expect(fetchSpy).toHaveBeenCalledTimes(2);
    const firstKey = new URL(String(fetchSpy.mock.calls[0]?.[0])).searchParams.get("api_key");
    const secondKey = new URL(String(fetchSpy.mock.calls[1]?.[0])).searchParams.get("api_key");
    expect(firstKey).not.toBe(secondKey);
  });

  it("rejects oversized URLs with 414", async () => {
    const { app } = createApp();

    const longRes = await app.request(
      `/tmdb/search/movie?query=${"a".repeat(600)}`,
      { headers: { "cf-connecting-ip": "192.0.2.19" } },
      baseEnv,
    );
    expect(longRes.status).toBe(414);
  });

  it("returns formatted latest release on /updates/:platform and 404 when unconfigured", async () => {
    vi.spyOn(globalThis, "fetch").mockResolvedValue(
      new Response(
        JSON.stringify({
          tag_name: "v2.0.1",
          html_url: "https://github.com/iambhvsh/haze-apple/releases/tag/v2.0.1",
          published_at: "2027-01-01T00:00:00Z",
          body: "Release notes",
        }),
        { status: 200 },
      ),
    );
    const { app } = createApp();
    const missingRes = await app.request(
      "/updates/android",
      { headers: { "cf-connecting-ip": "192.0.2.15" } },
      baseEnv,
    );
    expect(missingRes.status).toBe(404);

    const env: Env = { ...baseEnv, GITHUB_REPO: "iambhvsh/haze-apple" };

    const okRes = await app.request(
      "/updates/apple",
      { headers: { "cf-connecting-ip": "192.0.2.15" } },
      env,
    );
    expect(okRes.status).toBe(200);
    expect(await okRes.json()).toEqual({
      ok: true,
      platform: "apple",
      tag: "v2.0.1",
      version: "2.0.1",
      url: "https://github.com/iambhvsh/haze-apple/releases/tag/v2.0.1",
      publishedAt: "2027-01-01T00:00:00Z",
      notes: "Release notes",
    });

    const unknownRes = await app.request(
      "/updates/linux",
      { headers: { "cf-connecting-ip": "192.0.2.15" } },
      baseEnv,
    );
    expect(unknownRes.status).toBe(400);
  });

  it("maps upstream failures and timeouts without leaking secrets", async () => {
    vi.spyOn(globalThis, "fetch").mockResolvedValueOnce(new Response("unauthorized", { status: 401 }));
    const { app } = createApp();
    const res = await app.request(
      "/tmdb/movie/550",
      { headers: { "cf-connecting-ip": "192.0.2.3" } },
      baseEnv,
    );

    expect(res.status).toBe(502);
    expect(await res.json()).toEqual({ ok: false, error: "Upstream request failed" });

    vi.spyOn(globalThis, "fetch").mockResolvedValueOnce(
      new Response("x", {
        status: 200,
        headers: { "Content-Length": String(3 * 1024 * 1024) },
      }),
    );
    const largeRes = await app.request(
      "/tmdb/movie/550",
      { headers: { "cf-connecting-ip": "192.0.2.5" } },
      baseEnv,
    );
    expect(largeRes.status).toBe(502);
    expect(await largeRes.json()).toEqual({ ok: false, error: "Upstream response too large" });

    vi.spyOn(globalThis, "fetch").mockRejectedValueOnce(
      new DOMException("timed out", "TimeoutError"),
    );
    const timeoutRes = await app.request(
      "/tmdb/movie/550",
      { headers: { "cf-connecting-ip": "192.0.2.4" } },
      baseEnv,
    );
    expect(timeoutRes.status).toBe(504);
  });

  it("enforces rate limit on proxy routes end to end", async () => {
    vi.spyOn(globalThis, "fetch").mockImplementation(
      async () => new Response(JSON.stringify({ ok: true }), { status: 200 }),
    );
    const { app } = createApp();
    const env: Env = { ...baseEnv, RATE_LIMIT_MAX: "2" };

    const r1 = await app.request("/tmdb/movie/1", { headers: { "cf-connecting-ip": "198.51.100.1" } }, env);
    const r2 = await app.request("/tmdb/movie/2", { headers: { "cf-connecting-ip": "198.51.100.1" } }, env);
    const r3 = await app.request("/tmdb/movie/3", { headers: { "cf-connecting-ip": "198.51.100.1" } }, env);

    expect(r1.status).toBe(200);
    expect(r2.status).toBe(200);
    expect(r3.status).toBe(429);
    expect(r3.headers.get("Retry-After")).toBeTruthy();
  });

  it("returns 404 JSON for unknown routes", async () => {
    const { app } = createApp();
    const res = await app.request("/unknown", {}, baseEnv);

    expect(res.status).toBe(404);
    expect(await res.json()).toEqual({ ok: false, error: "Not found" });
  });
});
