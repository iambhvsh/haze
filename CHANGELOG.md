# Changelog

All notable changes to Haze (Android) are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [Unreleased]

## [1.0.0] - 2027-01-02

### Added
- Code of conduct (`CODE_OF_CONDUCT.md`), security policy (`SECURITY.md`), `CODEOWNERS`, and GitHub issue forms.
- Repo-local agent skills under `.agents/skills/` and Graphify configuration under `.agents/`.
- Repository hygiene files (`.editorconfig`, `.gitattributes`, `.github/dependabot.yml`, `docs/README.md`).
- TheIntroDB skip timestamps merged concurrently with AniSkip via `haze-cloud` (`/skip/introdb/segments`).
- Automatic release tagging and GitHub Release publishing in CI when `versionName` changes.
- Gradle parallel builds, build cache, and configuration cache in `gradle.properties`.

### Changed
- Rebranded the Android app from OpenStream to Haze and moved the package from `com.ivor.openstream` to `in.iambhvsh.haze`.
- Renamed `OpenStreamApp` to `HazeApp`, `OpenStreamTheme` to `HazeTheme`, `Theme.OpenStream` to `Theme.Haze`, `ic_stat_openstream` to `ic_stat_haze`, and `openstream://` deep links to `haze://`.
- Consolidated `.agent/` into `.agents/` and updated GitHub Actions workflows to target `android`, `apple`, and `windows` with SHA-pinned actions.
- Modularized the Android codebase into focused single-word lowercase Kotlin files with matching package directories.
- Unified tab crossfades, hero/title logo crossfades, and floating dock settle animations in `AppMotion`.
- Auto-selected audio sources and subtitles matching the app language while strictly respecting `SUBTITLES_OFF`.

### Fixed
- Multi-cour anime episode resolution now disambiguates same-day double episodes and rejects wrong-era TVDB/Season 1 fallbacks.
- Start over button now renders above touch controls so taps always register; skip targets clamp to video duration.
- Play button now recovers cleanly from `STATE_IDLE`, `STATE_ENDED`, and stuck `STATE_BUFFERING`.
- Resolved Kotlin compiler warnings, Media3/Material3 deprecations, and critical Android Lint errors.

### Removed
- Android home screen widgets.
- Upstream Telegram notification workflow and delivery step.
- Upstream screenshots, pre-rendered brand PNG exports, and redundant/retired docs.
