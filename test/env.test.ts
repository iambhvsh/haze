import { describe, expect, it } from "vitest";
import { parseEnv } from "../src/env";

describe("parseEnv", () => {
  it("accepts a valid environment", () => {
    expect(parseEnv({ TMDB_API_KEY: "test-key" })).toEqual({ TMDB_API_KEY: "test-key" });
  });

  it("rejects an empty TMDB_API_KEY", () => {
    expect(() => parseEnv({ TMDB_API_KEY: "" })).toThrow();
  });
});
