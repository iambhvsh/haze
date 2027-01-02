# Changelog

All notable changes to Haze (Android) are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [1.0.2] - 2027-01-02

### Added
- **Reduce animations** toggle in Android TV Settings (Playback), plus automatic low-RAM detection for simpler transitions, disabled focus zoom, `w780` backdrops, and lighter image loading on older TVs.

### Changed
- Shortened smooth motion FPS labels to `60 FPS` and `120 FPS` so they fit cleanly inside the segmented buttons.
- Replaced remaining internal `OpenStream` references with `Haze` across code, tests, brand templates, and workflows (keeping the upstream credit in `README.md` and the `SmoothMotion` dependency).
- Converted remaining `delay`, `withTimeoutOrNull`, and `debounce` calls to `Duration` overloads and replaced suspending `runCatching` blocks with cancellation-safe `try/catch`.
- Cleaned up redundant `@OptIn` annotations, unchecked `as` casts, test `!!` assertions, `CanBeParameter` properties, range checks, collection builders, and unused imports/variables.

### Fixed
- In-app updater now checks `iambhvsh/haze` instead of `ivorisnoob/openstream`, and Help & about links to GitHub Issues instead of the old Telegram chat.
- Exported downloads now save to `Downloads/Haze` instead of `Downloads/Openstream`, and exported backups/diagnostics/stats use `haze-*` filenames.
- Android TV non-anime series playback now serializes off-screen WebView sniffs (`1` concurrent on TV/low-RAM), extends the embed timeout to `20s`, skips image loading in the sniffer WebView, and guards WebView creation/cleanup.
- Player now stays in fullscreen and preserves rotation lock when advancing to the next episode (auto-play countdown, Play now, Next, or episode strip).
- Tapping the miniplayer **X** button now stops playback immediately so the dock collapses back to its resting shape without delay.

## [1.0.1] - 2027-01-02

### Added
- Automatic release notes extraction from `CHANGELOG.md` in GitHub Actions (`build.yml`).
- GitHub funding configuration (`.github/FUNDING.yml`) with GitHub Sponsors and Buy Me a Coffee (`iambhvsh`).
- Star History chart, contributors grid, and live status/download badges in `README.md`.

### Changed
- Redesigned `README.md` with updated layout, collapsible build/stack sections, and upstream credit.
- Updated `docs/CI.md`, `docs/FEATURES.md`, `CONTRIBUTING.md`, and `GEMINI.md` to match the current codebase and workflows.
- Added `paths-ignore` for `**.md` and `docs/**` in `codeql.yml` so documentation-only pushes skip builds and code scanning.

## [1.0.0] - 2027-01-02

### Added
- Initial public release of Haze for Android and Android TV (`in.iambhvsh.haze`).
- Discovery home screen with trending carousel, top 10, new episodes this week, personalized matches, "Can't decide?", and "Short on time?".
- Live search with filters, genres, trending picks, and recent searches.
- Title detail pages with seasons, episodes, cast, in-app trailers, similar titles, and reminders.
- Media3 ExoPlayer playback with quality switching, mini player, picture-in-picture, Chromecast, Android TV support, SmoothMotion, and volume boost.
- App-language auto-selection for audio tracks and subtitles (stream and OpenSubtitles) while respecting subtitle-off state.
- Skip intro, recap, and credits powered concurrently by AniSkip and TheIntroDB via `haze-cloud`.
- Multi-cour anime episode resolution with same-day double-episode disambiguation and air-date validation.
- Offline downloads for single episodes or full seasons with pause, resume, retry, smart downloads, and local video export.
- Multi-profile support with kids profiles, PIN lock, custom lists, watch history, stats, reminders, and library backup/restore.
- Material 3 Expressive UI with dynamic color, themed icon, unified `AppMotion` transitions, and 13 locales including RTL Arabic.
- Source extensions catalog support, in-app GitHub release updater, and `haze://` deep links.
- Automated CI with Gradle caching, SHA-pinned GitHub Actions, signed release builds, automatic version tagging, and changelog-backed release notes.
