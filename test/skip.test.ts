import { describe, expect, it } from "vitest";
import { buildIntroDbUrl } from "../src/skip";

describe("buildIntroDbUrl", () => {
  it("builds a valid TV segments URL with sorted parameters", () => {
    const url = buildIntroDbUrl(
      new URLSearchParams({ imdb_id: "tt0903747", season: "1", episode: "1" }),
    );
    expect(url?.toString()).toBe(
      "https://api.introdb.app/segments?episode=1&imdb_id=tt0903747&season=1",
    );
  });

  it("builds a valid movie segments URL", () => {
    const url = buildIntroDbUrl(new URLSearchParams({ imdb_id: "tt0137523", is_movie: "true" }));
    expect(url?.toString()).toBe(
      "https://api.introdb.app/segments?imdb_id=tt0137523&is_movie=true",
    );
  });

  it("rejects invalid IMDb IDs", () => {
    expect(buildIntroDbUrl(new URLSearchParams({ imdb_id: "bad", season: "1", episode: "1" }))).toBeNull();
    expect(buildIntroDbUrl(new URLSearchParams({ season: "1", episode: "1" }))).toBeNull();
  });

  it("rejects TV queries missing valid positive season or episode", () => {
    expect(buildIntroDbUrl(new URLSearchParams({ imdb_id: "tt0903747", season: "0", episode: "1" }))).toBeNull();
    expect(buildIntroDbUrl(new URLSearchParams({ imdb_id: "tt0903747", season: "1" }))).toBeNull();
  });
});
