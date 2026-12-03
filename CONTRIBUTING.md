# Contributing to VectorFrames

Read [docs/DEVELOPMENT.md](docs/DEVELOPMENT.md) first. In short:

## Setup

1. Android Studio (latest stable) and JDK 21.
2. Open the project and let Gradle sync.
3. Run on a pen tablet or a tablet emulator. Pen features must be checked on real hardware
   before release.

## Before you push

```bash
./gradlew spotlessApply                 # format
./gradlew detekt lintDebug test         # static analysis, lint, unit + screenshot tests
./gradlew koverVerify                   # ≥ 80% coverage on core:geometry, core:model, core:io
```

## Branches and commits

- Branch from `main`: `feat/…`, `fix/…`, `chore/…`. Keep branches short-lived; hide unfinished
  work behind a feature flag.
- Use [Conventional Commits](https://www.conventionalcommits.org/) for PR titles
  (`feat: shape recognition for pencil strokes`). PRs are squash-merged, so the PR title becomes
  the commit message and drives the changelog and version bump.
- Put requirement IDs from [docs/REQUIREMENTS.md](docs/REQUIREMENTS.md) in the PR description.

## Module rules

The build fails if these are broken:

- `feature:*` modules never depend on other `feature:*` modules.
- `core:geometry` depends on no other project module; `core:model` only on `core:geometry`.
- `core:*` and `library:*` never depend on `feature:*` or `app`.

## Decisions

Significant technical decisions get a short ADR in [docs/adr/](docs/adr/) (copy
`0000-template.md`).

## Screenshot tests

Screenshot tests use Roborazzi on the JVM. To record new reference images:

```bash
./gradlew recordRoborazziDebug
```

Commit the images under the module's `src/test/screenshots/`. Compare against them locally with
`./gradlew verifyRoborazziDebug`; CI will run that check once the first reference images are
committed (they must be recorded on a machine with the Android SDK).
