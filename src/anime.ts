const ANIZIP_BASE_URL = "https://api.ani.zip/mappings";
const ANISKIP_BASE_URL = "https://api.aniskip.com/v2/skip-times";

const ANIZIP_ALLOWED_QUERY_KEYS = new Set([
  "tmdb_id",
  "themoviedb_id",
  "anilist_id",
  "mal_id",
  "thetvdb_id",
  "imdb_id",
  "type",
]);

const ANISKIP_ALLOWED_QUERY_KEYS = new Set(["types", "episodeLength"]);
const POSITIVE_INT_PATTERN = /^\d+$/;

export const ANIZIP_CACHE_TTL = 86_400;
export const ANISKIP_CACHE_TTL = 86_400;

export function buildAniZipUrl(query: URLSearchParams): URL | null {
  const target = new URL(ANIZIP_BASE_URL);
  let count = 0;

  for (const [key, value] of query.entries()) {
    if (!ANIZIP_ALLOWED_QUERY_KEYS.has(key) || value.length === 0 || value.length > 100) {
      continue;
    }
    target.searchParams.set(key, value);
    count += 1;
  }

  if (count === 0) {
    return null;
  }
  target.searchParams.sort();
  return target;
}

export function buildAniSkipUrl(
  malId: string,
  episode: string,
  query: URLSearchParams,
): URL | null {
  if (!POSITIVE_INT_PATTERN.test(malId) || !POSITIVE_INT_PATTERN.test(episode)) {
    return null;
  }

  // Guard against overflowing JS safe integers before interpolating into the upstream path.
  const parsedMalId = Number(malId);
  const parsedEpisode = Number(episode);
  if (
    !Number.isSafeInteger(parsedMalId) ||
    parsedMalId <= 0 ||
    !Number.isSafeInteger(parsedEpisode) ||
    parsedEpisode <= 0
  ) {
    return null;
  }

  const target = new URL(`${ANISKIP_BASE_URL}/${parsedMalId}/${parsedEpisode}`);
  for (const [key, value] of query.entries()) {
    if (!ANISKIP_ALLOWED_QUERY_KEYS.has(key) || value.length === 0 || value.length > 50) {
      continue;
    }
    // Append (not set) because AniSkip expects repeated "types" keys such as ?types=op&types=ed.
    target.searchParams.append(key, value);
  }
  target.searchParams.sort();
  return target;
}
