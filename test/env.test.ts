import { describe, expect, it } from "vitest";
import { parseEnv } from "../src/env";

describe("parseEnv", () => {
  it("accepts a single TMDB_API_KEY with defaults", () => {
    expect(parseEnv({ TMDB_API_KEY: "test-key" })).toEqual({
      TMDB_API_KEY: "test-key",
      RATE_LIMIT_MAX: 60,
      RATE_LIMIT_WINDOW_MS: 60_000,
      OPENSUBTITLES_USER_AGENT: "TemporaryUserAgent",
      tmdbKeys: ["test-key"],
      githubTokens: [],
    });
  });

  it("parses multiple comma or newline separated keys in TMDB_API_KEY and GITHUB_TOKEN", () => {
    const parsed = parseEnv({
      TMDB_API_KEY: "k1, k2\nk3, k1",
      GITHUB_TOKEN: "g1, g2",
    });
    expect(parsed.tmdbKeys).toEqual(["k1", "k2", "k3"]);
    expect(parsed.githubTokens).toEqual(["g1", "g2"]);
  });

  it("coerces custom rate limit strings and optional config", () => {
    expect(
      parseEnv({
        TMDB_API_KEY: "test-key",
        RATE_LIMIT_MAX: "10",
        RATE_LIMIT_WINDOW_MS: "5000",
        OPENSUBTITLES_USER_AGENT: "Haze/1.0",
        GITHUB_TOKEN: "gh-token",
        GITHUB_REPO: "iambhvsh/haze",
      }),
    ).toEqual({
      TMDB_API_KEY: "test-key",
      RATE_LIMIT_MAX: 10,
      RATE_LIMIT_WINDOW_MS: 5000,
      OPENSUBTITLES_USER_AGENT: "Haze/1.0",
      GITHUB_TOKEN: "gh-token",
      GITHUB_REPO: "iambhvsh/haze",
      tmdbKeys: ["test-key"],
      githubTokens: ["gh-token"],
    });
  });

  it("rejects empty or whitespace-only TMDB_API_KEY", () => {
    expect(() => parseEnv({ TMDB_API_KEY: "" })).toThrow();
    expect(() => parseEnv({ TMDB_API_KEY: " , " })).toThrow();
  });

  it("rejects invalid repo slugs", () => {
    expect(() => parseEnv({ TMDB_API_KEY: "test-key", GITHUB_REPO: "not-a-repo" })).toThrow();
  });

  it("rejects non-positive rate limit values", () => {
    expect(() => parseEnv({ TMDB_API_KEY: "test-key", RATE_LIMIT_MAX: "0" })).toThrow();
    expect(() => parseEnv({ TMDB_API_KEY: "test-key", RATE_LIMIT_WINDOW_MS: "-1" })).toThrow();
  });
});
