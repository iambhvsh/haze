# Changelog

What changed in each release of OpenStream for Windows, newest first.

## Unreleased

- Titles, pictures and films load on networks that block them by DNS. OpenStream now asks AdGuard for addresses over an
  encrypted connection, as on Android. Choose Cloudflare, Google or your network's own DNS in Settings, under
  Connection.
- The film catalog's second address is tried when the first one stays silent, not only when it refuses.
- When the film catalog can't be reached, the app says so and what to try, instead of "The request was cancelled."

## 1.0.1 - 2026-12-26

- Fixed the app closing when you go full screen from the small window.

## 1.0.0 - 2026-12-24

The first public release.

### Watching

- A player built on mpv: MKV, HEVC, AV1, Dolby and DTS play with nothing else to install.
- Quality, sound language and subtitles from the player. Subtitles come from the film, from OpenSubtitles or from a
  file.
- Dubs and other languages from other sources, switched at the same position and remembered. Anime has its own choice.
- Volume boost to 300%, and a setting that evens out loud and quiet parts.
- Skip intro and credits, next episode, and a sleep timer.
- A link that stops working is replaced at the same position.

### Finding things

- Home, Browse, Search, title and people pages, with trending titles, genres and similar titles.
- Watch Later, Continue watching, History, and a Calendar of new episodes.
- Downloads that pause and resume, and play without a connection.

### Windows

- A small window that stays on top, media keys, taskbar progress, drag and drop, and "Open with" for video files.
- The window's place and the sidebar are kept from one start to the next.
- An installer that needs no administrator rights, and a portable zip.
