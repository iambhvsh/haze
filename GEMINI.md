# Haze

Haze is a native Android and Android TV app for discovering, tracking, and streaming movies,
series, and anime. Built with Kotlin, Jetpack Compose, Material 3 Expressive, and Media3, it pairs
TMDB metadata with pluggable JSON-catalog source extensions and Stremio addons. It includes
HLS/DASH playback, subtitles, original and dub audio, SmoothMotion, picture-in-picture, Cast via a
local LAN proxy, offline downloads, multi-profile watch history and custom lists, release calendars,
stats, DNS-over-HTTPS, backup and diagnostics, and 14 localized languages including Arabic RTL.

When a doc and the code disagree, trust the code and update the doc.

## Owner rules

- Writing: plain, direct human language. No AI slop, buzzwords, filler, emojis, or em dashes in
  code, comments, docs, commits, PRs, or replies.
- No stupid AI fixes: fix the root cause. Do not patch symptoms, guess APIs, silence errors, or add
  speculative workarounds. Verify unfamiliar APIs against the codebase or cached libraries first.
  Search all callers and references across the repo before deleting or renaming any symbol.
- File naming: new files use a single word name (no compound or joined words). Use lowercase for
  dirs, configs, and assets; PascalCase only where Kotlin or Android requires the file to match its
  class name. Leave existing files as-is unless asked to rename them.
- Type safety: keep the codebase strictly type safe end to end.
- Banned shortcuts: no `Any` (or `any`), `@Suppress`, `@SuppressWarnings`, `@Ignore`, unchecked
  casts (`as`), non-null assertions (`!!`), empty or silent `catch` blocks, lint disables, or TODO
  stubs in shipped code.
- Tests: every new feature or behavior change needs unit tests and end-to-end test coverage where
  applicable. Run the relevant compile and test commands and report exact output (including anything
  that could not be run on device or emulator).
- Docs: update docs in the same change whenever architecture, features, workflows, or behavior
  change.
- Zero escapes: do not skip checks, ignore warnings, or defer broken states.

## Commands

```sh
./gradlew :app:compileDebugKotlin     # compile check
./gradlew :app:testDebugUnitTest      # JVM unit tests
./gradlew installDebug                # build + install (com.ivor.openstream.debug)
```

Secrets come from `local.properties` (`TMDB_API_KEY`, optional `VIDKING_API_BASE_URL`) and release
signing env vars (`OPENSTREAM_KEYSTORE_PATH`, `OPENSTREAM_KEYSTORE_PASSWORD`,
`OPENSTREAM_KEY_ALIAS`, `OPENSTREAM_KEY_PASSWORD`).
CI runs on `android` via `.github/workflows/build.yml` and `.github/workflows/codeql.yml` (details:
`docs/CI.md`).

## Non-obvious gotchas

- Legacy names: `com.ivor.openstream`, `AnimeDto`, `AnimeRepository`, and `animeId` remain from the
  initial codebase. Do not rename them unless asked.
- Toolchain (versions live only in `gradle/libs.versions.toml`): AGP 9.5 uses built-in Kotlin (do
  not apply `org.jetbrains.kotlin.android` in `:app` and do not add `kotlinOptions`). Kotlin is
  pinned at `2.4.21` because Hilt `2.61` does not yet read Kotlin 2.5 metadata. `compileSdk` is
  `37.1` (Compose 1.13 / Coil 3.7 need it). Confirm Material 3 `1.5.0` APIs before use (for
  example, custom `Slider` uses `rememberSliderState`).
- Playback: `PlaybackSession` owns the single app-wide `ExoPlayer`. `ExoPlayerView` attaches to it
  and never releases it.
- Network and security: every OkHttp client goes through `AppDns`. Every returned server must pass
  `StreamUrlPolicy` (http/https only), and Cookie/Authorization headers stay on the stream's own
  site.
- Catalog sync: `app/src/main/assets/extensions/official-repo.json` must stay byte-identical to
  `extensions/index.json`.
- Database: Room schema changes require a real `Migration` in `di/DatabaseModule.kt` (current
  version `10`). Watch Later, progress, hidden titles, and lists are scoped by `profileId`;
  downloads are device-wide.
- External constraints: `vidking-direct` routes are retired (`vidking.net` is gone; `web-fallback`
  uses `www.vidy.st`). Check a source in the app's WebView on device before retiring it. Do not add
  features that require users to supply API keys (Wyzie was removed for that reason).

## Where to look

- Feature contracts, timeouts, and fallbacks: `docs/FEATURES.md` (read the relevant section before
  changing a feature).
- Repo skills: `.agent/skills/` (`karpathy-guidelines`, `android-security-owasp`,
  `media3-playback-and-cast`, `room-hilt-networking`, `android-i18n-rtl`, `android-tv-material`,
  `android-unit-testing`, `material-thinking`).
- Style rules: `.agent/rules/code-style-guide.md`.

## Working agreements

- Commit, push, and drive the emulator only when asked.
- PRs target `android`.
- APK-changing commits end with a `Changelog:` section of plain `- ` bullets (user-visible changes
  only, starting with Added/Fixed/Improved). Omit for docs, CI, or refactors.
