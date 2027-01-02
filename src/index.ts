import { Hono } from "hono";
import { cors } from "hono/cors";
import { etag } from "hono/etag";
import { secureHeaders } from "hono/secure-headers";
import {
  ANISKIP_CACHE_TTL,
  ANIZIP_CACHE_TTL,
  buildAniSkipUrl,
  buildAniZipUrl,
} from "./anime";
import { type Env, parseEnv } from "./env";
import { EXTENSIONS_CACHE_CONTROL, getExtensionsCatalog } from "./extensions";
import {
  errorResponse,
  fetchUpstream,
  getEdgeCache,
  matchEdgeCache,
  proxyJson,
  storeEdgeCache,
} from "./fetch";
import { createKeyRotator } from "./keys";
import { createLimiter } from "./limit";
import { CINEMETA_CACHE_TTL, buildCinemetaUrl } from "./meta";
import { buildTmdbUrl, cacheTtlForPath } from "./proxy";
import { INTRODB_CACHE_TTL, buildIntroDbUrl } from "./skip";
import {
  DEFAULT_BROWSER_USER_AGENT,
  OPENSUBTITLES_CACHE_TTL,
  SUBSOURCE_CACHE_TTL,
  buildOpenSubtitlesUrl,
  buildSubSourceUrl,
} from "./subtitles";
import {
  UPDATES_CACHE_TTL,
  buildGitHubReleasesUrl,
  parsePlatform,
  parseReleasePayload,
  resolvePlatformRepo,
} from "./updates";

const MAX_URL_LENGTH = 512;
const SAFE_REQUEST_ID = /^[a-zA-Z0-9._-]{1,64}$/;

function safeRequestId(raw: string | undefined): string {
  if (raw && SAFE_REQUEST_ID.test(raw)) {
    return raw;
  }
  return crypto.randomUUID();
}

function buildKeylessTmdbCacheKey(incomingUrl: URL, upstreamUrl: URL): Request {
  const keyParams = new URLSearchParams(upstreamUrl.searchParams);
  keyParams.delete("api_key");
  keyParams.sort();
  const cacheUrl = new URL(incomingUrl.origin);
  cacheUrl.pathname = incomingUrl.pathname;
  cacheUrl.search = keyParams.toString();
  return new Request(cacheUrl.toString(), { method: "GET" });
}

async function fetchTmdbWithRetry(
  rotator: ReturnType<typeof createKeyRotator>,
  tmdbKeys: readonly string[],
  rawPath: string,
  searchParams: URLSearchParams,
  firstKey: string,
  upstreamUrl: URL,
  ttl: number,
) {
  const result = await fetchUpstream(upstreamUrl.toString(), { cacheTtl: ttl });
  if (result.ok || result.status !== 429 || tmdbKeys.length <= 1) {
    return result;
  }
  // Retry once on 429 with the next rotated key when multiple keys are configured.
  const fallbackKey = rotator.next("tmdb", tmdbKeys);
  if (!fallbackKey || fallbackKey === firstKey) {
    return result;
  }
  const fallbackUrl = buildTmdbUrl(rawPath, searchParams, fallbackKey);
  return fallbackUrl ? fetchUpstream(fallbackUrl.toString(), { cacheTtl: ttl }) : result;
}

export function createApp() {
  const app = new Hono<{ Bindings: Env }>();
  const limiter = createLimiter();
  const keyRotator = createKeyRotator();

  app.use("*", secureHeaders());
  app.use(
    "*",
    cors({
      origin: "*",
      allowMethods: ["GET", "OPTIONS"],
      allowHeaders: ["Content-Type", "X-Request-Id"],
      exposeHeaders: [
        "ETag",
        "Server-Timing",
        "X-Request-Id",
        "X-Edge-Cache",
        "X-RateLimit-Limit",
        "X-RateLimit-Remaining",
        "X-RateLimit-Reset",
      ],
      maxAge: 600,
    }),
  );

  // Reject oversized URLs early to block cache-busting and regex abuse.
  app.use("*", async (c, next) => {
    if (c.req.url.length > MAX_URL_LENGTH) {
      return c.json({ ok: false, error: "Request URI too long" }, 414);
    }
    await next();
    return undefined;
  });

  // Structured per-request log line and Server-Timing header for observability.
  app.use("*", async (c, next) => {
    const requestId = safeRequestId(c.req.header("x-request-id"));
    const start = Date.now();
    c.header("X-Request-Id", requestId);
    await next();
    const durationMs = Date.now() - start;
    c.header("Server-Timing", `app;dur=${durationMs}`);
    console.log(
      JSON.stringify({
        level: "info",
        requestId,
        method: c.req.method,
        path: c.req.path,
        status: c.res.status,
        durationMs,
      }),
    );
  });

  // Enable weak ETags so clients can send If-None-Match and receive 304 Not Modified.
  app.use("/tmdb/*", etag({ weak: true }));
  app.use("/subtitles/*", etag({ weak: true }));
  app.use("/anime/*", etag({ weak: true }));
  app.use("/meta/*", etag({ weak: true }));
  app.use("/skip/*", etag({ weak: true }));
  app.use("/extensions", etag({ weak: true }));
  app.use("/updates/*", etag({ weak: true }));

  app.get("/health", (c) => {
    return c.json({ ok: true, service: "haze-cloud" });
  });

  app.use("/tmdb/*", limiter.middleware);
  app.use("/subtitles/*", limiter.middleware);
  app.use("/anime/*", limiter.middleware);
  app.use("/meta/*", limiter.middleware);
  app.use("/skip/*", limiter.middleware);
  app.use("/extensions", limiter.middleware);
  app.use("/updates/*", limiter.middleware);

  app.get("/tmdb/*", async (c) => {
    const config = parseEnv(c.env);
    const rawPath = c.req.path.replace(/^\/tmdb\/?/, "");
    const incomingUrl = new URL(c.req.url);
    const apiKey = keyRotator.next("tmdb", config.tmdbKeys);
    if (!apiKey) {
      return c.json({ ok: false, error: "TMDB API key not configured" }, 500);
    }

    const upstreamUrl = buildTmdbUrl(rawPath, incomingUrl.searchParams, apiKey);
    if (!upstreamUrl) {
      return c.json({ ok: false, error: "Invalid or disallowed TMDB route" }, 400);
    }

    // Cache TMDB responses under a keyless URL so rotated API keys share one cache entry.
    const cache = getEdgeCache();
    const cacheKey = cache ? buildKeylessTmdbCacheKey(incomingUrl, upstreamUrl) : null;
    const hit = await matchEdgeCache(cache, cacheKey);
    if (hit) {
      return hit;
    }

    const result = await fetchTmdbWithRetry(
      keyRotator,
      config.tmdbKeys,
      rawPath,
      incomingUrl.searchParams,
      apiKey,
      upstreamUrl,
      cacheTtlForPath(rawPath),
    );
    if (!result.ok) {
      return errorResponse(c, result);
    }

    const response = c.body(result.body, 200, {
      "Content-Type": "application/json; charset=utf-8",
      "Cache-Control": result.cacheControl,
      "X-Edge-Cache": "MISS",
    });
    await storeEdgeCache(c, cache, cacheKey, response);
    return response;
  });

  app.get("/subtitles/opensubtitles/*", async (c) => {
    const config = parseEnv(c.env);
    const rawPath = c.req.path.replace(/^\/subtitles\/opensubtitles\/?/, "");
    const upstreamUrl = buildOpenSubtitlesUrl(rawPath);

    if (!upstreamUrl) {
      return c.json({ ok: false, error: "Invalid OpenSubtitles path" }, 400);
    }

    return proxyJson(c, upstreamUrl.toString(), {
      cacheTtl: OPENSUBTITLES_CACHE_TTL,
      headers: {
        "User-Agent": config.OPENSUBTITLES_USER_AGENT,
        "X-User-Agent": config.OPENSUBTITLES_USER_AGENT,
      },
    });
  });

  app.get("/subtitles/subsource/*", async (c) => {
    const rawPath = c.req.path.replace(/^\/subtitles\/subsource\/?/, "");
    const incomingUrl = new URL(c.req.url);
    const upstreamUrl = buildSubSourceUrl(rawPath, incomingUrl.searchParams);

    if (!upstreamUrl) {
      return c.json({ ok: false, error: "Invalid or disallowed SubSource route" }, 400);
    }

    return proxyJson(c, upstreamUrl.toString(), {
      cacheTtl: SUBSOURCE_CACHE_TTL,
      headers: { "User-Agent": DEFAULT_BROWSER_USER_AGENT },
    });
  });

  app.get("/anime/anizip/mappings", async (c) => {
    const incomingUrl = new URL(c.req.url);
    const upstreamUrl = buildAniZipUrl(incomingUrl.searchParams);

    if (!upstreamUrl) {
      return c.json({ ok: false, error: "Missing or invalid AniZip query parameters" }, 400);
    }

    return proxyJson(c, upstreamUrl.toString(), {
      cacheTtl: ANIZIP_CACHE_TTL,
      headers: { "User-Agent": DEFAULT_BROWSER_USER_AGENT },
    });
  });

  app.get("/anime/aniskip/skip-times/:malId/:episode", async (c) => {
    const incomingUrl = new URL(c.req.url);
    const upstreamUrl = buildAniSkipUrl(
      c.req.param("malId"),
      c.req.param("episode"),
      incomingUrl.searchParams,
    );

    if (!upstreamUrl) {
      return c.json({ ok: false, error: "Invalid AniSkip parameters" }, 400);
    }

    return proxyJson(c, upstreamUrl.toString(), {
      cacheTtl: ANISKIP_CACHE_TTL,
      headers: { "User-Agent": DEFAULT_BROWSER_USER_AGENT },
    });
  });

  app.get("/meta/cinemeta/*", async (c) => {
    const rawPath = c.req.path.replace(/^\/meta\/cinemeta\/?/, "");
    const upstreamUrl = buildCinemetaUrl(rawPath);

    if (!upstreamUrl) {
      return c.json({ ok: false, error: "Invalid or disallowed Cinemeta route" }, 400);
    }

    return proxyJson(c, upstreamUrl.toString(), {
      cacheTtl: CINEMETA_CACHE_TTL,
    });
  });

  app.get("/skip/introdb/segments", async (c) => {
    const incomingUrl = new URL(c.req.url);
    const upstreamUrl = buildIntroDbUrl(incomingUrl.searchParams);

    if (!upstreamUrl) {
      return c.json({ ok: false, error: "Invalid IntroDB parameters" }, 400);
    }

    return proxyJson(c, upstreamUrl.toString(), {
      cacheTtl: INTRODB_CACHE_TTL,
      headers: { "User-Agent": DEFAULT_BROWSER_USER_AGENT },
    });
  });

  app.get("/extensions", (c) => {
    return c.json(getExtensionsCatalog(), 200, {
      "Cache-Control": EXTENSIONS_CACHE_CONTROL,
    });
  });

  app.get("/updates/:platform", async (c) => {
    const config = parseEnv(c.env);
    const platform = parsePlatform(c.req.param("platform"));
    if (!platform) {
      return c.json({ ok: false, error: "Unknown platform" }, 400);
    }

    const repo = resolvePlatformRepo(platform, config);
    if (!repo) {
      return c.json({ ok: false, error: "Updates repository not configured" }, 404);
    }

    const headers: Record<string, string> = {
      Accept: "application/vnd.github+json",
      "User-Agent": DEFAULT_BROWSER_USER_AGENT,
    };
    const token = keyRotator.next("github", config.githubTokens);
    if (token) {
      headers.Authorization = `Bearer ${token}`;
    }

    const result = await fetchUpstream(buildGitHubReleasesUrl(repo), {
      cacheTtl: UPDATES_CACHE_TTL,
      headers,
    });

    if (!result.ok) {
      return errorResponse(c, result);
    }

    const parsedRelease = parseReleasePayload(platform, result.body);
    if (!parsedRelease.ok) {
      return parsedRelease.reason === "empty"
        ? c.json({ ok: false, error: "No published release found" }, 404, {
            "Cache-Control": result.cacheControl,
          })
        : c.json({ ok: false, error: "Invalid upstream release payload" }, 502);
    }

    return c.json(parsedRelease.payload, 200, {
      "Cache-Control": result.cacheControl,
    });
  });

  app.notFound((c) => {
    return c.json({ ok: false, error: "Not found" }, 404);
  });

  app.onError((err, c) => {
    console.error(JSON.stringify({ level: "error", message: err.message, path: c.req.path }));
    return c.json({ ok: false, error: "Internal server error" }, 500);
  });

  return { app, resetLimiter: limiter.reset };
}

const instance = createApp();

export default instance.app;
