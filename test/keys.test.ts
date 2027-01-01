import { describe, expect, it } from "vitest";
import { createKeyRotator, parseKeyList } from "../src/keys";

describe("parseKeyList", () => {
  it("parses comma and whitespace separated keys and removes duplicates", () => {
    expect(parseKeyList("k1", " k2, k1\nk3  k4 ")).toEqual(["k1", "k2", "k3", "k4"]);
  });

  it("ignores empty and undefined sources", () => {
    expect(parseKeyList(undefined, "", "  ,  ")).toEqual([]);
  });
});

describe("createKeyRotator", () => {
  it("returns null for empty pools and the only key for single-key pools", () => {
    const rotator = createKeyRotator();
    expect(rotator.next("tmdb", [])).toBeNull();
    expect(rotator.next("tmdb", ["only"])).toBe("only");
    expect(rotator.next("tmdb", ["only"])).toBe("only");
  });

  it("rotates round-robin across keys without repeating consecutively", () => {
    const rotator = createKeyRotator();
    const keys = ["k1", "k2", "k3"];
    const picked = [
      rotator.next("tmdb", keys),
      rotator.next("tmdb", keys),
      rotator.next("tmdb", keys),
      rotator.next("tmdb", keys),
    ];

    expect(new Set(picked.slice(0, 3))).toEqual(new Set(keys));
    expect(picked[3]).toBe(picked[0]);
    for (let i = 1; i < picked.length; i += 1) {
      expect(picked[i]).not.toBe(picked[i - 1]);
    }
  });
});
