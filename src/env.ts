import { z } from "zod";
import { parseKeyList } from "./keys";

// Require GitHub "owner/repo" format to prevent path injection in update checks.
const repoSlugSchema = z.string().regex(/^[a-zA-Z0-9_.-]+\/[a-zA-Z0-9_.-]+$/);

const envSchema = z
  .object({
    TMDB_API_KEY: z.string(),
    RATE_LIMIT_MAX: z.coerce.number().int().positive().default(60),
    RATE_LIMIT_WINDOW_MS: z.coerce.number().int().positive().default(60_000),
    OPENSUBTITLES_USER_AGENT: z.string().min(1).default("TemporaryUserAgent"),
    GITHUB_TOKEN: z.string().optional(),
    GITHUB_REPO: repoSlugSchema.optional(),
  })
  .transform((value) => ({
    ...value,
    tmdbKeys: parseKeyList(value.TMDB_API_KEY),
    githubTokens: parseKeyList(value.GITHUB_TOKEN),
  }))
  .refine((value) => value.tmdbKeys.length > 0, {
    message: "At least one TMDB API key is required in TMDB_API_KEY",
  });

interface RateLimitBinding {
  limit(options: { key: string }): Promise<{ success: boolean }>;
}

export type Env = {
  TMDB_API_KEY: string;
  RATE_LIMIT_MAX?: string;
  RATE_LIMIT_WINDOW_MS?: string;
  OPENSUBTITLES_USER_AGENT?: string;
  GITHUB_TOKEN?: string;
  GITHUB_REPO?: string;
  RATE_LIMITER?: RateLimitBinding;
};

export type ParsedEnv = z.infer<typeof envSchema>;

export function parseEnv(raw: Env): ParsedEnv {
  return envSchema.parse(raw);
}
