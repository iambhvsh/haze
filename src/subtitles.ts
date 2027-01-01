import { z } from "zod";

const OPENSUBTITLES_BASE_URL = "https://rest.opensubtitles.org/search";
const SUBSOURCE_BASE_URL = "https://api.subsource.net/v1";

const SUBSOURCE_ALLOWED_ROOTS = new Set(["subtitles", "movies", "movie", "series", "search"]);
// OpenSubtitles paths include colons and dots (for example, imdbid-0137523).
const OPENSUBTITLES_SEGMENT = /^[a-zA-Z0-9_.:-]+$/;
const SUBSOURCE_SEGMENT = /^[a-zA-Z0-9_-]+$/;
const SAFE_QUERY_KEY = /^\w+$/;
const MAX_QUERY_PARAMS = 10;

export const OPENSUBTITLES_CACHE_TTL = 3600;
export const SUBSOURCE_CACHE_TTL = 1800;
export const DEFAULT_BROWSER_USER_AGENT =
  "Mozilla/5.0 (compatible; HazeCloud/1.0; +https://github.com/iambhvsh/haze)";

// Strip leading and trailing slashes without regex backtracking.
function trimSlashes(value: string): string {
  let start = 0;
  let end = value.length;
  while (start < end && value[start] === "/") {
    start += 1;
  }
  while (end > start && value[end - 1] === "/") {
    end -= 1;
  }
  return value.slice(start, end);
}

const openSubtitlesPathSchema = z
  .string()
  .min(1)
  .max(200)
  .refine((value) => !value.includes("..") && !value.includes("\\") && !value.includes("%"), {
    message: "Invalid path characters",
  })
  .transform(trimSlashes)
  .refine((value) => value.length > 0, { message: "Empty path" })
  .refine(
    (value) => value.split("/").every((segment) => OPENSUBTITLES_SEGMENT.test(segment)),
    { message: "Invalid OpenSubtitles path segment" },
  );

const subSourcePathSchema = z
  .string()
  .min(1)
  .max(200)
  .refine((value) => !value.includes("..") && !value.includes("\\") && !value.includes("%"), {
    message: "Invalid path characters",
  })
  .transform(trimSlashes)
  .refine((value) => value.length > 0, { message: "Empty path" })
  .refine(
    (value) => {
      const segments = value.split("/");
      const root = segments[0];
      if (!root || !SUBSOURCE_ALLOWED_ROOTS.has(root)) {
        return false;
      }
      return segments.every((segment) => SUBSOURCE_SEGMENT.test(segment));
    },
    { message: "SubSource route not allowed" },
  );

export function buildOpenSubtitlesUrl(rawPath: string): URL | null {
  const parsed = openSubtitlesPathSchema.safeParse(rawPath);
  if (!parsed.success) {
    return null;
  }
  return new URL(`${OPENSUBTITLES_BASE_URL}/${parsed.data}`);
}

export function buildSubSourceUrl(rawPath: string, query: URLSearchParams): URL | null {
  const parsed = subSourcePathSchema.safeParse(rawPath);
  if (!parsed.success) {
    return null;
  }

  const target = new URL(`${SUBSOURCE_BASE_URL}/${parsed.data}`);
  let paramCount = 0;
  for (const [key, value] of query.entries()) {
    if (paramCount >= MAX_QUERY_PARAMS) {
      break;
    }
    if (!SAFE_QUERY_KEY.test(key) || value.length > 200) {
      continue;
    }
    target.searchParams.set(key, value);
    paramCount += 1;
  }
  target.searchParams.sort();
  return target;
}
