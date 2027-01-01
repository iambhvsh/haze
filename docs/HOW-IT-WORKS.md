# How it works

## Layout

```text
src/OpenStream.Core          domain models, TMDB, settings and library, sources, downloads
src/OpenStream.Desktop       WinUI 3 shell, pages, controls and playback
tests/OpenStream.Core.Tests
installer, scripts           the MSI, and what builds it
```

Pages never talk to TMDB or a source directly: they read state and forward intent. The core services own the network and
the files, and playback lives in one service.

## TMDB key

Looked for in this order: `TMDB_API_KEY` in the environment, a key saved in **Settings > Advanced** (kept in Windows
Credential Manager), the key built into a release, then a `local.properties` file in the app's folder or one above it.

## DNS

Some internet providers answer wrongly for TMDB, so every connection finds its address through `AppDns`. It asks the
server chosen in **Settings > Connection** over HTTPS (AdGuard unfiltered from the start, as on Android). When that server
can't be reached or knows no address, the network's own DNS is asked. Names of the home network never leave it.

- An `HttpClient` needs `ConnectCallback = Network.ConnectAsync` in its handler. A test fails for one without it.
- The player opens playlists itself and can only use Windows' DNS, so it is given `PlayerProxy`, a proxy on this PC that
  connects through `AppDns`. Encrypted streams stay encrypted through it.
- Pages opened in the browser use the browser's DNS.

This gets past blocks by DNS. A network that blocks the addresses themselves, or reads the site's name from the
connection, needs a VPN.

## Sources

`Assets/extensions.json` is the catalog. `StreamResolver` asks the enabled sources, `StreamProbe` checks that a link is
really a video, and `StreamFinder` runs one shared search per title and hands out the next best link when one fails.
`RemoteFile` reads plain files for the player: start and index together, and on again after a dropped connection.

HdHub is used first for films and series, and Anikoto for anime (`StreamResolution.FirstFor`). The languages a file has
are read from its name (`Languages.Mentioned`).

## Caching

Under `%LOCALAPPDATA%\OpenStream\cache`. Saved TMDB answers are shown at once and refreshed behind. Pictures are kept on
disk (up to 600 MB, the least used go first) and decoded ones in memory (`Helpers/Art.cs`).

## Downloads

Real files in `%LOCALAPPDATA%\OpenStream\downloads`. They use HTTP range requests to pause and resume.

## The hidden mouse pointer

WinUI has no "none" pointer, so the build writes a transparent one into `OpenStream.exe`
(`OpenStreamAddBlankCursor` in the project file) and `PointerHost` uses it.

## Making a release

1. Set `Version` in `OpenStream.Desktop.csproj` and add the release to `CHANGELOG.md`.
2. Commit, run the tests, then run `scripts/build-installer.ps1`.
3. Tag the commit `v<version>` and attach the MSI, its `.sha256` file and the portable zip to the release.
