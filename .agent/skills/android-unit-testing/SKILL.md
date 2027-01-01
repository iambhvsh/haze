---
name: android-unit-testing
description: Guardrails for JVM unit tests in app/src/test/ matching this repo's JUnit4 + OkHttp MockWebServer setup. Use when adding or updating unit tests without introducing unapproved test dependencies.
---

# Android Unit Testing Guardrails

This repository already contains 39 JVM unit test files using **JUnit 4** (`junit:junit`) and **OkHttp MockWebServer** (`okhttp-mockwebserver`).

## Dependencies & Style
- Stick to the test dependencies already in `gradle/libs.versions.toml` (`junit`, `okhttp-mockwebserver`, `androidx-junit`, `espresso-core`, `compose-ui-test-junit4`).
- Do **not** add MockK, Mockito, Robolectric, Kotest, or Truth unless explicitly requested.
- Match existing naming and package structure (e.g., `app/src/test/java/com/ivor/openstream/.../*Test.kt`).

## What to Test
- Focus on pure deterministic logic: parsers, rankers, matchers, cache policies, charset handling, URL validation, and presentation mappers.
- Use `MockWebServer` for HTTP client / parser / cache tests instead of hitting live external services or TMDB.
- Do not add throwaway probe tests or duplicate tests solely to inflate coverage.

## Verification
- Run the narrowest relevant test class first, or the full JVM suite:
  ```sh
  ./gradlew :app:testDebugUnitTest
  ```
- Report exact pass/fail output; never claim tests pass without running them.
