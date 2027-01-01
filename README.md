<div align="center">

<img src="docs/assets/icon.png" width="128" alt="Haze app icon">

# Haze

**Movies, series and anime in one native Android app.**

Browse what's trending, pick up where you left off, and watch with a real player:
quality switching, subtitles, dubs, downloads and picture-in-picture.

[![Latest release](https://img.shields.io/github/v/release/iambhvsh/haze?color=8A94B8&label=release)](https://github.com/iambhvsh/haze/releases/latest)
[![License: MIT](https://img.shields.io/badge/license-MIT-12131F)](LICENSE)
![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?logo=kotlin&logoColor=white)

[**Download the latest APK**](https://github.com/iambhvsh/haze/releases/latest)

</div>

## Features

**Discover**
- A Home screen with a trending carousel, a top 10, new episodes this week, and popular movies,
  series and anime
- Like titles to get a row of matches picked for you
- "Can't decide?" picks something for you, and "Short on time?" finds what fits the minutes you have
- Search that runs as you type, with filters, genres, trending picks and recent searches
- Title pages with seasons and episodes, cast, trailers that play in the app, and similar titles

**Watch**
- Continue watching: resume from the exact spot, and the next episode is lined up for you
- Auto-play the next episode, and watched marks on episodes you've finished
- Switch quality in the player (up to 4K where the source has it)
- Subtitles in many languages, from the stream or from OpenSubtitles
- Cast to a TV with Chromecast, or install the app on Android TV
- Smooth motion, picture looks and volume boost when you want them
- Pick the audio: original, dub, or another language when a source carries it
- A mini player keeps the video going while you browse, and picture-in-picture works outside the app

**Keep**
- Download a single episode or a whole season, with pause, resume and retry, and play it offline
- Smart downloads that keep your next episodes ready, and saving a download as a normal video file
- Profiles with their own lists and history, including kids profiles and PINs
- New episode notifications, reminders and a calendar of what's coming
- Back up your library to a file and restore it
- A Continue watching widget for your home screen
- Your stats: time watched, top genres, finished shows and most watched titles
- Saved and History, each with its own search, filters and sorting
- In-app updates: check GitHub for a new release, then download and install it without leaving the app

**Feel**
- Material 3 Expressive design with dynamic color on Android 12 and up
- A themed app icon that follows your wallpaper colors
- Layouts built for phones, tablets, landscape and TV
- Translated into 13 languages and regional variants

## How streams work

Haze doesn't host any video. Titles and artwork come from [TMDB](https://www.themoviedb.org/).
Streams come from **source extensions** listed in a JSON catalog. The app checks every installed
source in parallel, ranks the results, and plays the best one. If a source fails, it moves on to
the next.

Not every title is available yet, and coverage grows as sources are added. Want to add one? See
the [extension contributor guide](extensions/README.md) and the
[catalog format](docs/EXTENSIONS.md).

## Build from source

You need Android Studio (or JDK 17 and the Android SDK) and a free
[TMDB API key](https://www.themoviedb.org/settings/api).

```bash
git clone https://github.com/iambhvsh/haze.git
cd Haze
echo "TMDB_API_KEY=your_key_here" >> local.properties
./gradlew installDebug
```

Without a key the app falls back to TMDB's `DEMO_KEY`, which is heavily rate-limited.

## Tech stack

| Area | What's used |
| --- | --- |
| UI | Jetpack Compose, Material 3 Expressive (`1.5.0`) |
| Language and build | Kotlin 2.4, AGP 9 with built-in Kotlin, Gradle version catalog |
| Architecture | Single activity, Navigation Compose, MVVM with `StateFlow`, Hilt |
| Data | Retrofit, OkHttp, kotlinx-serialization, Room, Coil 3 |
| Playback | Media3 ExoPlayer (HLS and MP4), a Media3 download service, and a hidden WebView fallback for web sources |

Architecture notes and conventions are in [GEMINI.md](GEMINI.md).

## Contributing

Bug reports, fixes and new sources are all welcome. Start with [CONTRIBUTING.md](CONTRIBUTING.md).

## License

[MIT](LICENSE)

## Acknowledgments

- [TMDB](https://www.themoviedb.org/) for metadata and artwork. This product uses the TMDB API but
  is not endorsed or certified by TMDB.
- [OpenSubtitles](https://www.opensubtitles.org/) for subtitles
- [Material 3 Expressive](https://m3.material.io/) for the design system
