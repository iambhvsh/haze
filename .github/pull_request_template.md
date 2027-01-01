<!--
Pull requests for Android go to the `android` branch. Check the base dropdown
before opening this PR. See CONTRIBUTING.md.
-->

## What this changes

<!-- Short summary of the change and the problem it solves. -->

Fixes #

## Why

<!-- Root cause or goal. If the real issue was in a lower layer, explain it here. -->

## States handled

<!-- Delete items that genuinely do not apply. -->

- Loading:
- Empty:
- Error / offline:
- Long titles / missing artwork:
- RTL (Arabic) / TV D-pad:
- Landscape / tablet:

## Screenshots or recording

<!-- Required for any UI change. -->

## Checklist

- [ ] Targets `android` branch and stays focused on one topic
- [ ] Compiles with `./gradlew :app:compileDebugKotlin`
- [ ] Passes `./gradlew :app:testDebugUnitTest`
- [ ] Added unit tests (and E2E/instrumented tests where applicable)
- [ ] No `Any`, unchecked `as` casts, `!!`, `@Suppress`, `@SuppressWarnings`, `@Ignore`, empty `catch`, or TODO stubs
- [ ] New files use single-word names
- [ ] No hardcoded UI colors or strings (uses `MaterialTheme.colorScheme` and string resources)
- [ ] Updated docs (`docs/FEATURES.md`, `README.md`, etc.) if behavior or workflows changed
- [ ] No secrets (`local.properties`, API keys, keystores, passwords) committed

### If this touches one of these areas

- [ ] **Playback or source change**: named any undocumented third-party behavior relied on
- [ ] **Room schema change**: added a real `Migration` in `di/DatabaseModule.kt`
- [ ] **Extension catalog change**: `app/src/main/assets/extensions/official-repo.json` matches `extensions/index.json` byte-for-byte
- [ ] **User-visible APK change**: commit message ends with a `Changelog:` section
