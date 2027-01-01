import { z } from "zod";

const TMDB_BASE_URL = "https://api.themoviedb.org/3";

const ALLOWED_ROOTS = new Set([
  "configuration",
  "discover",
  "genre",
  "movie",
  "person",
  "search",
  "trending",
  "tv",
  "watch",
]);

const SEGMENT_PATTERN = /^[a-zA-Z0-9_-]+$/;
const SAFE_QUERY_KEY = /^\w+$/;
// Block caller-supplied keys and adult-content overrides; the Worker always sets both.
const BLOCKED_QUERY_KEYS = new Set(["api_key", "include_adult"]);
const MAX_QUERY_PARAMS = 10;

const tmdbPathSchema = z
  .string()
  .min(1)
  .max(200)
  .refine((value) => !value.includes("..") && !value.includes("\\") && !value.includes("%"), {
    message: "Invalid path characters",
  })
  .transform((value) => {
    let start = 0;
    let end = value.length;
    while (start < end && value[start] === "/") {
      start += 1;
    }
    while (end > start && value[end - 1] === "/") {
      end -= 1;
    }
    return value.slice(start, end);
  })
  .refine((value) => value.length > 0, { message: "Empty path" })
  .refine(
    (value) => {
      const segments = value.split("/");
      const root = segments[0];
      if (!root || !ALLOWED_ROOTS.has(root)) {
        return false;
      }
      return segments.every((segment) => SEGMENT_PATTERN.test(segment));
    },
    { message: "Route not allowed" },
  );

export function buildTmdbUrl(rawPath: string, query: URLSearchParams, apiKey: string): URL | null {
  const parsed = tmdbPathSchema.safeParse(rawPath);
  if (!parsed.success) {
    return null;
  }

  const target = new URL(`${TMDB_BASE_URL}/${parsed.data}`);
  let paramCount = 0;

  for (const [key, value] of query.entries()) {
    if (paramCount >= MAX_QUERY_PARAMS) {
      break;
    }
    if (BLOCKED_QUERY_KEYS.has(key) || !SAFE_QUERY_KEY.test(key)) {
      continue;
    }
    if (value.length > 200) {
      continue;
    }
    target.searchParams.set(key, value);
    paramCount += 1;
  }

  target.searchParams.set("api_key", apiKey);
  target.searchParams.set("include_adult", "false");
  // Sort query keys so identical requests from different platforms share one cache entry.
  target.searchParams.sort();
  return target;
}

export function cacheTtlForPath(path: string): number {
  // Search changes fastest; reference endpoints (genres, config) can stay cached longer.
  if (path.startsWith("search/")) {
    return 120;
  }
  if (path.startsWith("trending/")) {
    return 300;
  }
  if (path.startsWith("genre/") || path.startsWith("configuration")) {
    return 3600;
  }
  return 600;
}
