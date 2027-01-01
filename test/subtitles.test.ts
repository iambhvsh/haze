import { describe, expect, it } from "vitest";
import { buildOpenSubtitlesUrl, buildSubSourceUrl } from "../src/subtitles";

describe("buildOpenSubtitlesUrl", () => {
  it("builds a valid OpenSubtitles search URL", () => {
    const url = buildOpenSubtitlesUrl("imdbid-0137523/sublanguageid-eng");
    expect(url?.toString()).toBe(
      "https://rest.opensubtitles.org/search/imdbid-0137523/sublanguageid-eng",
    );
  });

  it("rejects traversal and empty paths", () => {
    expect(buildOpenSubtitlesUrl("")).toBeNull();
    expect(buildOpenSubtitlesUrl("../secret")).toBeNull();
    expect(buildOpenSubtitlesUrl("imdbid-1/%2e%2e/x")).toBeNull();
  });
});

describe("buildSubSourceUrl", () => {
  it("builds an allowlisted SubSource URL with safe query params", () => {
    const query = new URLSearchParams({
      searchType: "text",
      q: "fight club",
      "bad-key": "nope",
    });
    const url = buildSubSourceUrl("movies/search", query);
    expect(url?.origin).toBe("https://api.subsource.net");
    expect(url?.pathname).toBe("/v1/movies/search");
    expect(url?.searchParams.get("searchType")).toBe("text");
    expect(url?.searchParams.get("q")).toBe("fight club");
    expect(url?.searchParams.has("bad-key")).toBe(false);
  });

  it("rejects disallowed SubSource roots", () => {
    expect(buildSubSourceUrl("users/me", new URLSearchParams())).toBeNull();
    expect(buildSubSourceUrl("admin/keys", new URLSearchParams())).toBeNull();
  });
});
