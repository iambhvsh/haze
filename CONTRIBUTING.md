# Contributing to OpenStream for Windows

Bug reports, fixes and ideas are welcome. Please be respectful to everyone here.

## Reporting a bug

Open an issue with your Windows version, the OpenStream version (Settings, About), what you did, what happened and what
you expected. A screenshot helps for anything you can see. For playback, name the title and episode. Never post your
TMDB key.

## Making a change

1. For anything bigger than a small fix, open an issue first so the approach can be agreed.
2. Fork, make a branch, and keep the pull request to one topic.
3. Build and test as described in the [README](README.md#build-from-source).
4. Open the pull request against `main`. Include a screenshot for anything visible.

## What to keep in mind

- Pages show state and pass on what the user asked for. The network and the files belong to the services in
  `OpenStream.Core`, and playback to `PlaybackService`.
- Use WinUI controls and theme resources, not fixed colours, except over film artwork.
- Think about long titles, missing artwork, a narrow window, no connection and keyboard use.
- Keep technical detail out of the interface. When something fails, the app tries the next option before it says so.
- Add a test for logic that is easy to break, such as choosing between sources.
- Never commit a TMDB key, `local.properties` or anyone's personal data.
- Add a line to [CHANGELOG.md](CHANGELOG.md) when a user would notice the change.

## Licence

By contributing you agree that your work is released under the [GNU General Public License v3.0](LICENSE).
