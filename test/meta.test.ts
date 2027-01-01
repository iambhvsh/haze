import { describe, expect, it } from "vitest";
import { buildCinemetaUrl } from "../src/meta";

describe("buildCinemetaUrl", () => {
  it("allows series and movie metadata paths including dots", () => {
    expect(buildCinemetaUrl("series/tt0903747.json")?.toString()).toBe(
      "https://v3-cinemeta.strem.io/meta/series/tt0903747.json",
    );
    expect(buildCinemetaUrl("movie/tt0137523.json")?.toString()).toBe(
      "https://v3-cinemeta.strem.io/meta/movie/tt0137523.json",
    );
  });

  it("rejects disallowed roots, missing ids, and traversal", () => {
    expect(buildCinemetaUrl("series")).toBeNull();
    expect(buildCinemetaUrl("catalog/series")).toBeNull();
    expect(buildCinemetaUrl("series/../secret")).toBeNull();
    expect(buildCinemetaUrl("")).toBeNull();
  });
});
