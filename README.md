<div align="center">

<img src="docs/assets/icon.png" width="108" alt="Haze app icon" />

# Haze

**Stream everything. Stress nothing.**

A native Android and Android TV app for movies, series, and anime, built on top of [OpenStream](https://github.com/Ivorisnoob/OpenStream) by [Ivorisnoob](https://github.com/Ivorisnoob).

[![Release](https://img.shields.io/github/v/release/iambhvsh/haze?style=flat-square&color=8A94B8&label=release)](https://github.com/iambhvsh/haze/releases/latest)
[![License](https://img.shields.io/badge/license-MIT-12131F?style=flat-square)](LICENSE)
[![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=flat-square&logo=android&logoColor=white)](https://github.com/iambhvsh/haze/releases/latest)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](gradle/libs.versions.toml)

[**Download APK**](https://github.com/iambhvsh/haze/releases/latest) &nbsp;&bull;&nbsp; [Changelog](CHANGELOG.md) &nbsp;&bull;&nbsp; [Docs](docs/README.md) &nbsp;&bull;&nbsp; [Issues](https://github.com/iambhvsh/haze/issues)

</div>

---

## Install

Download a signed APK from [GitHub Releases](https://github.com/iambhvsh/haze/releases/latest). Newer versions can also update in-app.

| Variant | Best for |
| --- | --- |
| `app-arm64-v8a-release.apk` | Most modern phones, tablets, and Android TVs (recommended) |
| `app-armeabi-v7a-release.apk` | Older 32-bit ARM devices |
| `app-universal-release.apk` | Universal fallback for supported ARM devices |

## ✨ What's Inside

- **Discover**: Trending carousel, top 10, weekly new episodes, personalized matches, live search with filters, "Can't decide?", and "Short on time?".
- **Play**: Media3 ExoPlayer with quality switching, mini player, PiP, Chromecast, Android TV D-pad UI, SmoothMotion, and volume boost.
- **Audio & Subtitles**: Original/dub/multi-language audio and stream or OpenSubtitles captions, auto-matched to your app language.
- **Smart Skip**: Intro, recap, and credits skip buttons powered concurrently by AniSkip and TheIntroDB.
- **Anime Accuracy**: Multi-cour episode resolution with air-date validation and same-day double-episode disambiguation.
- **Offline**: Single-episode or full-season downloads with pause/resume/retry, smart downloads, export to device storage, and local video playback.
- **Profiles & Library**: Multiple profiles, kids mode with PIN lock, Watch Later, history, stats, release calendar, reminders, and backup/restore.
- **Craft**: Material 3 Expressive, dynamic color, themed icon, unified motion transitions, and 13 locales including RTL Arabic.

## How Haze Works

Haze does not host any media files.

```
TMDB Metadata  ──▶  Haze Cloud (Worker proxy)  ──▶  Haze App
Skip Timestamps ──▶  AniSkip + TheIntroDB      ──▶  Media3 Player
Streams        ──▶  JSON Source Extensions     ──▶  Ranked Parallel Playback
```

Want to add or update a source? Check the [extension guide](extensions/README.md) and [catalog format](docs/EXTENSIONS.md).

## 🛠️ Build From Source

Requires Android Studio (or JDK 17 and Android SDK platform `37.1`). No API key is needed for local builds since TMDB metadata is served via Haze Cloud.

```bash
git clone -b android https://github.com/iambhvsh/haze.git
cd haze
./gradlew installDebug
```

Quick checks:

```bash
./gradlew :app:compileDebugKotlin
./gradlew :app:testDebugUnitTest
./gradlew :app:ktlintCheck :app:detekt
```

## Tech Stack

| Area | Stack |
| --- | --- |
| UI | Jetpack Compose, Material 3 Expressive `1.5.0`, Navigation Compose, Coil 3 |
| Core | Kotlin `2.4.21`, AGP `9.5.3` (built-in Kotlin), Hilt, Room `2.8.5` |
| Network | Retrofit, OkHttp `5.5.1`, kotlinx-serialization |
| Playback | Media3 ExoPlayer `1.11.2`, Media3 Downloads, RemoteCastPlayer, SmoothMotion |

## Branches

Each part of Haze lives on its own branch:

- `android`: Native Android and Android TV app (default)
- `cloud`: Cloudflare Workers API proxy (`haze-cloud`)
- `apple`: SwiftUI app for macOS and iOS
- `windows`: .NET desktop app

## Docs & Contributing

- [Feature contracts](docs/FEATURES.md) &nbsp;&bull;&nbsp; [CI & releases](docs/CI.md) &nbsp;&bull;&nbsp; [Extensions](docs/EXTENSIONS.md)
- [Contributing](CONTRIBUTING.md) &nbsp;&bull;&nbsp; [Code of Conduct](CODE_OF_CONDUCT.md) &nbsp;&bull;&nbsp; [Security](SECURITY.md) &nbsp;&bull;&nbsp; [Rules](GEMINI.md)

## 🙌 Credits

Haze is built on top of [**OpenStream**](https://github.com/Ivorisnoob/OpenStream) by [**Ivorisnoob**](https://github.com/Ivorisnoob). Huge thanks for the original app, architecture, and extension system that made this project possible.

Additional thanks to:
- [TMDB](https://www.themoviedb.org/) for metadata and artwork *(uses the TMDB API, not endorsed or certified by TMDB)*
- [OpenSubtitles](https://www.opensubtitles.org/) for subtitles
- [AniSkip](https://aniskip.com/) and [TheIntroDB](https://theintrodb.org/) for skip timestamps
- [Material 3 Expressive](https://m3.material.io/) for the design system

## License

Licensed under the [MIT License](LICENSE).
