import { describe, expect, it } from "vitest";
import { parseEnv } from "../src/env";
import { formatReleasePayload, parsePlatform, resolvePlatformRepo } from "../src/updates";

describe("updates helpers", () => {
  it("parses known platforms only", () => {
    expect(parsePlatform("apple")).toBe("apple");
    expect(parsePlatform("android")).toBe("android");
    expect(parsePlatform("windows")).toBe("windows");
    expect(parsePlatform("linux")).toBeNull();
  });

  it("resolves configured repo slug for all platforms", () => {
    const emptyConfig = parseEnv({ TMDB_API_KEY: "test-key" });
    expect(resolvePlatformRepo("apple", emptyConfig)).toBeNull();

    const config = parseEnv({
      TMDB_API_KEY: "test-key",
      GITHUB_REPO: "example/haze",
    });
    expect(resolvePlatformRepo("apple", config)).toBe("example/haze");
    expect(resolvePlatformRepo("android", config)).toBe("example/haze");
    expect(resolvePlatformRepo("windows", config)).toBe("example/haze");
  });

  it("formats a GitHub release response", () => {
    const payload = formatReleasePayload(
      "apple",
      JSON.stringify({
        tag_name: "v1.4.2",
        html_url: "https://github.com/iambhvsh/haze-apple/releases/tag/v1.4.2",
        published_at: "2027-01-01T00:00:00Z",
        body: "Bug fixes",
      }),
    );

    expect(payload).toEqual({
      ok: true,
      platform: "apple",
      tag: "v1.4.2",
      version: "1.4.2",
      url: "https://github.com/iambhvsh/haze-apple/releases/tag/v1.4.2",
      publishedAt: "2027-01-01T00:00:00Z",
      notes: "Bug fixes",
    });
  });

  it("selects the matching platform release from a monorepo releases list", () => {
    const payload = formatReleasePayload(
      "android",
      JSON.stringify([
        {
          tag_name: "apple-v2.0.0",
          target_commitish: "apple",
          html_url: "https://github.com/example/haze/releases/tag/apple-v2.0.0",
          published_at: "2027-01-02T00:00:00Z",
          body: "Apple release",
        },
        {
          tag_name: "android-v1.5.0-beta",
          target_commitish: "android",
          prerelease: true,
          html_url: "https://github.com/example/haze/releases/tag/android-v1.5.0-beta",
        },
        {
          tag_name: "android-v1.4.0",
          target_commitish: "android",
          html_url: "https://github.com/example/haze/releases/tag/android-v1.4.0",
          published_at: "2027-01-01T00:00:00Z",
          body: "Android release",
        },
      ]),
    );

    expect(payload).toEqual({
      ok: true,
      platform: "android",
      tag: "android-v1.4.0",
      version: "1.4.0",
      url: "https://github.com/example/haze/releases/tag/android-v1.4.0",
      publishedAt: "2027-01-01T00:00:00Z",
      notes: "Android release",
    });
  });

  it("returns null for empty lists, malformed JSON, or missing fields", () => {
    expect(formatReleasePayload("apple", "[]")).toBeNull();
    expect(formatReleasePayload("apple", "not-json")).toBeNull();
    expect(formatReleasePayload("apple", JSON.stringify({ tag_name: "v1.0.0" }))).toBeNull();
  });
});
