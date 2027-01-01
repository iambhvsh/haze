<div align="center">

<img src="src/OpenStream.Desktop/Assets/icon.png" width="128" alt="OpenStream app icon">

# OpenStream for Windows

**Movies, series and anime in one native Windows app.**

Open it, pick something, and it plays. Dubs, subtitles, downloads and a player that needs no codecs.

[![Latest release](https://img.shields.io/github/v/release/Ivorisnoob/openstream-windows?color=FF5F8A&label=release)](https://github.com/Ivorisnoob/openstream-windows/releases/latest)
[![License: GPL v3](https://img.shields.io/badge/license-GPL--3.0-1A1030)](LICENSE)
![Windows 11](https://img.shields.io/badge/Windows-11-0078D4)
![.NET 10](https://img.shields.io/badge/.NET-10-512BD4?logo=dotnet&logoColor=white)

[**Download for Windows 11**](https://github.com/Ivorisnoob/openstream-windows/releases/latest)

</div>

The Windows sibling of [OpenStream for Android](https://github.com/Ivorisnoob/OpenStream), built with WinUI 3.

## Download

From the [latest release](https://github.com/Ivorisnoob/openstream-windows/releases/latest), for Windows 11 on x64:

| File | What it is |
| --- | --- |
| `OpenStream-<version>-win-x64.msi` | **The installer.** Needs no administrator rights. |
| `OpenStream-<version>-win-x64-portable.zip` | **Portable.** Unzip it anywhere and run `OpenStream.exe`. |

The release is not code-signed, so SmartScreen may warn: choose **More info**, then **Run anyway**.
[INSTALL.md](INSTALL.md) has the details, including where your library is kept and how to uninstall.

## Features

- **Home, Browse and Search**, title and people pages, **Watch Later**, **Calendar**, **History** and **Downloads**.
- **A player built on mpv**, so MKV, HEVC, AV1, Dolby and DTS need nothing installed.
- **Sound**: switch language, get dubs from other sources at the same position, and boost the volume to 300%.
- **Subtitles** from the film, from OpenSubtitles or from a file.
- **Skip intro and credits**, next episode and a sleep timer.
- **Quiet by design**: links are found and checked before you press play, and a dead one is replaced where you were.
- **Private DNS** built in and on from the start, for networks that block titles and pictures. Change it in
  **Settings > Connection**.
- **Made for Windows**: a small window that stays on top, media keys, taskbar progress, drag and drop, and "Open with"
  for video files.

### Not here yet

- From Android: the web players, the anime engines Re:Anime, AnimeGG and AniPM, profiles, custom lists, casting,
  translations, statistics, new-episode notifications, smooth motion, Anime4K looks, shaders and picture sliders.
  Without the web players, some titles that play on Android do not play here.
- Adaptive (HLS) streams play but cannot be downloaded.
- ARM64 builds.

## How streams work

OpenStream doesn't host any video. Titles and artwork come from [TMDB](https://www.themoviedb.org/). Streams come from
**source extensions** listed in a JSON catalog. The app asks the enabled sources, checks that a link really is a video,
and moves on to the next one when it fails. Not every title is available. Stremio add-ons can be added in
**Settings > Advanced**.

## Keyboard

| Key | Action |
| --- | --- |
| `Ctrl+F` | Search |
| `Ctrl+B` | Show or hide the sidebar |
| `Ctrl+H` | Home |
| `Ctrl+R` | Refresh the page |
| `Ctrl+O` | Open a video file |
| `Alt+Left` | Back |
| `Space` | Play or pause |
| `Left` / `Right`, `J` / `L` | Back or ahead 10 seconds |
| `Up` / `Down`, `M` | Volume, mute |
| `N` | Next episode |
| `S` | Skip the intro or credits |
| `C` | Subtitles menu |
| `P` | Small window on top |
| `T` | Theater mode |
| `F` / `F11`, `Esc` | Full screen, and out of it |

## Build from source

You need Windows 11, the [.NET 10 SDK](https://dotnet.microsoft.com/download), PowerShell 7 and a free
[TMDB API key](https://www.themoviedb.org/settings/api).

```powershell
git clone https://github.com/Ivorisnoob/openstream-windows.git
cd openstream-windows
"TMDB_API_KEY=your_key_here" | Add-Content local.properties
.\scripts\get-libmpv.ps1   # once: the player library, about 100 MB
dotnet build src\OpenStream.Desktop\OpenStream.Desktop.csproj -p:Platform=x64
dotnet test tests\OpenStream.Core.Tests\OpenStream.Core.Tests.csproj
```

The app is then `src\OpenStream.Desktop\bin\x64\Debug\net10.0-windows10.0.26100.0\OpenStream.exe`.

For the installer and the portable zip, install WiX once and run the script:

```powershell
dotnet tool install --global wix --version 5.0.2
.\scripts\build-installer.ps1
```

They land in `artifacts`. The script builds the TMDB key into the app so that it works at once. The key is never written
in this repository, but it can be extracted from a build, so use one you can replace.

[docs/HOW-IT-WORKS.md](docs/HOW-IT-WORKS.md) explains the code.

## Contributing

Bug reports, fixes and ideas are welcome. Start with [CONTRIBUTING.md](CONTRIBUTING.md). Changes in each release are in
[CHANGELOG.md](CHANGELOG.md).

## License

[GNU General Public License v3.0](LICENSE). Copyright (C) 2026 Ivor.

## Acknowledgments

- [TMDB](https://www.themoviedb.org/) for metadata and artwork. This product uses the TMDB API but is not endorsed or
  certified by TMDB.
- [mpv](https://mpv.io/) for playback, used as an unmodified LGPL build
- [OpenSubtitles](https://www.opensubtitles.org/) for subtitles
- [AniSkip](https://aniskip.com/), ani.zip and [AniList](https://anilist.co/) for anime skip times

The licences of the components in a release are in
[licenses.txt](src/OpenStream.Desktop/Assets/licenses.txt).
