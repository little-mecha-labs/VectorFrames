# VectorFrames — Development Plan

Status: v0.2 (project scaffolded) · Companion to [REQUIREMENTS.md](REQUIREMENTS.md) and [DESIGN.md](DESIGN.md)

This covers how the app is built, tested, versioned and released. Exact library versions are
pinned in `gradle/libs.versions.toml` when the project is scaffolded (latest stable at that
time) and kept current by Dependabot — this document names the tools, not their version numbers.

**Scaffold status (Dec 2026):** everything in this document exists in the repo except where
marked *planned*.

## 1. Tech stack

### 1.1 Language & build

| Concern | Choice | Notes |
|---|---|---|
| Language | **Kotlin** (K2 compiler) | Only Kotlin in the app; no Java sources. |
| Build | **Gradle** with Kotlin DSL, **version catalog** (`libs.versions.toml`), **convention plugins** in `build-logic/` | One place for shared Android/Kotlin/Compose/test config. Configuration cache and build cache on. |
| Android Gradle Plugin | Latest stable (AGP 9 with built-in Kotlin) | |
| JDK | 21 (toolchain set in Gradle) | Same on CI and dev machines. |
| SDK levels | `minSdk 29` (Android 10), `targetSdk`/`compileSdk` = latest stable | Google Play requires targeting a recent API level; bump yearly. |
| IDE | Android Studio, latest stable | |

### 1.2 App libraries

| Area | Library | Used for |
|---|---|---|
| UI | **Jetpack Compose** (BOM), **Material 3**, Material 3 **adaptive** layouts, window size classes | All UI chrome: panels, inspector, home, sheets. |
| Navigation | Navigation Compose (type-safe routes) | Home ↔ editor ↔ settings. |
| Canvas | Custom `View`/`SurfaceView` with Android `Canvas` (hardware-accelerated) hosted in Compose via `AndroidView` | Main document renderer (DESIGN §7.5). |
| Pen ink | **Jetpack Ink** (`androidx.ink`), **graphics-core** (front-buffered rendering), **androidx.input** (motion prediction) | Low-latency wet ink, pressure/tilt strokes. |
| Handwriting | Compose text fields with Android stylus handwriting (Android 14+) | Writing into text and number fields. |
| Recognition | **ML Kit Digital Ink Recognition** (on-device) to start; custom rules for wireframe marks | Shape recognition, sketch-to-wireframe, handwritten search. |
| Image ML | **ML Kit Subject Segmentation** (on-device) | Background removal (IMG-03). |
| Concurrency | Kotlin **coroutines** + **Flow** | Autosave, export, rendering jobs. |
| Immutable model | **kotlinx.collections.immutable** (persistent collections) | Immutable document snapshots, cheap undo. |
| Serialization | **kotlinx.serialization** (JSON) | `.vframes` document format. |
| Database | **Room** *(planned, M3)* | Document index, thumbnails, recents, folders, trash. The scaffold stores one `.vframes` file per document. |
| Settings | **DataStore** (Preferences) | Handedness, pen buttons, pressure curve, gestures. |
| DI | **Hilt** | Dependency injection across modules. |
| Background work | **WorkManager** | Large exports, trash cleanup, font downloads. |
| Images | **Coil** | Thumbnails in the home grid and asset panel. |
| Fonts | Compose **Downloadable Google Fonts** provider | TXT-01, keeps the APK small. |
| PDF | `android.graphics.pdf.PdfDocument` | PDF export. |
| Billing | **Google Play Billing** | Pro unlock / subscription (decision open). |
| Logging | **Timber** | Debug logging; stripped in release. |
| Crash reporting | **Firebase Crashlytics**, *off until the user opts in* (NFR-08) | Crash-free rate target NFR-03. |

Pure-Kotlin modules (`:core:model`, `:core:geometry`) depend on **no Android classes**, so
they run fast JVM tests and can move to Kotlin Multiplatform later without rewrites.

### 1.3 Project modules

As in DESIGN §7.2:

```
build-logic/                 Gradle convention plugins
app/                         :app
feature/home | editor | export
core/model | geometry | input | render | io | data | ui
library/wireframe            built-in wireframe kit & templates
benchmark/                   Macrobenchmark + Baseline Profile generator (planned)
docs/                        requirements, design, ADRs
```

Dependency rule: `feature → core`, never `feature → feature`; `core:geometry` depends on no
other project module and `core:model` only on `core:geometry`; `core:*` and `library:*` never
depend on `feature:*` or `app`. Enforced at configuration time by the convention plugins
(`build-logic/convention/src/main/kotlin/vf/ModuleRules.kt`), so any build fails on a violation.

### 1.4 Testing tools

| Level | Tools |
|---|---|
| Unit (JVM) | JUnit 5, **AssertK**, **Turbine** (Flows), **MockK** (sparingly — prefer fakes) |
| Property-based | **Kotest property testing** for geometry (e.g. union is commutative, undo∘apply = identity) |
| Android-on-JVM | **Robolectric** for Room, DataStore, `Canvas` code paths |
| Screenshot | **Roborazzi** — Compose UI screenshots and renderer golden images on the JVM |
| UI / instrumented | Compose UI test + Espresso on **Gradle Managed Devices** (tablet emulator profiles, landscape & portrait) |
| Pen input | Replaying recorded `MotionEvent` streams (pressure, tilt, hover, palm) in instrumented tests |
| Performance | **Macrobenchmark** (startup, pan/zoom, drawing) + **Baseline Profiles** shipped in the app *(planned, M0)* |
| Real devices | **Firebase Test Lab** (tablets) nightly *(planned)*; physical pen-tablet lab for latency and palm rejection before each release |
| Coverage | **Kover**; ≥ 80% on `core:model`, `core:geometry`, `core:io` (NFR-12) |

### 1.5 Code quality

| Tool | What it does |
|---|---|
| **ktlint** (via **Spotless**) | Formatting; auto-fix locally with `./gradlew spotlessApply`. |
| **detekt** | Static analysis and complexity rules. |
| **Android Lint** | Android-specific checks; warnings as errors in CI for new code (baseline for existing). |
| **Compose compiler reports** | Catch unstable classes causing extra recompositions in panels. |
| **Dependency Guard** *(planned)* | Fails the build if the release classpath changes unexpectedly. |

## 2. Source control & branching

- **Repository:** `little-mecha-labs/vectorframes` on GitHub. Default branch: `main`.
- **Trunk-based development:** short-lived branches off `main` (`feat/…`, `fix/…`,
  `chore/…`), merged by pull request within a few days. Unfinished features land behind
  **feature flags** instead of long-lived branches.
- **Branch protection on `main`:** pull request required, all required CI checks green, at
  least one approval (once there is more than one developer), linear history, **squash merge**.
- **Commit messages:** **Conventional Commits** (`feat:`, `fix:`, `perf:`, `refactor:`,
  `docs:`, `test:`, `build:`, `ci:`, `chore:`; `!` for breaking). These drive the changelog
  and version bumps.
- **Repo files:** `CONTRIBUTING.md`, PR template, issue templates (bug, feature) and
  `.editorconfig` are in place. Still to add: `CODEOWNERS` (once the team is known) and
  `LICENSE` (decision open).
- **Decisions:** significant technical decisions are written as short ADRs in `docs/adr/`
  (`0001-vector-network-path-model.md`, …).

## 3. Versioning

There are four separate things with versions:

### 3.1 App version

- **`versionName` = Semantic Versioning** `MAJOR.MINOR.PATCH`:
  - `0.y.z` during closed/open beta (MVP), `1.0.0` at public launch.
  - MINOR for new features, PATCH for fixes, MAJOR for big product changes (not tied to the
    file format).
- **`versionCode`** (integer Google Play needs, must always increase), derived from the name:
  `MAJOR * 1_000_000 + MINOR * 10_000 + PATCH * 100 + BUILD` where `BUILD` (0–99) counts
  re-uploads of the same version. Example: `1.4.2` → `1040200`.
- **Single source of truth:** `version.txt` at the repo root, updated only by release-please.
  `app/build.gradle.kts` reads it and computes `versionCode`; CI passes `-PversionBuild=N`
  for re-uploads.
- **Git tags:** `v1.4.2` on the commit that was released.
- **Automation:** **release-please** watches Conventional Commits on `main` and keeps a
  "Release vX.Y.Z" pull request open with the version bump and `CHANGELOG.md`. Merging it
  creates the tag and GitHub Release, which triggers the release pipeline.

### 3.2 Document format version

- `.vframes` files carry an integer `formatVersion` (NFR-11), independent of the app version.
- Any change to the saved model bumps it and adds a migration `vN → vN+1` in `core:io`.
- CI keeps a corpus of sample files from every format version and checks they all open and
  round-trip.
- An older app opening a newer file shows "update the app" and opens it read-only.

### 3.3 Database schema version

- Room schema version with exported schemas committed to `core/data/schemas/`, and
  auto-migrations tested in CI.

### 3.4 Dependency versions

- All versions in `gradle/libs.versions.toml`. **Dependabot** (`.github/dependabot.yml`)
  opens grouped weekly update PRs (Kotlin, AndroidX/Compose, testing, quality tools, GitHub
  Actions); CI must pass before merge.

## 4. CI/CD (GitHub Actions)

### 4.1 Pipelines

| Workflow | Trigger | Steps | Time budget |
|---|---|---|---|
| **PR check** (`.github/workflows/pr.yml`) | Every pull request and push to `main` | Spotless, detekt, Android Lint, unit + Robolectric/screenshot tests, Kover coverage rule, module-dependency rules, debug APK (artifact) | < 15 min |
| **Instrumented** (`instrumented.yml`) | Nightly, manual, and PRs touching `app`, `feature/editor`, `core/input`, `core/render` | Compose UI tests on a Gradle Managed Device (Pixel Tablet, API 34) | < 45 min |
| **Release** (`release.yml`) | Push to `main` | release-please keeps the release PR up to date; when it is merged: full checks, signed **AAB** and R8-optimized, signed **APK** (for direct install), both + R8 mapping attached to the GitHub Release, upload to Play **internal** track. Can also be run manually with a tag to rebuild an existing release's assets | — |
| **Dependabot** (`dependabot.yml`) | Weekly | Grouped dependency and GitHub Actions update PRs | — |
| **Nightly benchmarks + Firebase Test Lab** *(planned)* | Nightly | Macrobenchmarks compared with the previous night (> 10% regression opens an issue); real tablets on Test Lab | — |
| **Promote** *(planned)* | Manual | internal → closed → open beta → production with staged rollout; until then, promote in Play Console | — |

CI speed: Gradle build cache via `gradle/actions/setup-gradle` (only `main` writes it),
configuration cache, `--continue` so one run reports every failure.

### 4.2 Signing & secrets

- **Play App Signing**: Google holds the app signing key; we hold only the **upload key**.
- Upload keystore and its passwords stored as **GitHub Actions secrets** in a protected
  `release` environment that requires manual approval: `VF_UPLOAD_KEYSTORE_BASE64`,
  `VF_UPLOAD_STORE_PASSWORD`, `VF_UPLOAD_KEY_ALIAS`, `VF_UPLOAD_KEY_PASSWORD`.
- Play publishing via a Google Cloud service account (`PLAY_SERVICE_ACCOUNT_JSON` secret in the
  same environment), used by the `r0adkll/upload-google-play` action. Uploading is switched on
  by the `PLAY_UPLOAD_ENABLED=true` environment variable once the Play Console app exists.
- No secrets in the repo; `local.properties` and keystores are git-ignored.

### 4.3 Build types

| Build type | Purpose | Differences |
|---|---|---|
| `debug` | Development | App ID suffix `.debug` (installs next to release). Debug menu, StrictMode and LeakCanary *(planned)*. |
| `benchmark` *(planned)* | Macrobenchmark & Baseline Profiles | Release-like (R8, no debug tools), signed with debug key. |
| `release` | Play Store | R8 full mode, shrink resources, Baseline Profile, Crashlytics (opt-in). |

No product flavors for free/pro: one build, features unlocked by Play Billing.

### 4.4 Release process

1. Merge features to `main` continuously (flags hide unfinished work).
2. release-please's "Release vX.Y.Z" PR shows the changelog → review → merge.
3. Merging it tags the release; `release.yml` waits for approval of the `release` environment,
   then builds and uploads to the **internal** track.
4. Team tests on pen tablets using the release checklist (latency, palm rejection,
   handedness, export round-trip, file-format migration).
5. Promote to **closed beta** → **open beta** → **production** with a staged rollout
   (10% → 50% → 100%), watching crash-free rate (≥ 99.5%) and ANRs in Play Console.
6. Hotfixes: branch `release/x.y` from the tag only when `main` has moved on, fix, tag
   `x.y.(z+1)`, and cherry-pick the fix back to `main`.

Cadence target during beta: a release every 2 weeks.

## 5. Feature flags & configuration

- Local flags in code (`FeatureFlags` object) with a debug-menu override; flags default off in
  release until the feature is done.
- No remote config at first (keeps the app fully offline and private). Revisit if staged
  feature rollout becomes necessary.

## 6. Observability & privacy

- Crash reporting and any analytics are **opt-in** (first-launch prompt, changeable in
  settings), per NFR-08.
- Play Console vitals (ANR, crash rate, startup) used without extra SDKs.
- Performance baselines tracked by the nightly Macrobenchmark job.

## 7. Developer setup

1. Install Android Studio (latest stable) and JDK 21.
2. `git clone` → open the project → Gradle sync.
3. `./gradlew spotlessApply detekt lintDebug test koverVerify` before pushing (see CONTRIBUTING.md).
4. Run on a pen tablet or a tablet emulator (pen input can be emulated with mouse, but pen
   features must be checked on hardware).
5. A **pen test kit** in the debug menu shows live pressure, tilt, hover distance, tool type,
   event rate and measured latency.

## 8. Project management

- **GitHub Issues** for work items with labels (`area:editor`, `area:input`, `type:bug`, …)
  and requirement IDs in titles (e.g. `[VEC-05] Shape recognition`).
- **GitHub Projects** board per milestone (M0–M3, v1.0) matching the roadmap in DESIGN §9.
- Definition of done: code reviewed, tests added, CI green, docs/ADR updated if behaviour or
  architecture changed, works in landscape + portrait and left + right-handed.

## 9. Open questions

1. Licence: proprietary or open source?
2. Crash reporting: Firebase Crashlytics (opt-in) is the default; prefer a non-Google option
   such as self-hosted Sentry?
3. Budget for Firebase Test Lab real-device runs and for physical pen tablets for the lab.
4. Who approves releases and holds access to the Play Console and upload key?
