import catalog from "../data/extensions.json";

export const EXTENSIONS_CACHE_CONTROL =
  "public, max-age=900, stale-while-revalidate=3600";

// Served directly from data/extensions.json so all three apps share one source of truth.
export function getExtensionsCatalog(): typeof catalog {
  return catalog;
}
