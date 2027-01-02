<div align="center">

<img src="docs/assets/icon.png" width="112" alt="Haze app icon" />

# Haze

**Movies, series, and anime in one native Android app.**

[![Latest release](https://img.shields.io/github/v/release/iambhvsh/haze?color=8A94B8&label=release)](https://github.com/iambhvsh/haze/releases/latest)
[![License: MIT](https://img.shields.io/badge/license-MIT-12131F)](LICENSE)
![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)
![Kotlin 2.4](https://img.shields.io/badge/Kotlin-2.4-7F52FF?logo=kotlin&logoColor=white)

[Download Latest APK](https://github.com/iambhvsh/haze/releases/latest) &middot; [Changelog](CHANGELOG.md) &middot; [Docs](docs/README.md) &middot; [Report Issue](https://github.com/iambhvsh/haze/issues)

</div>

---

## Download

Get signed release APKs from [GitHub Releases](https://github.com/iambhvsh/haze/releases/latest):

| Build | When to use |
| --- | --- |
| `app-arm64-v8a-release.apk` | Most modern Android phones, tablets, and TVs (recommended) |
| `app-armeabi-v7a-release.apk` | Older 32-bit ARM devices |
| `app-universal-release.apk` | Works on all supported ARM devices |

In-app updates check GitHub Releases and install newer versions directly inside the app.

## Features

| Area | Highlights |
| --- | --- |
| **Discover** | Trending carousel, top 10, new episodes this week, personalized matches, "Can't decide?", "Short on time?", live search with filters and genres |
| **Title Pages** | Seasons and episodes, cast, in-app trailers, similar titles, release reminders, like/dislike ratings |
| **Player** | Media3 ExoPlayer, quality switching (up to 4K where available), mini player, picture-in-picture, Chromecast, SmoothMotion, volume boost |
| **Audio & Subtitles** | Original/dub/multi-language audio switching, stream and OpenSubtitles subtitles, auto-selection matching app language |
| **Skip Segments** | Intro, recap, and credits skip buttons powered concurrently by AniSkip and TheIntroDB |
| **Offline** | Episode and full-season downloads, pause/resume/retry, smart downloads, export to device storage, local video playback |
| **Profiles & Library** | Multiple profiles, kids mode with PIN lock, Watch Later, history, stats, calendar, backup and restore |
| **Design** | Material 3 Expressive, dynamic color, themed icon, phone/tablet/landscape/Android TV layouts, 13 locales including RTL Arabic |

## How It Works

Haze does not host video content.

- **Metadata and artwork** are proxied through [Haze Cloud](https://github.com/iambhvsh/haze/tree/cloud) using [TMDB](https://www.themoviedb.org/).
- **Skip segments** are fetched concurrently from AniSkip (anime) and TheIntroDB (series and movies via Haze Cloud).
- **Streams** come from JSON-catalog **source extensions** checked in parallel, ranked, and played with automatic fallback on failure.

See the [extension contributor guide](extensions/README.md) and [catalog format](docs/EXTENSIONS.md) to add or maintain sources.

## Build From Source

Requirements: Android Studio (or JDK 17 + Android SDK with platform `37.1`). No API key is needed
for local builds because TMDB metadata is served through Haze Cloud.

```bash
git clone -b android https://github.com/iambhvsh/haze.git
cd haze
./gradlew installDebug
```

Common verification commands:

```bash
./gradlew :app:compileDebugKotlin   # Compile check
./gradlew :app:testDebugUnitTest    # JVM unit tests
./gradlew :app:ktlintCheck :app:detekt
```

## Tech Stack

| Layer | Technologies |
| --- | --- |
| UI | Jetpack Compose, Material 3 Expressive (`1.5.0`), Navigation Compose, Coil 3 |
| Build & Language | Kotlin `2.4.21`, AGP `9.5.3` (built-in Kotlin), Gradle version catalog, Hilt |
| Data | Retrofit, OkHttp, kotlinx-serialization, Room (`2.8.5`) |
| Playback | Media3 ExoPlayer (`1.11.2`), Media3 Downloads, RemoteCastPlayer, SmoothMotion |

## Repository Structure

This repository hosts each platform on its own branch:

- `android` (default): native Android and Android TV app
- `cloud`: Cloudflare Workers API proxy (`haze-cloud`)
- `apple`: SwiftUI app for macOS and iOS
- `windows`: .NET desktop app

## Documentation

- [docs/FEATURES.md](docs/FEATURES.md): feature contracts, timeouts, and fallbacks
- [docs/CI.md](docs/CI.md): GitHub Actions builds, signing, auto-tagging, and changelog release notes
- [docs/EXTENSIONS.md](docs/EXTENSIONS.md): extension catalog format and provider rules
- [CONTRIBUTING.md](CONTRIBUTING.md): setup, standards, and pull request workflow
- [GEMINI.md](GEMINI.md): architecture rules and coding conventions
- [SECURITY.md](SECURITY.md): vulnerability reporting policy

## Contributing

Bug reports, fixes, and source extensions are welcome. Read [CONTRIBUTING.md](CONTRIBUTING.md) and
our [Code of Conduct](CODE_OF_CONDUCT.md) before opening a pull request.

## License

[MIT](LICENSE)

## Acknowledgments

- [TMDB](https://www.themoviedb.org/) for metadata and artwork. This product uses the TMDB API but
  is not endorsed or certified by TMDB.
- [OpenSubtitles](https://www.opensubtitles.org/) for subtitles
- [AniSkip](https://aniskip.com/) and [TheIntroDB](https://theintrodb.org/) for skip timestamps
- [Material 3 Expressive](https://m3.material.io/) for the design system
