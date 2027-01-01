---
name: android-security-owasp
description: OWASP MASVS/MASTG security guardrails for this Android streaming app. Use when touching AndroidManifest.xml, network/DoH/TLS, storage/backups, secrets, extensions, deep links, WebViews, Cast proxy, or ProGuard/R8 release configs.
---

# Android Security (OWASP MASVS)

## Secrets & Build Config
- Never hardcode API keys, tokens, signing passwords, or credentials in Kotlin, XML, Gradle, or workflows.
- `TMDB_API_KEY` and keystore secrets come strictly from `local.properties` or environment variables.
- Never log secrets, auth headers, stream tokens, or full user URLs in release builds. Keep `HttpLoggingInterceptor` strictly `debugImplementation`.

## Manifest, IPC & Deep Links
- Every `<activity>`, `<service>`, `<receiver>`, and `<provider>` must explicitly set `android:exported="true|false"`.
- Only export components that genuinely must receive external intents (launcher, Cast/MediaSession where required, deep links).
- Validate all incoming `Intent` extras, URIs, schemes, and deep-link parameters before acting on them.
- Avoid implicit mutable `PendingIntent`s; use `PendingIntent.FLAG_IMMUTABLE` unless mutability is explicitly required.

## Networking & Untrusted Extensions
- Enforce HTTPS for remote metadata and API requests; do not weaken `network_security_config` or install trust-all `X509TrustManager` / `HostnameVerifier`.
- Treat JSON extension catalogs, remote manifests, subtitle files, and scraped stream URLs as **untrusted input**.
- Validate URL schemes (`https`/`http` only where expected), handle malformed payloads safely, and avoid `file://` or `content://` SSRF/traversal in downloaders or local proxy handlers (`CastMediaProxy`).
- Bind any local HTTP proxy (`CastMediaProxy`) narrowly and restrict access to expected paths/tokens.

## Storage, Backups & Logging
- Do not store sensitive tokens or credentials in plain `SharedPreferences` or world-readable storage.
- Review `android:allowBackup` and backup rules before adding persisted user secrets or private state.
- Use `android.util.Log` sparingly and never leak stack traces or internal URLs to end-user UI.

## WebView Hardening (`CloudflareClearance`, `WebEmbedResolver`, `TrailerPlayer`)
- Always disable file and universal access unless strictly required:
  - `allowFileAccess = false`
  - `allowFileAccessFromFileURLs = false`
  - `allowUniversalAccessFromFileURLs = false`
- Never expose native objects with `addJavascriptInterface` to untrusted third-party embeds. If strictly required, annotate methods with `@JavascriptInterface` and restrict origin checks.
- Override `shouldOverrideUrlLoading` to validate schemes (`https`/`http` only) and block unintended `intent://`, `file://`, or `javascript:` redirects.
- Enable `WebView.setWebContentsDebuggingEnabled(true)` only when `BuildConfig.DEBUG` is true.
- Destroy `WebView` instances cleanly on lifecycle teardown (`stopLoading()`, `removeAllViews()`, `destroy()`) to avoid leaks.

## Self-Updater & `FileProvider` (`REQUEST_INSTALL_PACKAGES`)
- Keep `FileProvider` `android:exported="false"` with `android:grantUriPermissions="true"` and narrow `<paths>` entries to the exact cache/update directory.
- Download APK updates over HTTPS only and verify expected content type / file integrity before launching the installer intent.
- Always use `Intent.FLAG_GRANT_READ_URI_PERMISSION` with `FileProvider.getUriForFile(...)`; never expose `file://` URIs.

## Release & R8 Integrity
- Release builds enable `isMinifyEnabled = true` and `isShrinkResources = true`.
- When adding reflection-based classes, `@Serializable` DTOs, Retrofit interfaces, Room entities, Cast converters, or SmoothMotion classes, verify keep rules in `app/proguard-rules.pro` and test a release build when relevant.
