import { z } from "zod";

const CINEMETA_BASE_URL = "https://v3-cinemeta.strem.io/meta";
const ALLOWED_ROOTS = new Set(["series", "movie"]);
// Allow dots so IMDb episode paths like series/tt0903747.json pass validation.
const SEGMENT_PATTERN = /^[a-zA-Z0-9_.:-]+$/;

export const CINEMETA_CACHE_TTL = 3600;

const cinemetaPathSchema = z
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
      if (!root || !ALLOWED_ROOTS.has(root) || segments.length < 2) {
        return false;
      }
      return segments.every((segment) => SEGMENT_PATTERN.test(segment));
    },
    { message: "Cinemeta route not allowed" },
  );

export function buildCinemetaUrl(rawPath: string): URL | null {
  const parsed = cinemetaPathSchema.safeParse(rawPath);
  if (!parsed.success) {
    return null;
  }
  return new URL(`${CINEMETA_BASE_URL}/${parsed.data}`);
}
