# VectorFrames

A pen-first Android tablet app for vector graphics and UI wireframing.

## Docs

- [Product requirements](docs/REQUIREMENTS.md)
- [App design & architecture](docs/DESIGN.md)
- [Development plan: tech stack, CI/CD, versioning](docs/DEVELOPMENT.md)
- [Competitive reference: Figma Design features](docs/FIGMA_FEATURES.md)
- [Architecture decision records](docs/adr/)
- [Contributing](CONTRIBUTING.md)

## Project layout

| Module | What it holds |
|---|---|
| `app` | Application, navigation, dependency injection, versioning and signing |
| `feature:home` | Document browser |
| `feature:editor` | Editor screen: modifier strip, tool rail, canvas, side panel |
| `feature:export` | Export formats (pipelines in M3) |
| `core:geometry` | Pure Kotlin: vectors, transforms, Bézier curves, vector networks |
| `core:model` | Pure Kotlin: document model, commands, undo/redo |
| `core:io` | Pure Kotlin: `.vframes` file format and migrations |
| `core:data` | Document storage on the device |
| `core:input` | Pen/touch routing, modifiers, palm rejection |
| `core:render` | Canvas renderer and canvas view |
| `core:ui` | Theme, colors, handedness |
| `library:wireframe` | Built-in wireframe kit |
| `build-logic` | Gradle convention plugins and module dependency rules |

## Build

Requires JDK 21 and the Android SDK (Android Studio, latest stable).

```bash
./gradlew :app:assembleDebug                                # debug APK
./gradlew spotlessCheck detekt lintDebug test koverVerify   # what CI runs on every PR
```

Version: see [version.txt](version.txt). Releases are cut by release-please; see
[docs/DEVELOPMENT.md §3–4](docs/DEVELOPMENT.md).
