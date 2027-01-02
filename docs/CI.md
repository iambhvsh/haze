# CI and releases (`.github/workflows/`)

Two workflows run on `android`, and **both hang off an `authorize` job that runs first**:

- `build.yml`: builds debug and release APKs, uploads workflow artifacts, and publishes a GitHub
  Release when a new version is pushed.
- `codeql.yml`: scans `actions` and `java-kotlin` (manual build mode running `assembleDebug`
  because autobuild guesses wrong on Android projects).

Both workflows ignore `**.md` and `docs/**` on push and pull request. Workflow-level
`permissions: {}` is the default; each job requests only what it needs.

## APK size and caching

**Judge APK size from the minified release, never the debug APK.** The debug APK carries full
Compose tooling while the release is minified with `isShrinkResources`.
`androidResources.localeFilters` must stay identical to `res/xml/locales_config.xml`: without it,
transitive libraries advertise language configurations the app does not support and inflate
`resources.arsc`.

Both `build-debug` and `build-release` use `gradle/actions/setup-gradle` (pinned by SHA) and pass
`--build-cache --no-daemon -Dorg.gradle.jvmargs=-Xmx4g`. Local builds also enable parallel
execution, build caching, and the configuration cache in `gradle.properties`.

## Authorization gate

**The authorize gate is not a formality and its denials are not bugs to fix.** A run proceeds only
when the actor has write access:

- Same-repo pull requests are authorized by construction.
- `push` and `workflow_dispatch` require the actor to be the repository owner or listed in the
  `TRUSTED_ACTORS` repository variable.
- Fork pull requests require `author_association` of `OWNER`, `MEMBER`, or `COLLABORATOR`.

An outside fork PR builds nothing so untrusted Gradle code never runs on a runner. Fork PRs that
are authorized still skip `build-release` and `publish-release` because signing secrets are not
exposed to forks.

## Action pinning

All GitHub Actions are pinned to full-length commit SHAs (Node 24 majors where available). Update
pins with the matching commit SHA rather than floating tags.

## Signing

`build-release` decodes the release keystore from four repository secrets:

- `HAZE_KEYSTORE_BASE64`
- `HAZE_KEYSTORE_PASSWORD`
- `HAZE_KEY_ALIAS`
- `HAZE_KEY_PASSWORD`

If any of those four secrets is missing, `build-release` builds an unsigned release APK to verify
R8 shrinking without failing the job.

TMDB metadata is proxied through `haze-cloud`, so CI does not require a `TMDB_API_KEY` secret.

## Automatic tags and release notes

`publish-release` runs after `build-release` on pushes to `android` or tags matching `v*`:

1. On a push to `android`, it reads `versionName` from `app/build.gradle.kts` and forms `v<versionName>`.
   If that release already exists, it skips publishing.
2. On a tag push (`v*`), it uploads and clobbers the signed release APKs on that release.
3. When creating a new release, it extracts the matching `## [<version>]` section from
   `CHANGELOG.md` and passes it via `--notes-file`. If no matching section exists, it falls back
   to `--generate-notes`.

Free text from environment variables is passed through `env:`, never interpolated directly into
shell commands.
