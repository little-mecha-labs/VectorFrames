# VectorFrames — Product Requirements

Status: Draft v0.1 · Platform: Android (phones + tablets, stylus-first on tablets)

## 1. Vision

VectorFrames is a touch- and stylus-first Android app for **vector illustration** and
**UI wireframing** in one document. A designer should be able to sketch a screen flow on a
tablet on the train, refine icons in the same file, and hand off SVG/PDF/PNG to a developer
or desktop tool.

### 1.1 Target users

| Persona | Needs |
|---|---|
| **UI/UX designer on the go** | Quick low/mid-fidelity wireframes, device frames, reusable components, linking screens into a clickable flow. |
| **Illustrator / icon designer** | Precise pen tool, boolean ops, gradients, pixel-perfect export to SVG. |
| **Developer / PM** | Sketch an idea fast, share a PNG/PDF or a clickable prototype link. |

### 1.2 Non-goals (v1)

- Real-time multi-user collaboration (planned post-v1; the data model must not block it).
- Raster painting (brushes, pixel layers). Images can be placed, not painted on.
- Code generation (Compose/XML) — candidate for v2.
- Opening or writing proprietary formats of other design tools.

## 2. Priorities

- **P0 / MVP** — needed for the first public beta.
- **P1 / v1.0** — needed for the 1.0 release.
- **P2 / Later** — roadmap.

## 3. Functional requirements

### 3.1 Documents & file management

| ID | Requirement | Pri |
|---|---|---|
| DOC-01 | Home screen lists documents as a grid of thumbnails, with sort (recent, name) and search. | P0 |
| DOC-02 | Create a document from a blank canvas or a preset (phone, tablet, web, A4, icon 24×24, custom). | P0 |
| DOC-03 | A document holds multiple **pages**; a page holds an infinite canvas with any number of **artboards/frames**. | P0 |
| DOC-04 | Autosave continuously; no explicit "save" required. Survive process death without data loss. | P0 |
| DOC-05 | Rename, duplicate, delete (with trash + 30-day restore), and folders. | P1 |
| DOC-06 | Version history: named snapshots + automatic snapshots, restore any. | P1 |
| DOC-07 | Open/save through Android Storage Access Framework (Drive, local, etc.). | P1 |
| DOC-08 | Templates gallery (wireframe kits, icon grids, social post sizes). | P1 |

### 3.2 Canvas & navigation

| ID | Requirement | Pri |
|---|---|---|
| CAN-01 | Infinite canvas with pinch-zoom (1%–6400%), two-finger pan, and smooth 60 fps (120 fps where supported). | P0 |
| CAN-02 | Zoom to fit, zoom to selection, zoom 100%; double-tap with two fingers resets. | P0 |
| CAN-03 | Pixel grid at high zoom; configurable layout grid (columns/rows/baseline) per frame. | P1 |
| CAN-04 | Rulers and draggable guides. | P1 |
| CAN-05 | Smart guides: snap to edges, centers, equal spacing; show distance labels. | P0 |
| CAN-06 | Snap to grid / pixel / points / guides, each toggleable. | P0 |
| CAN-07 | Mini-map / navigator for large canvases. | P2 |
| CAN-08 | Outline (wireframe) view mode that hides fills/strokes. | P1 |

### 3.3 Drawing tools (vector)

| ID | Requirement | Pri |
|---|---|---|
| VEC-01 | Shapes: rectangle (per-corner radius), ellipse, line, arrow, polygon, star. | P0 |
| VEC-02 | Pen tool: click for corner points, drag for Bézier handles, close path, continue path. | P0 |
| VEC-03 | Node editing: select/move nodes, convert smooth↔corner, add/delete nodes, break/join paths. | P0 |
| VEC-04 | Pencil/freehand tool with adjustable smoothing; converts stroke to Bézier path. | P0 |
| VEC-05 | Shape recognition (optional): freehand rough rectangle/circle/line → clean shape. | P1 |
| VEC-06 | Boolean operations: union, subtract, intersect, exclude; flatten. | P1 |
| VEC-07 | Outline stroke, offset path, simplify path, reverse direction. | P1 |
| VEC-08 | Text tool: point and area text, font family/weight/size, line height, letter spacing, alignment, convert to outlines. | P0 |
| VEC-09 | Pressure-sensitive variable-width strokes (stylus). | P2 |
| VEC-10 | Knife / scissors tool to cut paths. | P2 |

### 3.4 Styling

| ID | Requirement | Pri |
|---|---|---|
| STY-01 | Fill: solid, linear gradient, radial gradient, image; multiple fills per layer. | P0 (solid, linear) / P1 (rest) |
| STY-02 | Stroke: color, width, alignment (inside/center/outside), caps, joins, dash pattern. | P0 |
| STY-03 | Opacity per layer and per fill; blend modes. | P0 / P1 |
| STY-04 | Effects: drop shadow, inner shadow, layer blur. | P1 |
| STY-05 | Color picker: HSB wheel, hex input, eyedropper, document colors, saved swatches. | P0 |
| STY-06 | Shared styles (color, text, effect) that update everywhere when edited. | P1 |
| STY-07 | Design tokens/variables (colors, numbers) with light/dark modes. | P2 |

### 3.5 Objects, layers & organization

| ID | Requirement | Pri |
|---|---|---|
| OBJ-01 | Select by tap, marquee (lasso on stylus), multi-select by tap with modifier/second finger. | P0 |
| OBJ-02 | Transform: move, resize, rotate, flip, with handles and numeric input (X, Y, W, H, rotation). | P0 |
| OBJ-03 | Lock aspect ratio, lock/hide layers. | P0 |
| OBJ-04 | Group / ungroup; enter group with double-tap. | P0 |
| OBJ-05 | Layers panel: tree view, drag to reorder/reparent, rename, visibility, lock. | P0 |
| OBJ-06 | Align (left/center/right/top/middle/bottom) and distribute; tidy up. | P0 |
| OBJ-07 | Masks (clip by shape). | P1 |
| OBJ-08 | Copy/paste, duplicate, paste in place, copy/paste style. | P0 |
| OBJ-09 | Undo/redo unlimited within session, persisted at least 100 steps; two-finger tap = undo, three-finger tap = redo. | P0 |

### 3.6 Wireframing

| ID | Requirement | Pri |
|---|---|---|
| WF-01 | Frames with device presets (common phone/tablet/desktop sizes) and optional device chrome (status bar, nav bar). | P0 |
| WF-02 | Built-in wireframe component library: button, text field, checkbox, radio, switch, slider, app bar, tab bar, bottom nav, list item, card, image placeholder, icon placeholder, avatar, modal, keyboard. | P0 |
| WF-03 | Lo-fi "sketchy" render style toggle for the whole document (hand-drawn look). | P1 |
| WF-04 | **Components**: make any selection a reusable component; instances update when main component changes; per-instance overrides (text, color, visibility). | P1 |
| WF-05 | Component variants (e.g. Button: primary/secondary × enabled/disabled). | P2 |
| WF-06 | **Auto layout** (stack) frames: horizontal/vertical, gap, padding, alignment, hug/fill/fixed sizing. | P1 |
| WF-07 | Constraints for resizing (left/right/center/scale) inside frames. | P1 |
| WF-08 | Lorem ipsum / placeholder data fill for text and images. | P1 |
| WF-09 | Icon library (open-licence set, e.g. Material Symbols) searchable and insertable as vectors. | P0 |
| WF-10 | Sticky notes and annotation callouts for comments on wireframes. | P1 |

### 3.7 Prototyping & flows

| ID | Requirement | Pri |
|---|---|---|
| PRO-01 | Link any layer to a target frame (on tap → navigate). | P1 |
| PRO-02 | Transitions: instant, dissolve, slide, push. | P1 |
| PRO-03 | Present mode: full-screen clickable prototype on device. | P1 |
| PRO-04 | Flow view: auto-drawn arrows between linked frames. | P1 |
| PRO-05 | Share prototype as a web link. | P2 |

### 3.8 Import & export

| ID | Requirement | Pri |
|---|---|---|
| IO-01 | Export selection/frame/page to **PNG** (0.5×–4×, transparent bg option), **JPG**, **WebP**. | P0 |
| IO-02 | Export to **SVG** (clean, editable, with IDs from layer names). | P0 |
| IO-03 | Export to **PDF** (single or multi-page). | P0 |
| IO-04 | Export to **Android VectorDrawable XML**. | P1 |
| IO-05 | Import SVG as editable vectors. | P0 |
| IO-06 | Import images (PNG/JPG/WebP/HEIC) from gallery, camera, files. | P0 |
| IO-07 | Import PDF pages as vectors. | P2 |
| IO-08 | Native file format `.vframes` (open, documented, zip of JSON + assets). | P0 |
| IO-09 | Share sheet integration; export presets per layer (multi-size batch export). | P1 |
| IO-10 | Paste SVG text from clipboard → vectors; copy selection as SVG. | P1 |

### 3.9 Input & device support

| ID | Requirement | Pri |
|---|---|---|
| INP-01 | Full touch-only workflow on phones (no stylus required). | P0 |
| INP-02 | Stylus: palm rejection, pressure/tilt, hover preview (where supported), stylus button mapping (e.g. hold = eraser/hand). | P0 (palm, basic) / P1 (rest) |
| INP-03 | Low-latency inking using Android front-buffered rendering / motion prediction. | P1 |
| INP-04 | Hardware keyboard shortcuts (V, P, R, O, T, Ctrl+Z, Ctrl+G, etc.) and mouse/trackpad (scroll-zoom, right-click menu). | P1 |
| INP-05 | Tablets, foldables, ChromeOS, DeX: adaptive layout, resizable windows, multi-window drag-and-drop of images/SVG. | P1 |
| INP-06 | Gesture shortcuts configurable in settings. | P2 |

### 3.10 Account, sync & monetization

| ID | Requirement | Pri |
|---|---|---|
| ACC-01 | Fully usable offline with no account. | P0 |
| ACC-02 | Optional account + cloud sync across devices. | P2 |
| ACC-03 | Freemium: free tier (limited documents or export formats TBD) + one-time "Pro" unlock or subscription via Google Play Billing. | P1 (decision open) |

## 4. Non-functional requirements

| ID | Requirement |
|---|---|
| NFR-01 **Performance** | 60 fps pan/zoom with 5,000 objects on a mid-range device (e.g. 2023 mid-tier SoC, 6 GB RAM). Tool response (touch → ink) < 20 ms with stylus prediction. Cold start < 1.5 s to home screen. |
| NFR-02 **Scale** | Documents up to 50,000 objects and 200 MB of embedded images without crashing; degrade gracefully (simplified rendering while moving). |
| NFR-03 **Reliability** | No data loss on crash, low-memory kill, or battery death. Crash-free sessions ≥ 99.5%. |
| NFR-04 **Precision** | Geometry stored in double precision; export coordinates round-trip SVG → import → SVG without drift beyond 0.01 px. |
| NFR-05 **Compatibility** | minSdk 26 (Android 8.0), target latest SDK. Phones ≥ 5", tablets, foldables, ChromeOS. |
| NFR-06 **Accessibility** | TalkBack labels on all UI; minimum 48 dp touch targets; dynamic font scale in UI chrome; high-contrast theme; layers panel navigable by screen reader. |
| NFR-07 **Localization** | All strings externalized; RTL layout support (Arabic first non-English locale) for UI and right-to-left text in the text tool. |
| NFR-08 **Privacy** | No analytics without consent; documents stay on device unless the user exports or enables sync. |
| NFR-09 **Battery** | No continuous redraw when idle; render on demand. |
| NFR-10 **App size** | Install size < 40 MB (fonts and icon packs downloaded on demand). |
| NFR-11 **Openness** | `.vframes` format versioned and documented; forward migrations for every format change. |
| NFR-12 **Testability** | Document model and geometry core are pure Kotlin with ≥ 80% unit test coverage; golden-image rendering tests for the renderer. |

## 5. MVP scope (summary)

The MVP is everything marked **P0**:

1. Home + document management with autosave
2. Infinite canvas, frames, pages, snapping & smart guides
3. Shapes, pen, pencil, node editing, text
4. Solid/linear-gradient fills, strokes, opacity, color picker
5. Select/transform/group/align, layers panel, undo/redo
6. Device frame presets, built-in wireframe kit, icon library
7. Export PNG/JPG/SVG/PDF, import SVG and images, native `.vframes` format
8. Touch-only on phones, stylus basics on tablets

## 6. Success metrics

- Time to first exported wireframe for a new user < 5 minutes.
- D7 retention ≥ 25% for beta users.
- ≥ 40% of active users export at least once per week.
- SVG export opens correctly in major browsers and desktop vector tools with no visual diff in golden tests.

## 7. Open questions

1. Monetization model: one-time Pro unlock vs. subscription vs. fully free/open source?
2. Is the app phone-first or tablet-first for the MVP? (Affects UI layout priority.)
3. Cloud sync & collaboration: in scope for v1.x, or v2?
4. Code export (Jetpack Compose / Flutter / HTML) — wanted, and how early?
5. Brand/visual identity for the app itself.
