import { describe, expect, it } from "vitest";
import { buildAniSkipUrl, buildAniZipUrl } from "../src/anime";

describe("buildAniZipUrl", () => {
  it("forwards allowlisted mapping query params", () => {
    const url = buildAniZipUrl(new URLSearchParams({ tmdb_id: "550", evil: "1" }));
    expect(url?.toString()).toBe("https://api.ani.zip/mappings?tmdb_id=550");
    const tmdbUrl = buildAniZipUrl(new URLSearchParams({ themoviedb_id: "224377" }));
    expect(tmdbUrl?.toString()).toBe("https://api.ani.zip/mappings?themoviedb_id=224377");
  });

  it("returns null when no valid query params are provided", () => {
    expect(buildAniZipUrl(new URLSearchParams())).toBeNull();
    expect(buildAniZipUrl(new URLSearchParams({ evil: "1" }))).toBeNull();
  });
});

describe("buildAniSkipUrl", () => {
  it("builds a valid AniSkip URL with repeated types params", () => {
    const query = new URLSearchParams();
    query.append("types", "op");
    query.append("types", "ed");
    query.set("episodeLength", "0");
    query.set("ignored", "x");

    const url = buildAniSkipUrl("20", "1", query);
    expect(url?.origin).toBe("https://api.aniskip.com");
    expect(url?.pathname).toBe("/v2/skip-times/20/1");
    expect(url?.searchParams.getAll("types")).toEqual(["op", "ed"]);
    expect(url?.searchParams.get("episodeLength")).toBe("0");
    expect(url?.searchParams.has("ignored")).toBe(false);
  });

  it("rejects invalid malId or episode values", () => {
    expect(buildAniSkipUrl("0", "1", new URLSearchParams())).toBeNull();
    expect(buildAniSkipUrl("abc", "1", new URLSearchParams())).toBeNull();
    expect(buildAniSkipUrl("20", "-3", new URLSearchParams())).toBeNull();
  });
});
