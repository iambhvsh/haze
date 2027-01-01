import { z } from "zod";
import type { ParsedEnv } from "./env";

export const UPDATES_CACHE_TTL = 900;

const platformSchema = z.enum(["apple", "android", "windows"]);
export type Platform = z.infer<typeof platformSchema>;

const githubReleaseSchema = z.object({
  tag_name: z.string().min(1),
  html_url: z.url(),
  target_commitish: z.string().optional(),
  draft: z.boolean().optional(),
  prerelease: z.boolean().optional(),
  published_at: z.string().nullable().optional(),
  body: z.string().nullable().optional(),
});

const githubReleasesListSchema = z.array(githubReleaseSchema);

export interface ReleasePayload {
  ok: true;
  platform: Platform;
  tag: string;
  version: string;
  url: string;
  publishedAt: string | null;
  notes: string;
}

export function parsePlatform(raw: string): Platform | null {
  const parsed = platformSchema.safeParse(raw);
  return parsed.success ? parsed.data : null;
}

export function resolvePlatformRepo(_platform: Platform, config: ParsedEnv): string | null {
  return config.GITHUB_REPO ?? null;
}

export function buildGitHubReleasesUrl(repo: string): string {
  return `https://api.github.com/repos/${repo}/releases?per_page=20`;
}

function stripVersionPrefix(platform: Platform, tag: string): string {
  const lowerTag = tag.toLowerCase();
  const prefix = `${platform}-`;
  const withoutPlatform = lowerTag.startsWith(prefix) ? tag.slice(prefix.length) : tag;
  return withoutPlatform.startsWith("v") || withoutPlatform.startsWith("V")
    ? withoutPlatform.slice(1)
    : withoutPlatform;
}

function toPayload(
  platform: Platform,
  release: z.infer<typeof githubReleaseSchema>,
): ReleasePayload {
  return {
    ok: true,
    platform,
    tag: release.tag_name,
    version: stripVersionPrefix(platform, release.tag_name),
    url: release.html_url,
    publishedAt: release.published_at ?? null,
    notes: release.body ?? "",
  };
}

export type ReleaseParseResult =
  | { ok: true; payload: ReleasePayload }
  | { ok: false; reason: "empty" | "invalid" };

export function parseReleasePayload(platform: Platform, rawJson: string): ReleaseParseResult {
  let decoded: unknown;
  try {
    decoded = JSON.parse(rawJson);
  } catch {
    return { ok: false, reason: "invalid" };
  }

  // Support both the releases list endpoint and a single release object.
  const listParsed = githubReleasesListSchema.safeParse(decoded);
  if (listParsed.success) {
    const stable = listParsed.data.filter((release) => !release.draft && !release.prerelease);
    const prefix = `${platform}-`;
    const matched = stable.find(
      (release) =>
        release.tag_name.toLowerCase().startsWith(prefix) ||
        release.target_commitish?.toLowerCase() === platform,
    );
    const chosen = matched ?? stable[0];
    return chosen
      ? { ok: true, payload: toPayload(platform, chosen) }
      : { ok: false, reason: "empty" };
  }

  const singleParsed = githubReleaseSchema.safeParse(decoded);
  return singleParsed.success
    ? { ok: true, payload: toPayload(platform, singleParsed.data) }
    : { ok: false, reason: "invalid" };
}

export function formatReleasePayload(platform: Platform, rawJson: string): ReleasePayload | null {
  const parsed = parseReleasePayload(platform, rawJson);
  return parsed.ok ? parsed.payload : null;
}
