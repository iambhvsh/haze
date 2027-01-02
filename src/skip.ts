const INTRODB_BASE_URL = "https://api.introdb.app/segments";
const IMDB_ID_PATTERN = /^tt\d{7,9}$/;
const POSITIVE_INT_PATTERN = /^\d+$/;

export const INTRODB_CACHE_TTL = 86_400;

function parsePositiveInt(raw: string | null): number | null {
  if (!raw || !POSITIVE_INT_PATTERN.test(raw)) {
    return null;
  }
  const value = Number(raw);
  return Number.isSafeInteger(value) && value > 0 ? value : null;
}

export function buildIntroDbUrl(query: URLSearchParams): URL | null {
  const imdbId = query.get("imdb_id");
  if (!imdbId || !IMDB_ID_PATTERN.test(imdbId)) {
    return null;
  }

  const target = new URL(INTRODB_BASE_URL);
  target.searchParams.set("imdb_id", imdbId);

  if (query.get("is_movie") === "true") {
    target.searchParams.set("is_movie", "true");
    target.searchParams.sort();
    return target;
  }

  const season = parsePositiveInt(query.get("season"));
  const episode = parsePositiveInt(query.get("episode"));
  if (season === null || episode === null) {
    return null;
  }

  target.searchParams.set("season", String(season));
  target.searchParams.set("episode", String(episode));
  target.searchParams.sort();
  return target;
}
