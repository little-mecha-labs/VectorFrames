# VectorFrames — App Design

Status: Draft v0.1 · Companion to [REQUIREMENTS.md](REQUIREMENTS.md)

## 1. Design principles

1. **Canvas first.** The UI chrome stays out of the way; the canvas always fills the screen.
   Panels slide over it and collapse when you start drawing.
2. **One hand + one stylus.** Every tool works with touch alone; the stylus adds precision,
   it is never required.
3. **Precision on demand.** Rough gestures are fine, but every value can be typed in.
4. **Nothing is lost.** Autosave, unlimited undo, version history.
5. **Open output.** SVG/PDF/PNG that work everywhere; an open native format.

## 2. Information architecture

```
App
├── Home (document browser)
│   ├── Recent / All / Folders / Trash
│   ├── New document sheet (presets + templates)
│   └── Settings
└── Editor (one document)
    ├── Pages
    │   └── Canvas (infinite)
    │       └── Frames / artboards → layers
    ├── Tools (left rail / bottom bar)
    ├── Inspector (properties of selection)
    ├── Layers panel
    ├── Assets panel (components, wireframe kit, icons, colors, text styles)
    ├── Prototype mode (links, transitions)
    ├── Present mode (play prototype)
    └── Export sheet
```

## 3. Screens & layout

### 3.1 Home

- Top app bar: app name, search, sort, settings.
- Grid of document cards (thumbnail of first frame, name, edited time).
- FAB **+ New** opens a bottom sheet: *Blank · Phone · Tablet · Web · A4 · Icon · Custom* and a
  row of templates.
- Long-press a card → rename, duplicate, move to folder, export, delete.

### 3.2 Editor — tablet / landscape (expanded width ≥ 840 dp)

```
┌──────────────────────────────────────────────────────────────────┐
│ ←  Doc name ▾  Page 1 ▾        ↶ ↷      ▷ Present   ⤓ Export   ⋮ │  top bar
├────┬─────────────────────────────────────────────────┬───────────┤
│ ⬚  │                                                 │ Inspector │
│ ✎  │                                                 │ ───────── │
│ ◯  │                   CANVAS                        │ X  Y  W  H│
│ ▭  │                                                 │ Rotation  │
│ T  │          ┌───────────┐   ┌───────────┐          │ Fill      │
│ ⌗  │          │  Frame 1  │──▶│  Frame 2  │          │ Stroke    │
│ ◰  │          └───────────┘   └───────────┘          │ Effects   │
│ ✋ │                                                 │ Export    │
├────┤                                                 ├───────────┤
│ ☰  │                                       [ 100% ]  │ Layers    │
└────┴─────────────────────────────────────────────────┴───────────┘
 tool rail                                              side panel (tabs: Design / Layers / Assets / Prototype)
```

### 3.3 Editor — phone / portrait (compact width < 600 dp)

```
┌──────────────────────────┐
│ ←  Doc ▾      ↶ ↷   ⋮    │
│                          │
│                          │
│         CANVAS           │
│                          │
│                          │
│ ┌──────────────────────┐ │ ← contextual action bar (appears on selection):
│ │ Fill Stroke Align ⋯  │ │   quick edits without opening the inspector
│ └──────────────────────┘ │
├──────────────────────────┤
│ ⬚  ✎  ◯  T  ⌗  ＋  ☰    │ ← bottom tool bar; ＋ = assets, ☰ = layers
└──────────────────────────┘
```

- Inspector and Layers open as **bottom sheets** (peek → half → full).
- Long-press a tool to show its family (e.g. ▭ → rectangle/ellipse/polygon/star/line/arrow).

### 3.4 Foldables / medium width (600–840 dp)

Tool rail on the left, inspector as a collapsible right panel that overlays the canvas.
On fold posture (tabletop), canvas on the top half, inspector on the bottom half.

## 4. Tools

| Tool | Icon | Key | Behaviour |
|---|---|---|---|
| Select | ⬚ | V | Tap selects; drag empty space = marquee; double-tap enters group / edits path or text. |
| Direct select / Node | ◇ | A | Edit path nodes and handles. |
| Frame | ⌗ | F | Draw a frame or pick a device preset from the inspector. |
| Shape family | ▭ | R / O / L | Rectangle, ellipse, line, arrow, polygon, star. |
| Pen | ✒ | P | Bézier path creation. |
| Pencil | ✎ | Shift+P | Freehand with smoothing and optional shape recognition. |
| Text | T | T | Tap = point text; drag = text box. |
| Image | 🖼 | — | Place from gallery/camera/files. |
| Hand | ✋ | Space / H | Pan (also always available with two fingers). |
| Comment / Note | 🗨 | C | Sticky notes and callouts. |

### 4.1 Gestures

| Gesture | Action |
|---|---|
| Two-finger pinch / drag | Zoom / pan (any tool). |
| Two-finger tap | Undo. |
| Three-finger tap | Redo. |
| Long-press canvas | Context menu (paste, select all, etc.). |
| Long-press object + drag | Duplicate-drag. |
| Hold second finger while dragging | Constrain (Shift equivalent: 45° angles, keep aspect ratio). |
| Stylus side button hold | Temporary hand tool (configurable). |
| Stylus double-tap (supported pens) | Toggle last two tools. |

A small floating **modifier puck** (optional) provides Shift/Alt equivalents on touch devices.

## 5. Inspector (properties panel)

Sections shown depend on selection type:

- **Layout:** X, Y, W, H, rotation, corner radius, constraints, auto-layout settings (frames).
- **Appearance:** opacity, blend mode.
- **Fill:** list of fills (+ / −), each with type, color/gradient editor, opacity.
- **Stroke:** color, width, align, caps, joins, dashes.
- **Text:** font, weight, size, line height, letter spacing, alignment, decoration.
- **Effects:** shadows, blurs.
- **Component:** instance overrides, "go to main component", detach.
- **Export:** per-layer export presets.

Numeric fields support drag-to-scrub, math expressions (`120/3`, `+8`), and unit suffixes.

## 6. Visual design of the app UI

- Material 3 with a neutral, low-saturation theme so it never competes with the user's colors.
- Light and dark themes; canvas background color configurable per page.
- Selection color: one accent (e.g. electric blue) used only for selection, handles, guides.
- Component instances shown in purple, frames in neutral grey labels — consistent semantic colors.
- Icons: Material Symbols (outlined), 24 dp; tool rail 56 dp wide; all touch targets ≥ 48 dp.

## 7. Technical architecture

### 7.1 Stack (recommended)

| Concern | Choice | Why |
|---|---|---|
| Language | Kotlin | Native Android, coroutines, multiplatform option for the core later. |
| UI chrome | Jetpack Compose + Material 3 adaptive layouts | Modern, fast to build panels/sheets, window-size classes. |
| Canvas rendering | Custom `SurfaceView`/`View` using Android `Canvas` (hardware-accelerated Skia) | Full control over the draw loop, dirty regions, tiling; Compose `Canvas` is fine to start but a dedicated view gives finer control of invalidation. |
| Low-latency ink | `androidx.graphics:graphics-core` (front-buffered rendering) + `androidx.input` motion prediction | Stylus latency targets (INP-03). |
| Geometry | Pure Kotlin module: Bézier math, hit-testing, bounding boxes, boolean ops | Testable on the JVM, reusable. Boolean ops via a port of a proven clipper/path-ops algorithm, or Skia `Path.op` through Android `Path.op()` as a first pass. |
| Persistence | Room (SQLite) for the document index; document content as versioned JSON (kotlinx.serialization) inside the `.vframes` package | Simple, diffable, migratable. |
| Text layout | Android `StaticLayout` / `TextPaint` → outline via `Paint.getTextPath` for export | Native font shaping incl. Arabic/RTL. |
| SVG import | Own parser on top of `XmlPullParser` → document model | Need editable output, not just rendering. |
| PDF export | `android.graphics.pdf.PdfDocument` | Built in; vector output. |
| DI | Hilt (or Koin) | Standard. |
| Build | Gradle (Kotlin DSL), version catalog, modules below | |

### 7.2 Module layout

```
:app                 Android entry point, navigation, DI wiring
:feature:home        Document browser
:feature:editor      Editor screen, panels, tool UI
:feature:export      Export sheet and pipelines
:core:model          Document model, commands, serialization   (pure Kotlin)
:core:geometry       Paths, Bézier, transforms, hit-test, booleans (pure Kotlin)
:core:render         Renderer (model → Canvas), tile cache, thumbnails
:core:io             .vframes, SVG import/export, PDF, PNG, VectorDrawable
:core:data           Repositories, Room, autosave, version history
:core:ui             Design system: theme, shared composables, icons
:library:wireframe   Built-in wireframe kit & templates (as .vframes assets)
```

### 7.3 Pattern: unidirectional data flow + command pattern

```
 Input (touch/stylus/keys)
        │
        ▼
 Active Tool (state machine) ──emits──▶ Command (e.g. MoveNodes, SetFill)
                                            │
                                            ▼
                               DocumentStore.apply(command)
                                 │            │
                       undo stack ◀┘            └──▶ new immutable Document snapshot
                                                          │
                     ┌────────────────────────────────────┼─────────────────┐
                     ▼                                    ▼                 ▼
               Renderer (dirty rects)           Compose UI (inspector,   Autosave
                                                layers via StateFlow)    (debounced)
```

- **Document is immutable** (persistent data structures); each command produces a new
  snapshot and its inverse for undo. This makes undo trivial, autosave safe off the main
  thread, and future collaboration (CRDT/OT) feasible.
- **Tools are state machines** (Idle → Pressing → Dragging → Committing). During a drag the
  tool shows a *preview* overlay and only commits one command on release, so a drag is one
  undo step.

### 7.4 Document model (simplified)

```kotlin
data class Document(
    val id: DocId,
    val formatVersion: Int,
    val pages: List<Page>,
    val components: Map<NodeId, ComponentDef>,
    val styles: StyleLibrary,          // shared colors, text styles, effects
    val assets: Map<AssetId, AssetRef> // embedded images, fonts
)

data class Page(val id: PageId, val name: String, val background: Color, val children: List<NodeId>)

sealed interface Node {
    val id: NodeId
    val name: String
    val transform: Affine        // 2D affine matrix, double precision
    val visible: Boolean
    val locked: Boolean
    val opacity: Float
    val blendMode: BlendMode
}

data class FrameNode(/*…*/ val size: Size, val clipContent: Boolean, val layout: AutoLayout?,
                     val fills: List<Paint>, val children: List<NodeId>, val prototype: List<Link>) : Node
data class GroupNode(/*…*/ val children: List<NodeId>) : Node
data class PathNode(/*…*/ val path: VectorPath, val fills: List<Paint>, val stroke: Stroke?) : Node
data class ShapeNode(/*…*/ val shape: ShapeSpec /* rect, ellipse, polygon, star */, …) : Node
data class TextNode(/*…*/ val content: RichText, val box: TextBox) : Node
data class ImageNode(/*…*/ val asset: AssetId, val fit: ImageFit) : Node
data class InstanceNode(/*…*/ val componentId: NodeId, val overrides: Map<NodePath, Override>) : Node
```

Nodes are stored in a flat `Map<NodeId, Node>` with parent/child IDs, which keeps
lookups O(1) and makes reparenting cheap.

### 7.5 Rendering

- **Scene graph → display list**: each node caches its `android.graphics.Path` and paints;
  invalidated only when that node changes.
- **Spatial index** (R-tree / quadtree) for culling off-screen nodes and fast hit-testing.
- **Tiled cache** of rendered content at the current zoom level; during pan/zoom gestures we
  scale cached tiles, then re-render sharp tiles when the gesture ends.
- **Overlay layer** for selection handles, guides, and tool previews, drawn on top without
  re-rendering content.
- Render on demand only (no continuous loop) to save battery.

### 7.6 File format `.vframes`

A zip package:

```
document.json       # versioned model (formatVersion)
assets/             # images, embedded fonts (content-hashed names)
thumbnails/         # page/frame previews for the home screen
history/            # optional snapshots for version history
```

Each format change ships a migration `vN → vN+1`; old files always open.

### 7.7 Autosave & crash safety

- Changes are debounced (≈1 s) and written off the main thread to a temp file, then atomically
  renamed. An append-only command journal covers the gap between saves so a crash loses at most
  the in-flight gesture.

## 8. Testing strategy (summary)

- **Unit:** geometry (Bézier, booleans, hit-test), commands + inverses (apply then undo = identity),
  serialization round-trip, SVG import/export round-trip.
- **Golden images:** render reference documents and compare pixels against stored PNGs.
- **UI:** Compose UI tests for panels; instrumented tests for tool gestures on emulator.
- **Performance:** Macrobenchmark for startup and pan/zoom frame timing on a 5,000-node document.

## 9. Roadmap

| Phase | Scope |
|---|---|
| **M0 — Foundations** (weeks 1–3) | Project setup, modules, document model, commands/undo, basic renderer, pan/zoom canvas. |
| **M1 — Draw** (weeks 4–8) | Select/transform, shapes, pen, node editing, pencil, text, fills/strokes, color picker, layers panel. |
| **M2 — Wireframe** (weeks 9–12) | Frames + device presets, snapping/smart guides, wireframe kit, icon library, align/distribute. |
| **M3 — Ship MVP** (weeks 13–16) | Home screen, autosave, `.vframes`, PNG/SVG/PDF export, SVG/image import, polish, beta on Play Store. |
| **v1.0** | Components & instances, auto layout, constraints, booleans, effects, prototyping & present mode, version history, keyboard/mouse, VectorDrawable export, monetization. |
| **v2** | Variants, design tokens, cloud sync, collaboration, code export, shareable prototype links. |
