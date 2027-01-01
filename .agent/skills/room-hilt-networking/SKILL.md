---
name: room-hilt-networking
description: Anti-hallucination guardrails for this repo's pinned data/DI stack: Room + KSP, Hilt, Retrofit 3, OkHttp 5, Coil 3, kotlinx.serialization, TV Material, and R8/ProGuard. Use when editing data/local/, di/, data/network/, data/remote/, data/images/, presentation/tv/, or app/proguard-rules.pro.
---

# Room, Hilt, Networking & Coil 3 Guardrails

Always respect the exact versions pinned in `gradle/libs.versions.toml` — never upgrade, downgrade, or hardcode versions unless explicitly asked.

## Room & KSP (`data/local/`)
- Use **KSP**, never `kapt`.
- Any `@Entity` schema change **must** bump the database version and provide an explicit `Migration` (do not silently add `fallbackToDestructiveMigration()` in production code).
- Keep DAO queries non-blocking (`suspend` or `Flow<T>`); never run Room queries on the main thread.
- Use parameterized Room queries only — never concatenate user input into raw SQL strings.

## Hilt DI (`di/`)
- Use **KSP** (`hilt-compiler`), never `kapt`.
- Verify the exact `hiltViewModel()` import for the pinned `hilt-navigation-compose` version before changing screen ViewModel bindings.
- Scope bindings conservatively (`@Singleton` only for genuinely shared stateful dependencies like `OkHttpClient`, `AppDatabase`, repositories).
- Do not introduce `object` singletons or service locators that bypass Hilt.

## Retrofit 3, OkHttp 5 & Serialization (`data/network/`, `data/remote/`, `data/extensions/`)
- Use `kotlinx.serialization` with `retrofit-converter-kotlinx-serialization` — do **not** suggest Gson or Moshi.
- Reuse the Hilt-provided `OkHttpClient` (with DoH and caching) via `newBuilder()` instead of creating unshared clients.
- Remember `HttpLoggingInterceptor` is `debugImplementation` only (see `src/debug` vs `src/release` `LoggingInterceptorFactory.kt`).
- Annotate DTOs with `@Serializable` and handle missing/unknown JSON fields cleanly (`ignoreUnknownKeys = true`).

## Coil 3 (`data/images/` & Compose UI)
- This repo uses **Coil 3** (`coil3.*` package, `coil-network-okhttp`), **not** Coil 2 (`coil.*`).
- Never mix Coil 2 imports or builder APIs with Coil 3.

## Android TV (`presentation/tv/`) & R8 (`app/proguard-rules.pro`)
- Do not blindly swap `androidx.tv.material3` and phone `androidx.compose.material3` components — they have distinct APIs and focus behavior.
- Release builds run with `isMinifyEnabled = true` and `isShrinkResources = true`; verify ProGuard/R8 keep rules when adding reflection-based code or new `@Serializable` / Retrofit / Cast types.
