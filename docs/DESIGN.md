# VectorFrames — App Design

Status: Draft v0.2 · Target: Android tablets with an active pen · Companion to [REQUIREMENTS.md](REQUIREMENTS.md)

## 1. Design principles

Target: **Android tablets with an active pen.** Every layout, hit target and gesture is designed
for a tablet held or laid flat, a pen in the dominant hand and the other hand free.

1. **Pen draws, fingers steer.** The pen creates, selects and edits. Fingers pan, zoom and
   rotate the canvas and act as modifier keys. A finger never moves or creates content unless
   the user enables finger drawing.
2. **Canvas first.** The canvas fills the screen. Panels sit on the edges, never where you are
   drawing, and collapse when you start a stroke.
3. **Palm-safe.** The pen hand rests on the screen. Nothing important lives where that palm
   lands; left-handed mode mirrors the whole layout.
4. **Hover is information.** On pens that hover, the cursor shows what will happen before the
   tip touches: the active tool, the node or layer under the tip, the snap target.
5. **Precision on demand.** Rough strokes are fine (shape recognition, sketch-to-wireframe),
   but a loupe, snapping and numeric fields give exact results.
6. **Nothing is lost.** Autosave, unlimited undo, version history.
7. **Open output.** SVG/PDF/PNG that work everywhere; an open native format.

## 2. Information architecture

```
App
├── Home (document browser)
│   ├── Recent / All / Folders / Trash
│   ├── New document sheet (presets + templates)
│   └── Settings (incl. handedness, pen buttons, pressure curve, gestures)
└── Editor (one document)
    ├── Pages
    │   └── Canvas (infinite)
    │       └── Frames / artboards → layers
    ├── Tool rail (dominant-hand side) + radial tool menu (pen barrel button)
    ├── Modifier strip (off-hand side): Shift, Alt, undo, redo, 2 custom
    ├── Inspector (properties of selection)
    ├── Layers panel
    ├── Assets panel (components, wireframe kit, icons, colors, text styles)
    ├── Markup layer (review ink)
    ├── Prototype mode (links, transitions)
    ├── Present mode (play prototype)
    └── Export sheet
```

## 3. Screens & layout

All layouts below are shown for **right-handed** mode. Left-handed mode mirrors them
horizontally.

### 3.1 Home

- Top app bar: app name, search (type or handwrite), sort, settings.
- Grid of large document cards (3–5 columns depending on width): thumbnail, name, edited time.
- **+ New** button opens a sheet: *Blank · Phone · Tablet · Web · A4 · Icon · Custom* and a row
  of templates.
- Pen long-press or barrel-button tap on a card → rename, duplicate, move to folder, export, delete.
- First launch: short pen setup — choose handedness, try palm rejection, test pressure, choose
  what the barrel button does.

### 3.2 Editor — tablet landscape (primary layout)

```
┌────────────────────────────────────────────────────────────────────────────┐
│ ←  Doc name ▾  Page 1 ▾             ↶ ↷        ▷ Present   ⤓ Export   ⋮    │ top bar
├────┬───────────────────────────────────────────────────────┬───┬───────────┤
│ ⇧  │                                                       │ ⬚ │ Inspector │
│    │                                                       │ ◇ │ ───────── │
│ ⌥  │                                                       │ ⌗ │ X  Y  W  H│
│    │                        CANVAS                         │ ▭ │ Rotation  │
│ ↶  │                                                       │ ✒ │ Fill      │
│ ↷  │        ┌───────────┐       ┌───────────┐              │ ✎ │ Stroke    │
│    │        │  Frame 1  │──────▶│  Frame 2  │              │ T │ Effects   │
│ ★1 │        └───────────┘       └───────────┘              │ ⌫ │ Export    │
│ ★2 │                                                       │ … │ ───────── │
│    │                                          [ 100% ⟳0° ] │   │ Layers ▾  │
└────┴───────────────────────────────────────────────────────┴───┴───────────┘
 modifier strip (off hand, thumb)                  tool rail (pen)   side panel
```

- **Modifier strip** (left edge, ~64 dp, vertically centred for the thumb): Shift (constrain),
  Alt (duplicate / from center), undo, redo, and two assignable buttons (★). Shift and Alt
  *latch*: tap to turn on, tap again to turn off (one hand stays free while the pen drags).
  Holding a finger on the canvas gives the same modifiers temporarily (§4.1).
- **Tool rail** sits next to the side panel on the pen side, so tool switching and property
  editing are short pen movements. The pen hand's palm lands on the canvas, not on the rail,
  because the rail is at the far edge.
- **Side panel** tabs: Design / Layers / Assets / Prototype. Collapsible to an icon strip.
  While the pen is touching the canvas, the panel fades to 40% so it never hides the stroke
  it overlaps.

### 3.3 Editor — tablet portrait

```
┌──────────────────────────────────────────┐
│ ←  Doc ▾  Page ▾      ↶ ↷   ▷   ⤓   ⋮    │
├────┬────────────────────────────────┬────┤
│ ⇧  │                                │ ⬚  │
│ ⌥  │                                │ ◇  │
│ ↶  │            CANVAS              │ ▭  │
│ ↷  │                                │ ✒  │
│ ★1 │                                │ ✎  │
│ ★2 │                                │ T  │
│    │                                │ …  │
├────┴────────────────────────────────┴────┤
│ Inspector (bottom panel, drag to resize: │
│ peek → half; Design / Layers / Assets)   │
└──────────────────────────────────────────┘
```

- Same modifier strip and tool rail; the inspector moves to a resizable **bottom panel** so the
  canvas keeps full width.
- A **contextual bar** floats near (but never under) the selection with the most common edits:
  fill, stroke, align, component, more.

### 3.4 Split screen, free-form windows and foldables

- Below ~600 dp wide (e.g. half of a split screen) the tool rail and modifier strip shrink to
  icons only and the inspector becomes the bottom panel.
- Unfolded foldables use the portrait or landscape tablet layout; in tabletop posture the
  canvas is on the top half and the inspector on the bottom half.
- External display / desktop mode: landscape layout with keyboard and mouse affordances.

### 3.5 Phones (fallback only)

Phones get a basic layout (canvas + bottom toolbar + bottom sheets) for viewing, presenting
and light edits. It is not a design target and is not optimized (INP-15).

### 3.6 Pen-specific UI elements

| Element | Behaviour |
|---|---|
| **Radial tool menu** | Barrel-button click opens a ring of 8 tools/actions centred on the pen tip; flick toward one to choose. Contents are configurable. |
| **Hover cursor** | Shows the active tool's glyph next to the tip, highlights the layer/node/edge that a touch would hit, and previews the pen tool's next segment and snap target. |
| **Loupe** | When dragging a node, handle or color-picker eyedropper, a 3× magnifier appears offset above-left (above-right for left-handed) of the tip, so the hand doesn't cover it. |
| **Pressure preview** | In pencil/brush settings, a live stroke shows the current pressure curve. |
| **Handwriting fields** | Text layers, inspector number fields, layer names and search accept pen handwriting (Android 14+); write `120/3` in a number field and it evaluates. |
| **Markup layer** | Toggle on the top bar; switches the pen to review ink that floats above designs and can be hidden or exported. |

## 4. Tools

The tool rail holds the tools; the radial menu and pen buttons make switching fast without
travelling to the rail.

| Tool | Icon | Key | Pen behaviour |
|---|---|---|---|
| Select | ⬚ | V | Pen tap selects; pen drag on empty space = marquee; draw a loop = lasso; double-tap enters group / edits path or text. |
| Direct select / Node | ◇ | A | Edit nodes and handles with the loupe; hover highlights the node a tap will grab. |
| Frame | ⌗ | F | Pen drag draws a frame; or pick a device preset in the inspector. |
| Shape family | ▭ | R / O / L | Pen drag draws the shape; with Shift held (thumb or finger) it's constrained. Rectangle, ellipse, line, arrow, polygon, star. |
| Pen (Bézier) | ✒ | P | Tap = corner point, drag = smooth point; hover previews the next segment; tap the first node to close. |
| Pencil | ✎ | Shift+P | Freehand with smoothing and pressure; hold at the end of a stroke to snap to a clean shape. |
| Sketch | ✍ | K | Draw rough wireframe marks that turn into wireframe components (WF-18). |
| Text | T | T | Pen tap = point text; drag = text box; write with the pen directly into the box. |
| Eraser | ⌫ | E | Also the pen's eraser end: crossing an object deletes it; with Alt, cuts path segments instead. |
| Image | 🖼 | — | Place from gallery/camera/files, or drag in from another app in split screen. |
| Markup | 🖊 | M | Review ink on the markup layer. |
| Comment / Note | 🗨 | C | Sticky notes and callouts (type or handwrite). |

There is no Hand tool on the rail: panning is always two fingers (or Space on a keyboard).

### 4.1 Input mapping

**Pen**

| Input | Action |
|---|---|
| Tip | Uses the active tool. |
| Hover | Cursor, hit/snap preview, tooltips. |
| Barrel button click | Open the radial tool menu at the tip. |
| Barrel button hold + drag | Temporary direct-select (configurable: hand, eyedropper, select). |
| Eraser end / eraser mode | Eraser tool. |
| Pen double-tap / squeeze (supported pens) | Toggle the last two tools. |
| Scribble over objects | Delete them (with undo toast). |
| Hold at end of a stroke | Snap the stroke to a recognised shape. |

**Fingers** (never draw by default)

| Input | Action |
|---|---|
| Two-finger pinch / drag / twist | Zoom / pan / rotate the canvas. |
| Two-finger tap | Undo. |
| Three-finger tap | Redo. |
| One finger held on the canvas while using the pen | Shift (constrain angles and proportions; add to selection). |
| Two fingers held while using the pen | Alt (duplicate while dragging; draw from center). |
| Finger tap on the canvas | Nothing by default; optional: select (finger-only fallback). |

**Pen + finger together** is the main way to apply modifiers; the on-screen modifier strip does
the same for people who prefer buttons.

### 4.2 Palm rejection rules

1. Contacts the system marks as palm, or cancels, are ignored.
2. While the pen is hovering or touching, finger contacts in the region below and to the side
   of the pen (based on handedness) are ignored.
3. A large-area contact is treated as a palm even if not flagged.
4. Finger gestures need two or more contacts, so one stray palm contact never pans or draws.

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

Numeric fields support pen drag-to-scrub (hold Shift for fine steps),
handwritten or typed math expressions (`120/3`, `+8`), and unit suffixes. Rows are at least
48 dp tall so they also work for fingers.

## 6. Visual design of the app UI

- Material 3 with a neutral, low-saturation theme so it never competes with the user's colors.
- Light and dark themes; canvas background color configurable per page.
- Selection color: one accent (e.g. electric blue) used only for selection, handles, guides.
- Component instances shown in purple, frames in neutral grey labels — consistent semantic colors.
- Icons: Material Symbols (outlined), 24 dp; tool rail 56 dp wide; modifier strip 64 dp wide;
  all finger-reachable targets ≥ 48 dp. Canvas handles are drawn small (8 dp) for precision but
  have a larger pen hit area.
- Hover states on every control (pens that hover get desktop-like feedback).

## 7. Technical architecture

### 7.1 Stack (recommended)

| Concern | Choice | Why |
|---|---|---|
| Language | Kotlin | Native Android, coroutines, multiplatform option for the core later. |
| UI chrome | Jetpack Compose + Material 3 adaptive layouts | Modern, fast to build panels/sheets, window-size classes. |
| Canvas rendering | Custom `SurfaceView`/`View` using Android `Canvas` (hardware-accelerated Skia) | Full control over the draw loop, dirty regions, tiling; Compose `Canvas` is fine to start but a dedicated view gives finer control of invalidation. |
| Low-latency ink | `androidx.ink` (Jetpack Ink) for wet strokes, `androidx.graphics:graphics-core` front-buffered rendering, `androidx.input` motion prediction | Pen-to-pixel latency target (INP-03, NFR-01). |
| Pen input | `MotionEvent` tool types (stylus, eraser, finger, palm), historical samples, pressure/tilt/orientation axes, hover events, `requestUnbufferedDispatch` for the pen | Full-rate pen data and correct routing (INP-01..05). |
| Handwriting | Android stylus handwriting in Compose text fields (Android 14+) | Write into text and number fields (INP-11). |
| Sketch / shape recognition | On-device classifier over stroke geometry (start rule-based, ML later) | VEC-05, WF-18; works offline. |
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
:feature:editor      Editor screen, panels, tool UI, radial menu, modifier strip
:core:input          Pen/touch routing, palm rejection, gestures, prediction, ink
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
 Pen / touch / keys
        │
        ▼
 InputRouter (:core:input) — palm rejection, pen vs finger roles,
        │                   modifiers from fingers / strip, hover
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
- **InputRouter** sends pen events to the active tool, finger gestures to the viewport
  (pan/zoom/rotate) and held fingers to the modifier state. Hover events go to the tool for
  previews only.
- **Wet ink vs. dry ink**: while the pen is down, the stroke is drawn on a front-buffered
  overlay for minimum latency; on lift it is converted to a path, committed as one command,
  and drawn by the normal renderer.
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
- **Pen:** device lab of pen tablets (Galaxy Tab S series with S Pen, a USI 2.0 tablet, a
  ChromeOS tablet); high-speed camera tests for pen-to-pixel latency; scripted palm-rejection
  and handedness test cases; recorded pen sessions replayed in instrumented tests.

## 9. Roadmap

| Phase | Scope | Status (Dec 2026) |
|---|---|---|
| **M0 — Foundations** (weeks 1–3) | Project setup, modules, document model (with vector networks), commands/undo, basic renderer, finger pan/zoom/rotate canvas, pen/touch input router with palm rejection. | **Done** (benchmark module still to add) |
| **M1 — Draw** (weeks 4–8) | Low-latency ink, hover, radial menu, modifier strip, handedness; select/transform, shapes, Bézier pen, node editing with loupe, pencil, shape recognition, text, fills/strokes, color picker, layers panel. | **In progress**: done — hover highlight, modifier strip, handedness, select/move, rectangle/ellipse/frame, eraser, Bézier pen, point editing (without loupe), pencil with smoothing and hold-to-snap shape recognition. Next — text, inspector (fills/strokes, color picker), layers panel, radial menu, low-latency ink |
| **M2 — Wireframe** (weeks 9–12) | Frames + device presets, snapping/smart guides, wireframe kit, icon library, align/distribute. | — |
| **M3 — Ship MVP** (weeks 13–16) | Home screen, autosave, `.vframes`, PNG/SVG/PDF export, SVG/image import, polish, beta on Play Store. | — |
| **v1.0** | Components & instances, auto layout, constraints, booleans, effects, prototyping & present mode, version history, keyboard/mouse, VectorDrawable export, monetization. | — |
| **v2** | Variants, design tokens, cloud sync, collaboration, code export, shareable prototype links. | — |
