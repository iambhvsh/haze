import { describe, expect, it } from "vitest";
import app from "../src/index";

const testEnv = {
  TMDB_API_KEY: "test-key",
};

describe("haze-cloud", () => {
  it("returns ok on /health", async () => {
    const res = await app.request("/health", {}, testEnv);
    expect(res.status).toBe(200);
    expect(await res.json()).toEqual({ ok: true, service: "haze-cloud" });
  });

  it("returns 404 JSON for unknown routes", async () => {
    const res = await app.request("/missing", {}, testEnv);
    expect(res.status).toBe(404);
    expect(await res.json()).toEqual({ ok: false, error: "Not found" });
  });
});
