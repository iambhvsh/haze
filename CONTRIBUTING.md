# Contributing to Haze

Thank you for contributing to Haze. This guide covers how to set up the repo, follow project rules,
and submit pull requests on `iambhvsh/haze`.

Please follow our [Code of Conduct](CODE_OF_CONDUCT.md) in all project spaces. To report a security
vulnerability, see [SECURITY.md](SECURITY.md) instead of opening a public issue.

## Branch structure

This repository hosts each platform on its own independent branch:

- `android` (default branch): Kotlin, Jetpack Compose, Material 3 Expressive, Media3
- `apple`: SwiftUI app for macOS and iOS
- `windows`: .NET desktop app

Open Android pull requests against `android`. Do not mix changes across platform branches.

## Development setup

### Prerequisites
- JDK 17
- Android SDK with platform `37.1` (for `compileSdk = 37.1`)
- Android Studio (latest stable) or CLI tools

### Local configuration
Create a gitignored `local.properties` file in the repo root:

```properties
sdk.dir=/path/to/android/sdk
# Optional override for the VidKing API base URL
# VIDKING_API_BASE_URL=https://api.speedracelight.com
```

TMDB metadata is served through `haze-cloud`, so no TMDB API key is needed for local builds.

Never commit `local.properties`, keystores, signing passwords, or API keys.

### Build and verify

```sh
./gradlew :app:compileDebugKotlin          # compile check
./gradlew :app:testDebugUnitTest           # JVM unit tests
./gradlew :app:connectedDebugAndroidTest   # instrumented / E2E tests (device or emulator)
./gradlew installDebug                     # build and install in.iambhvsh.haze.debug
```

## Engineering standards

Read [GEMINI.md](GEMINI.md) before writing code. Key expectations:

- **Type safety**: keep changes strictly type safe. Do not use `Any`, unchecked `as` casts, `!!`,
  `@Suppress`, `@SuppressWarnings`, `@Ignore`, empty/silent `catch` blocks, lint disables, or TODO
  stubs.
- **File naming**: new files use a single-word name (lowercase for dirs, configs, and assets;
  PascalCase only where Kotlin or Android requires it to match the class). Do not rename existing
  files unless the task asks for it.
- **Tests**: include unit tests for new logic and bug fixes, plus instrumented/E2E tests where
  applicable.
- **UI**: use Material 3 Expressive components first, resolve colors from
  `MaterialTheme.colorScheme`, support touch and TV D-pad, keep edge-to-edge and 48dp touch targets,
  and support RTL (Arabic). Put user-visible text in string resources.
- **Docs**: update `docs/FEATURES.md` or other docs in the same PR when behavior or workflows change.
- **Writing**: keep code comments, docs, commits, and PRs plain and direct. No emojis or em dashes.

## Pull request process

1. Open an issue first for larger features or architectural changes.
2. Branch from `android` and keep each PR focused on a single topic.
3. Fill in the PR template completely, including screenshots or recordings for UI changes.
4. Make sure `:app:compileDebugKotlin` and `:app:testDebugUnitTest` pass.
5. External fork PRs require maintainer approval before GitHub Actions runs.

### Commit messages

Use short, imperative subjects (72 characters or fewer). For commits that change the APK in a
user-visible way, end the message with a `Changelog:` section:

```text
Fix queue scrolling back to the top after reorder

Changelog:
- Fixed the queue scrolling back to the top after moving an item.
```

Each bullet should stand alone and start with `Added`, `Fixed`, or `Improved`. Omit `Changelog:` for
docs, CI, and internal refactors.
