import type { Context } from "hono";
import type { Env } from "./env";

const DEFAULT_TIMEOUT_MS = 10_000;
const NEGATIVE_CACHE_404_TTL = 60;
const MAX_RESPONSE_BYTES = 2 * 1024 * 1024;
const SAFE_RETRY_AFTER = /^[\w ,:-]{1,40}$/;

interface UpstreamOptions {
  method?: "GET" | "POST";
  headers?: Record<string, string>;
  body?: string;
  cacheTtl?: number;
  staleWhileRevalidate?: number;
  cacheControl?: string;
  timeoutMs?: number;
}

export interface UpstreamResult {
  ok: true;
  body: string;
  cacheControl: string;
}

export interface UpstreamError {
  ok: false;
  status: 404 | 429 | 502 | 504;
  retryAfter?: string;
  error: string;
}

function buildCacheControl(options: UpstreamOptions): string {
  if (options.cacheControl) {
    return options.cacheControl;
  }
  const ttl = options.cacheTtl ?? 0;
  if (ttl <= 0) {
    return "no-store";
  }
  const swr = options.staleWhileRevalidate ?? ttl * 2;
  return swr > 0
    ? `public, max-age=${ttl}, stale-while-revalidate=${swr}`
    : `public, max-age=${ttl}`;
}

function buildRequestInit(options: UpstreamOptions): RequestInit {
  const method = options.method ?? "GET";
  const init: RequestInit = {
    method,
    headers: {
      Accept: "application/json",
      ...options.headers,
    },
    signal: AbortSignal.timeout(options.timeoutMs ?? DEFAULT_TIMEOUT_MS),
  };

  if (options.body !== undefined) {
    init.body = options.body;
  }

  // Cloudflare edge caching only applies to GET requests.
  // Cache 404s briefly to absorb repeated lookups for missing IDs; never cache 5xx.
  if (method === "GET" && options.cacheTtl && options.cacheTtl > 0) {
    init.cf = {
      cacheEverything: true,
      cacheTtlByStatus: {
        "200-299": options.cacheTtl,
        "404": NEGATIVE_CACHE_404_TTL,
        "500-599": 0,
      },
    };
  }

  return init;
}

function sanitizeRetryAfter(value: string | null): string | null {
  if (value === null) {
    return null;
  }
  const trimmed = value.trim();
  return SAFE_RETRY_AFTER.test(trimmed) ? trimmed : null;
}

function mapUpstreamError(response: Response): UpstreamError {
  const upstreamStatus =
    response.status >= 400 && response.status < 600 ? response.status : 502;

  // Log raw upstream status server-side only so callers cannot probe key validity.
  console.warn(JSON.stringify({ level: "warn", event: "upstream_error", upstreamStatus }));

  // Forward 429 with Retry-After so clients back off instead of causing retry storms.
  if (upstreamStatus === 429) {
    const retryAfter = sanitizeRetryAfter(response.headers.get("retry-after"));
    return retryAfter === null
      ? { ok: false, status: 429, error: "Upstream rate limit exceeded" }
      : { ok: false, status: 429, retryAfter, error: "Upstream rate limit exceeded" };
  }

  // Preserve 404 for missing resources; collapse other errors to 502 so upstream details stay hidden.
  return {
    ok: false,
    status: upstreamStatus === 404 ? 404 : 502,
    error: "Upstream request failed",
  };
}

async function readBoundedText(response: Response): Promise<string | null> {
  const contentLength = Number(response.headers.get("content-length") ?? "");
  if (Number.isFinite(contentLength) && contentLength > MAX_RESPONSE_BYTES) {
    return null;
  }

  if (!response.body) {
    return "";
  }

  const reader = response.body.getReader();
  const chunks: Uint8Array[] = [];
  let totalBytes = 0;

  while (true) {
    const { done, value } = await reader.read();
    if (done) {
      break;
    }
    totalBytes += value.byteLength;
    if (totalBytes > MAX_RESPONSE_BYTES) {
      await reader.cancel();
      return null;
    }
    chunks.push(value);
  }

  const merged = new Uint8Array(totalBytes);
  let offset = 0;
  for (const chunk of chunks) {
    merged.set(chunk, offset);
    offset += chunk.byteLength;
  }
  return new TextDecoder().decode(merged);
}

export async function fetchUpstream(
  url: string,
  options: UpstreamOptions = {},
): Promise<UpstreamResult | UpstreamError> {
  const cacheControl = buildCacheControl(options);

  let response: Response;
  try {
    response = await fetch(url, buildRequestInit(options));
  } catch (err) {
    if (err instanceof DOMException && err.name === "TimeoutError") {
      return { ok: false, status: 504, error: "Upstream request timed out" };
    }
    return { ok: false, status: 502, error: "Upstream request failed" };
  }

  if (!response.ok) {
    return mapUpstreamError(response);
  }

  const body = await readBoundedText(response);
  if (body === null) {
    return { ok: false, status: 502, error: "Upstream response too large" };
  }

  return { ok: true, body, cacheControl };
}

export function errorResponse(
  c: Context<{ Bindings: Env }>,
  error: UpstreamError,
): Response {
  if (error.retryAfter) {
    c.header("Retry-After", error.retryAfter);
  }
  return c.json({ ok: false, error: error.error }, error.status);
}

export function getEdgeCache(): Cache | null {
  if (typeof caches === "undefined" || !("default" in caches)) {
    return null;
  }
  const candidate: unknown = Reflect.get(caches, "default");
  if (
    candidate !== null &&
    typeof candidate === "object" &&
    "match" in candidate &&
    "put" in candidate
  ) {
    return caches.default;
  }
  return null;
}

export async function matchEdgeCache(
  cache: Cache | null,
  key: Request | null,
): Promise<Response | null> {
  if (!cache || !key) {
    return null;
  }
  const cached = await cache.match(key);
  if (!cached) {
    return null;
  }
  const hit = new Response(cached.body, cached);
  hit.headers.set("X-Edge-Cache", "HIT");
  return hit;
}

export async function storeEdgeCache(
  c: { executionCtx: { waitUntil: (promise: Promise<unknown>) => void } },
  cache: Cache | null,
  key: Request | null,
  response: Response,
): Promise<void> {
  if (!cache || !key) {
    return;
  }
  const putPromise = cache.put(key, response.clone());
  try {
    c.executionCtx.waitUntil(putPromise);
  } catch {
    await putPromise;
  }
}

function buildWorkerCacheKey(requestUrl: string): Request {
  const url = new URL(requestUrl);
  url.searchParams.sort();
  return new Request(url.toString(), { method: "GET" });
}

export async function proxyJson(
  c: Context<{ Bindings: Env }>,
  url: string,
  options: UpstreamOptions = {},
): Promise<Response> {
  const method = options.method ?? "GET";
  const cache = method === "GET" ? getEdgeCache() : null;
  // Cloudflare caches.default requires keys on the Worker's own origin, not upstream origins.
  const cacheKey = cache ? buildWorkerCacheKey(c.req.url) : null;
  const hit = await matchEdgeCache(cache, cacheKey);
  if (hit) {
    return hit;
  }

  const result = await fetchUpstream(url, options);
  if (!result.ok) {
    return errorResponse(c, result);
  }

  const response = c.body(result.body, 200, {
    "Content-Type": "application/json; charset=utf-8",
    "Cache-Control": result.cacheControl,
    ...(cacheKey ? { "X-Edge-Cache": "MISS" } : {}),
  });
  await storeEdgeCache(c, cache, cacheKey, response);
  return response;
}
