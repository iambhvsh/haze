import { z } from "zod";

export const envSchema = z.object({
  TMDB_API_KEY: z.string().min(1),
});

export type Env = z.infer<typeof envSchema>;

export function parseEnv(raw: Env): Env {
  return envSchema.parse(raw);
}
