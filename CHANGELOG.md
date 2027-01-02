# Changelog

All notable changes to Haze (Android) are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [Unreleased]

## [1.0.1] - 2027-01-02

### Added
- Automatic release notes extraction from `CHANGELOG.md` in GitHub Actions (`build.yml`).
- GitHub funding configuration (`.github/FUNDING.yml`) with GitHub Sponsors and Buy Me a Coffee (`iambhvsh`).
- Star History chart, contributors grid, and live status/download badges in `README.md`.

### Changed
- Redesigned `README.md` with updated layout, collapsible build/stack sections, and OpenStream credit.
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
