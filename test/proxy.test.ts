import { describe, expect, it } from "vitest";
import { buildTmdbUrl, cacheTtlForPath } from "../src/proxy";

describe("buildTmdbUrl", () => {
  it("builds a safe TMDB URL and injects api_key and include_adult=false", () => {
    const query = new URLSearchParams({ page: "2", language: "en-US", api_key: "evil", include_adult: "true" });
    const url = buildTmdbUrl("movie/550", query, "secret-key");

    expect(url).not.toBeNull();
    expect(url?.origin).toBe("https://api.themoviedb.org");
    expect(url?.pathname).toBe("/3/movie/550");
    expect(url?.searchParams.get("page")).toBe("2");
    expect(url?.searchParams.get("language")).toBe("en-US");
    expect(url?.searchParams.get("api_key")).toBe("secret-key");
    expect(url?.searchParams.get("include_adult")).toBe("false");
  });

  it("rejects disallowed roots and traversal attempts", () => {
    const query = new URLSearchParams();
    expect(buildTmdbUrl("account/123", query, "secret-key")).toBeNull();
    expect(buildTmdbUrl("authentication/token/new", query, "secret-key")).toBeNull();
    expect(buildTmdbUrl("movie/../account", query, "secret-key")).toBeNull();
    expect(buildTmdbUrl("movie/%2e%2e/account", query, "secret-key")).toBeNull();
    expect(buildTmdbUrl("", query, "secret-key")).toBeNull();
  });

  it("drops unsafe or oversized query parameters", () => {
    const query = new URLSearchParams({
      "bad-key": "1",
      query: "a".repeat(250),
      page: "1",
    });
    const url = buildTmdbUrl("search/movie", query, "secret-key");

    expect(url?.searchParams.has("bad-key")).toBe(false);
    expect(url?.searchParams.has("query")).toBe(false);
    expect(url?.searchParams.get("page")).toBe("1");
  });

  it("caps forwarded query parameters to prevent cache busting", () => {
    const query = new URLSearchParams();
    for (let i = 0; i < 25; i += 1) {
      query.set(`p${i}`, String(i));
    }
    const url = buildTmdbUrl("search/movie", query, "secret-key");
    // 10 caller params + api_key + include_adult = 12
    expect(Array.from(url?.searchParams.keys() ?? [])).toHaveLength(12);
  });
});

describe("cacheTtlForPath", () => {
  it("returns shorter TTLs for search and longer TTLs for genres", () => {
    expect(cacheTtlForPath("search/multi")).toBe(120);
    expect(cacheTtlForPath("trending/movie/week")).toBe(300);
    expect(cacheTtlForPath("genre/movie/list")).toBe(3600);
    expect(cacheTtlForPath("movie/550")).toBe(600);
  });
});
