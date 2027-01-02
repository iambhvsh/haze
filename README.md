<a id="readme-top"></a>

<div align="center">

<img src="docs/assets/icon.png" width="112" alt="Haze app icon" />

# Haze

**Stream everything. Stress nothing.**

A native Android and Android TV app for movies, series, and anime. Built on top of [OpenStream](https://github.com/Ivorisnoob/OpenStream) by [Ivorisnoob](https://github.com/Ivorisnoob).

<p>
  <a href="https://github.com/iambhvsh/haze/releases/latest"><img src="https://img.shields.io/github/v/release/iambhvsh/haze?style=flat-square&color=8A94B8&label=release" alt="Latest release" /></a>
  <a href="https://github.com/iambhvsh/haze/releases"><img src="https://img.shields.io/github/downloads/iambhvsh/haze/total?style=flat-square&color=6E7BF2&label=downloads" alt="Total downloads" /></a>
  <a href="https://github.com/iambhvsh/haze/stargazers"><img src="https://img.shields.io/github/stars/iambhvsh/haze?style=flat-square&color=E3B341&label=stars" alt="GitHub stars" /></a>
  <a href="https://github.com/iambhvsh/haze/commits/android"><img src="https://img.shields.io/github/last-commit/iambhvsh/haze/android?style=flat-square&color=3DDC84&label=updated" alt="Last commit" /></a>
  <a href="LICENSE"><img src="https://img.shields.io/github/license/iambhvsh/haze?style=flat-square&color=12131F" alt="MIT license" /></a>
</p>

<p>
  <img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/Kotlin-2.4-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin 2.4" />
  <a href="https://github.com/sponsors/iambhvsh"><img src="https://img.shields.io/badge/Sponsor-iambhvsh-EA4AAA?style=flat-square&logo=githubsponsors&logoColor=white" alt="Sponsor on GitHub" /></a>
  <a href="https://buymeacoffee.com/iambhvsh"><img src="https://img.shields.io/badge/Buy%20Me%20a%20Coffee-iambhvsh-FFDD00?style=flat-square&logo=buymeacoffee&logoColor=black" alt="Buy Me a Coffee" /></a>
</p>

[**Download APK**](https://github.com/iambhvsh/haze/releases/latest) &nbsp;&bull;&nbsp; [Changelog](CHANGELOG.md) &nbsp;&bull;&nbsp; [Docs](docs/README.md) &nbsp;&bull;&nbsp; [Issues](https://github.com/iambhvsh/haze/issues) &nbsp;&bull;&nbsp; [Sponsor](https://github.com/sponsors/iambhvsh)

</div>

---

## Install

Download a signed APK from [GitHub Releases](https://github.com/iambhvsh/haze/releases/latest). Newer versions can update in-app.

| Variant | Best for |
| --- | --- |
| `app-arm64-v8a-release.apk` | Most modern phones, tablets, and Android TVs (recommended) |
| `app-armeabi-v7a-release.apk` | Older 32-bit ARM devices |
| `app-universal-release.apk` | Universal fallback for supported ARM devices |

## ✨ Features

| Area | What you get |
| --- | --- |
| **Discover** | Trending carousel, top 10, weekly new episodes, personalized matches, live search with filters, "Can't decide?", and "Short on time?" |
| **Playback** | Media3 ExoPlayer, quality switching, mini player, PiP, Chromecast, Android TV D-pad UI, SmoothMotion, and volume boost |
| **Audio & Subtitles** | Original, dub, and multi-language audio plus stream or OpenSubtitles captions, auto-matched to your app language |
| **Smart Skip** | Intro, recap, and credits skip buttons powered concurrently by AniSkip and TheIntroDB |
| **Anime Accuracy** | Multi-cour episode resolution with air-date validation and same-day double-episode disambiguation |
| **Offline** | Single-episode or full-season downloads, pause/resume/retry, smart downloads, export to storage, and local video playback |
| **Profiles & Library** | Multiple profiles, kids mode with PIN lock, Watch Later, history, stats, calendar, reminders, and backup/restore |
| **Design** | Material 3 Expressive, dynamic color, themed icon, unified motion transitions, and 13 locales including RTL Arabic |

## How It Works

Haze does not host any video content.

```text
TMDB Metadata   -->  Haze Cloud (Worker proxy)  -->  Haze App
Skip Timestamps -->  AniSkip + TheIntroDB       -->  Media3 Player
Streams         -->  JSON Source Extensions     -->  Ranked Parallel Playback
```

Want to add or maintain a source? See the [extension guide](extensions/README.md) and [catalog format](docs/EXTENSIONS.md).

## 🛠️ Build From Source

<details>
<summary><b>Requirements, commands, and checks</b></summary>

<br />

Requires Android Studio (or JDK 17 and Android SDK platform `37.1`). No API key is needed for local builds because TMDB metadata is served via Haze Cloud.

```bash
git clone -b android https://github.com/iambhvsh/haze.git
cd haze
./gradlew installDebug
```

Common checks:

```bash
./gradlew :app:compileDebugKotlin
./gradlew :app:testDebugUnitTest
./gradlew :app:ktlintCheck :app:detekt
```

</details>

<details>
<summary><b>Tech stack</b></summary>

<br />

| Layer | Technologies |
| --- | --- |
| UI | Jetpack Compose, Material 3 Expressive `1.5.0`, Navigation Compose, Coil 3 |
| Core | Kotlin `2.4.21`, AGP `9.5.3` (built-in Kotlin), Hilt, Room `2.8.5` |
| Network | Retrofit, OkHttp `5.5.1`, kotlinx-serialization |
| Playback | Media3 ExoPlayer `1.11.2`, Media3 Downloads, RemoteCastPlayer, SmoothMotion |

</details>

## Branches & Docs

| Branch | Platform |
| --- | --- |
| `android` | Native Android and Android TV app (default) |
| `cloud` | Cloudflare Workers API proxy (`haze-cloud`) |
| `apple` | SwiftUI app for macOS and iOS |
| `windows` | .NET desktop app |

Docs: [Feature contracts](docs/FEATURES.md) &bull; [CI & releases](docs/CI.md) &bull; [Extensions](docs/EXTENSIONS.md) &bull; [Contributing](CONTRIBUTING.md) &bull; [Code of Conduct](CODE_OF_CONDUCT.md) &bull; [Security](SECURITY.md) &bull; [Agent rules](GEMINI.md)

## 💖 Support Haze

If Haze saves you time or you enjoy using it, you can support development here:

<p>
  <a href="https://github.com/sponsors/iambhvsh"><img src="https://img.shields.io/badge/GitHub%20Sponsors-iambhvsh-EA4AAA?style=for-the-badge&logo=githubsponsors&logoColor=white" alt="GitHub Sponsors" /></a>
  &nbsp;
  <a href="https://buymeacoffee.com/iambhvsh"><img src="https://img.shields.io/badge/Buy%20Me%20a%20Coffee-iambhvsh-FFDD00?style=for-the-badge&logo=buymeacoffee&logoColor=black" alt="Buy Me a Coffee" /></a>
</p>

## 🙌 Credits

Haze is built on top of [**OpenStream**](https://github.com/Ivorisnoob/OpenStream) by [**Ivorisnoob**](https://github.com/Ivorisnoob). Huge thanks for the original app, architecture, and extension system that made Haze possible.

Also powered by:
- [TMDB](https://www.themoviedb.org/) for metadata and artwork *(uses the TMDB API, not endorsed or certified by TMDB)*
- [OpenSubtitles](https://www.opensubtitles.org/) for subtitles
- [AniSkip](https://aniskip.com/) and [TheIntroDB](https://theintrodb.org/) for skip timestamps
- [Material 3 Expressive](https://m3.material.io/) for the design system

## Star History

<a href="https://www.star-history.com/?repos=iambhvsh%2Fhaze&type=date">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="https://api.star-history.com/chart?repos=iambhvsh/haze&type=date&theme=dark" />
    <source media="(prefers-color-scheme: light)" srcset="https://api.star-history.com/chart?repos=iambhvsh/haze&type=date" />
    <img alt="Star History Chart" src="https://api.star-history.com/chart?repos=iambhvsh/haze&type=date" width="100%" />
  </picture>
</a>

## Contributors

<a href="https://github.com/iambhvsh/haze/graphs/contributors">
  <img src="https://contrib.rocks/image?repo=iambhvsh/haze" alt="Haze contributors" />
</a>

---

<div align="center">
  Released under the <a href="LICENSE">MIT License</a> &nbsp;&bull;&nbsp; <a href="#readme-top">Back to top</a>
</div>
