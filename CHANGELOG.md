# Changelog

All notable changes to Haze (Android) are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [Unreleased]

### Added
- Code of conduct (`CODE_OF_CONDUCT.md`), security policy (`SECURITY.md`), `CODEOWNERS`, and GitHub issue forms.
- Repo-local agent skills under `.agents/skills/` and Graphify configuration under `.agents/`.
- Repository hygiene files (`.editorconfig`, `.gitattributes`, `.github/dependabot.yml`, `docs/README.md`).

### Changed
- Rebranded the Android app from OpenStream to Haze and moved the package from `com.ivor.openstream` to `in.iambhvsh.haze`.
- Renamed `OpenStreamApp` to `HazeApp`, `OpenStreamTheme` to `HazeTheme`, `Theme.OpenStream` to `Theme.Haze`, `ic_stat_openstream` to `ic_stat_haze`, and `openstream://` deep links to `haze://`.
- Consolidated `.agent/` into `.agents/` and updated GitHub Actions workflows to target `android`, `apple`, and `windows` with SHA-pinned actions.

### Removed
- Upstream Telegram notification workflow and delivery step.
- Upstream screenshots, pre-rendered brand PNG exports, and redundant/retired docs.
