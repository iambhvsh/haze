---
name: media3-playback-and-cast
description: Guardrails for Media3 (ExoPlayer, HLS/DASH, MediaSession, Cast, downloads, subtitles) and SmoothMotion in this repository. Use when editing data/playback/, data/cast/, data/downloads/, data/service/, data/subtitles/, or presentation/player/.
---

# Media3 Playback & Cast Guardrails

## API Verification (No ExoPlayer 2 Hallucinations)
- **Never** import or reference legacy `com.google.android.exoplayer2.*` packages. This repo uses `androidx.media3.*` exclusively (check `gradle/libs.versions.toml` for the pinned version).
- Verify unfamiliar Media3 or `smoothmotion-media3` classes/signatures against the cached AARs/sources in `~/.gradle/caches/` or official Media3 docs before writing code.
- Do not change dependency versions unless explicitly asked.

## Player Lifecycle & Threading
- Create, configure, and release `ExoPlayer` safely on the main thread (Application/Media3 looper contract).
- Always release players, listeners, and foreground service bindings in the matching lifecycle teardown (`onDestroy` / `DisposableEffect` onDispose).
- Avoid blocking I/O on the main thread inside player callbacks or `MediaSession.Callback`.

## MediaSession & Background Playback
- Background playback, lock-screen controls, and media notifications go through `androidx.media3.session` (`MediaSessionService`).
- Handle audio focus, noisy audio (`ACTION_AUDIO_BECOMING_NOISY`), and service stop/dismiss cleanly.
- Respect Android 14+ foreground service type declarations (`mediaPlayback` / `dataSync`) in `AndroidManifest.xml`.

## Cast & Local Proxy
- Keep `CastMediaItemConverter` and `CastOptionsProvider` consistent with `androidx.media3.cast`.
- When proxying streams via `CastMediaProxy`, clean up sockets/resources when switching items or disconnecting.
- Never assume an HLS/DASH manifest supports a given codec or subtitle format without checking track selection and error fallbacks.

## Verification
- After changing playback, Cast, downloads, or subtitles, run `:app:compileDebugKotlin` and `:app:testDebugUnitTest`.
- Flag manual device checks needed for PiP, background playback, Bluetooth/headset disconnect, Cast handoff, and external subtitles.
