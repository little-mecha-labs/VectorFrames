# VectorFrames — Product Requirements

Status: Draft v0.2 · Platform: **Android tablets with an active pen** (S Pen, USI 2.0 and vendor pens). Phones are not a design target.

## 1. Vision

VectorFrames is a **pen-first Android tablet app** for **vector illustration** and
**UI wireframing** in one document. The pen draws, selects and edits; fingers move the canvas
and act as modifier keys. A designer should be able to sketch a screen flow by hand on a tablet
on the train, have it turn into clean wireframe components, refine icons in the same file with
pen precision, and hand off SVG/PDF/PNG to a developer or desktop tool.

Every screen, tool and interaction is designed for a tablet (≥ 8", sw600dp and up) held or
laid flat, with a pen in the dominant hand and the other hand free for touch.

### 1.1 Target users

| Persona | Needs |
|---|---|
| **UI/UX designer with a tablet and pen** | Sketch wireframes by hand and get clean components; device frames, reusable components, linking screens into a clickable flow. |
| **Illustrator / icon designer** | Pen-precise Bézier editing, pressure-sensitive strokes, boolean ops, gradients, pixel-perfect export to SVG. |
| **Developer / PM with a tablet** | Sketch an idea fast with the pen, mark up existing designs, share a PNG/PDF or a clickable prototype. |

### 1.2 Non-goals (v1)

- Real-time multi-user collaboration (planned post-v1; the data model must not block it).
- Raster painting (brushes, pixel layers). Images can be placed, not painted on.
- Code generation (Compose/XML) — candidate for v2.
- Opening or writing proprietary formats of other design tools.
- A phone-optimized UI. Phones get a basic fallback layout only (INP-15).
- Finger-only as the primary way of working. Every feature can be reached without a pen
  (INP-14), but layouts, hit targets and gestures are tuned for pen + off-hand touch.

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
| CAN-01 | Infinite canvas with finger pinch-zoom (1%–6400%) and two-finger pan, never triggered by the pen; smooth at the display's refresh rate (60–144 Hz tablets). | P0 |
| CAN-02 | Zoom to fit, zoom to selection, zoom 100%; double-tap with two fingers resets. | P0 |
| CAN-03 | Pixel grid at high zoom; configurable layout grid (columns/rows/baseline) per frame. | P1 |
| CAN-04 | Rulers and draggable guides. | P1 |
| CAN-05 | Smart guides: snap to edges, centers, equal spacing; show distance labels. | P0 |
| CAN-06 | Snap to grid / pixel / points / guides, each toggleable. | P0 |
| CAN-07 | Mini-map / navigator for large canvases. | P2 |
| CAN-08 | Outline (wireframe) view mode that hides fills/strokes. | P1 |
| CAN-09 | Spacing handles: drag items in an evenly spaced selection to reorder them; drag the gap handle to change all gaps at once. | P1 |
| CAN-10 | Sections: large labelled regions on the canvas to organize frames (e.g. "Onboarding flow"), movable as a unit. | P1 |
| CAN-11 | Command palette: search and run any action or tool by name (type or handwrite the query). | P1 |
| CAN-12 | Canvas rotation with two-finger twist (snaps back to 0° with a tap on the angle indicator), so the tablet can be angled while drawing. | P1 |

### 3.3 Drawing tools (vector)

| ID | Requirement | Pri |
|---|---|---|
| VEC-01 | Shapes: rectangle (per-corner radius), ellipse, line, arrow, polygon, star. | P0 |
| VEC-02 | Pen tool: click for corner points, drag for Bézier handles, close path, continue path. | P0 |
| VEC-03 | Node editing: select/move nodes, convert smooth↔corner, add/delete nodes, break/join paths. | P0 |
| VEC-04 | Pencil/freehand tool for the pen with adjustable smoothing and optional pressure → width; converts the stroke to a Bézier path. | P0 |
| VEC-05 | Shape recognition: draw a rough rectangle/ellipse/line/arrow/polygon with the pen and hold at the end of the stroke → clean editable shape. | P0 |
| VEC-06 | Boolean operations: union, subtract, intersect, exclude; flatten. | P1 |
| VEC-07 | Outline stroke, offset path, simplify path, reverse direction. | P1 |
| VEC-08 | Text tool: point and area text, font family/weight/size, line height, letter spacing, alignment, convert to outlines. | P0 |
| VEC-09 | Pressure- and tilt-sensitive variable-width strokes; width profile editable afterwards. | P1 |
| VEC-10 | Knife / scissors tool to cut paths. | P2 |
| VEC-11 | **Vector networks**: path model allows a node to connect to more than two segments. Model support is P0 (decided in M0); editing UI for branching paths is P1. | P0 / P1 |
| VEC-12 | Ellipse arcs: start/sweep angle and inner radius handles (pie, donut, ring segments). | P1 |
| VEC-13 | Corner smoothing (continuous "squircle" corners) on rectangles and path corners. | P1 |
| VEC-14 | Lasso selection of individual path points. | P1 |
| VEC-15 | Shape builder: drag across overlapping shapes to merge regions or remove them. | P2 |
| VEC-16 | Bend tool (drag a segment to curve it) and paint bucket (fill closed regions of a vector network). | P2 |
| VEC-17 | Brushes: stretch and scatter brushes applied to strokes, including textured brushes. | P2 |
| VEC-18 | Multi-edit: edit points of several selected paths at once. | P2 |
| VEC-19 | Text on a path. | P2 |

### 3.4 Styling

| ID | Requirement | Pri |
|---|---|---|
| STY-01 | Fill: solid, linear gradient, radial gradient, image; multiple fills per layer. | P0 (solid, linear) / P1 (rest) |
| STY-02 | Stroke: color, width, alignment (inside/center/outside), caps, joins, dash pattern. | P0 |
| STY-03 | Opacity per layer and per fill; blend modes. | P0 / P1 |
| STY-04 | Effects: drop shadow, inner shadow, layer blur. | P1 |
| STY-05 | Color picker: HSB wheel, hex input, eyedropper, document colors, saved swatches. | P0 |
| STY-06 | Shared styles (color, text, effect, layout grid) that update everywhere when edited. | P1 |
| STY-07 | Design tokens/variables (colors, numbers) with light/dark modes. | P2 |
| STY-08 | Angular (conic) and diamond gradients. | P1 |
| STY-09 | Multiple strokes per layer; per-side stroke widths on rectangles/frames. | P1 |
| STY-10 | Background blur (blur what is behind a layer). | P1 |
| STY-11 | Pattern fills (tile any layer as a fill). | P2 |
| STY-12 | Extra effects: progressive blur, noise, texture, glass. | P2 |
| STY-13 | Display P3 wide-gamut color, alongside sRGB, per document. | P2 |

### 3.5 Objects, layers & organization

| ID | Requirement | Pri |
|---|---|---|
| OBJ-01 | Select with the pen: tap, drag for marquee, circle-lasso; add to selection by pen-tapping while holding a finger on the canvas or the Shift modifier. | P0 |
| OBJ-02 | Transform: move, resize, rotate, flip, with handles and numeric input (X, Y, W, H, rotation). | P0 |
| OBJ-03 | Lock aspect ratio, lock/hide layers. | P0 |
| OBJ-04 | Group / ungroup; enter group with double-tap. | P0 |
| OBJ-05 | Layers panel: tree view, drag to reorder/reparent, rename, visibility, lock. | P0 |
| OBJ-06 | Align (left/center/right/top/middle/bottom) and distribute; tidy up. | P0 |
| OBJ-07 | Masks (clip by shape). | P1 |
| OBJ-08 | Copy/paste, duplicate, paste in place, copy/paste style. | P0 |
| OBJ-09 | Undo/redo unlimited within session, persisted at least 100 steps; two-finger tap = undo, three-finger tap = redo, plus off-hand undo/redo buttons. | P0 |
| OBJ-10 | Scale tool: resize a layer and scale its stroke widths, corner radii, effects and text proportionally. | P1 |
| OBJ-11 | Alpha and luminance masks (in addition to shape-outline masks in OBJ-07). | P1 |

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
| WF-11 | Auto layout extras: wrap to next line, min/max width and height, absolute-positioned children, automatic ("space between") gap, stroke included in layout, baseline alignment. | P1 |
| WF-12 | Component properties: boolean (show/hide), text, instance swap and variant properties, editable from the inspector on each instance. | P1 |
| WF-13 | Nested instances: expose nested components' properties on the parent instance; preferred values for instance swap. | P1 |
| WF-14 | Grid auto layout: rows/columns with cells spanning several tracks. | P2 |
| WF-15 | Responsive preview: resize a frame and see constraints/auto layout respond, with breakpoint presets. | P2 |
| WF-16 | Slots: designated areas inside a component that accept any content per instance. | P2 |
| WF-17 | Design lint: flag layers that don't use shared styles, components or variables, and suggest the matching one. | P2 |
| WF-18 | **Sketch to wireframe**: hand-drawn marks become wireframe components (box with an X → image placeholder, wavy lines → text, rounded box with text → button, circle → avatar), on-device and undoable. | P1 |
| WF-19 | Markup layer: freehand pen ink over any frame for review notes; toggle visibility, exclude from or include in exports. | P1 |

### 3.7 Prototyping & flows

| ID | Requirement | Pri |
|---|---|---|
| PRO-01 | Link any layer to a target frame (on tap → navigate). | P1 |
| PRO-02 | Transitions: instant, dissolve, slide, push. | P1 |
| PRO-03 | Present mode: full-screen clickable prototype on device. | P1 |
| PRO-04 | Flow view: auto-drawn arrows between linked frames. | P1 |
| PRO-05 | Share prototype as a web link. | P2 |
| PRO-06 | Overlays (open/close/swap, position, background dim) and "scroll to" actions. | P1 |
| PRO-07 | Scrolling frames (vertical/horizontal overflow) and fixed elements (e.g. sticky app bar) in present mode. | P1 |
| PRO-08 | Smart-animate transition: matching layers between frames animate position, size, color and opacity; easing curves incl. spring. | P1 |
| PRO-09 | More triggers: drag, while pressing, after delay, hover/mouse enter-leave (mouse/stylus hover), keyboard key. | P2 |
| PRO-10 | Interactive components: state changes (e.g. checkbox on/off) defined once in the component and working in every instance. | P2 |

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

### 3.9 Pen, touch & tablet input

The pen is the primary input. Fingers navigate and modify; they never create or move
content unless the user turns on finger drawing (INP-14).

| ID | Requirement | Pri |
|---|---|---|
| INP-01 | **Input roles**: pen draws, selects and edits; one finger on the canvas acts as a modifier (Shift by default); two fingers pan/zoom/rotate. Pen and fingers can be used at the same time. | P0 |
| INP-02 | **Palm rejection**: ignore palm contacts and cancelled touches, and ignore finger input under the pen hand while the pen is hovering or touching. | P0 |
| INP-03 | **Low-latency ink**: front-buffered rendering, unbuffered pen event dispatch, all historical samples used, and motion prediction; pen-to-pixel latency target in NFR-01. | P0 |
| INP-04 | **Hover** (where hardware supports it): show a tool cursor, highlight the node/layer/snap target under the pen, and preview the next pen-tool segment before touching; hover tooltips in the UI. | P0 |
| INP-05 | **Pen buttons**: barrel button press opens a radial tool menu at the pen tip; barrel button hold = temporary direct-select (configurable); eraser end (or eraser mode) deletes objects or cuts path segments it crosses. | P0 |
| INP-06 | **Off-hand controls**: a thumb-reachable modifier strip on the non-dominant edge with Shift, Alt (duplicate / from center), undo, redo and two user-assignable shortcuts. | P0 |
| INP-07 | **Handedness**: right- and left-handed modes mirror the tool rail, modifier strip and panels so the palm never rests on UI. | P0 |
| INP-08 | **Precision aids**: magnifier loupe when dragging nodes or handles; snapping radius tuned for the pen; numeric nudge arrows. | P0 |
| INP-09 | **Pressure & tilt** available to pencil, brushes and variable-width strokes; per-tool pressure curve setting. | P1 |
| INP-10 | **Pen gestures**: scribble over objects to delete them, hold at end of a stroke to snap to a shape (VEC-05), double-tap gesture on pens that support it toggles the last two tools. | P1 |
| INP-11 | **Handwriting into text**: write with the pen into text layers, inspector fields and search (Android stylus handwriting, Android 14+); typed keyboard as fallback. | P1 |
| INP-12 | **Tablet keyboard and trackpad**: shortcuts (V, P, R, O, T, Ctrl+Z, Ctrl+G, etc.), trackpad scroll/pinch, right-click menus. | P1 |
| INP-13 | **Large-screen modes**: landscape and portrait layouts, split screen and free-form windows, drag and drop of images/SVG from other apps, external display / desktop mode, unfolded foldables. | P1 |
| INP-14 | **Finger-only fallback**: every feature reachable without a pen (lost or uncharged pen); optional "fingers can draw" setting. | P1 |
| INP-15 | **Phones**: the app installs and opens documents in a basic layout for viewing, presenting and light edits. Not optimized. | P2 |
| INP-16 | Customization of pen buttons, gestures, radial menu contents and the modifier strip. | P1 |

### 3.10 Account, sync & monetization

| ID | Requirement | Pri |
|---|---|---|
| ACC-01 | Fully usable offline with no account. | P0 |
| ACC-02 | Optional account + cloud sync across devices. | P2 |
| ACC-03 | Freemium: free tier (limited documents or export formats TBD) + one-time "Pro" unlock or subscription via Google Play Billing. | P1 (decision open) |

### 3.11 Typography

| ID | Requirement | Pri |
|---|---|---|
| TXT-01 | Font sources: device fonts, downloadable Google Fonts catalogue (on demand), import TTF/OTF into a document. | P1 |
| TXT-02 | Variable font axes (weight, width, slant, custom axes) as sliders. | P1 |
| TXT-03 | OpenType features: ligatures, tabular/old-style numbers, stylistic sets, small caps, fractions. | P1 |
| TXT-04 | Text formatting: case (upper/lower/title), underline/strikethrough, bulleted and numbered lists, hyperlinks, mixed styles inside one text layer. | P1 |
| TXT-05 | Truncation: maximum lines with ellipsis for fixed-size text boxes. | P1 |
| TXT-06 | Find and replace text across the document; spell check using the system spell checker. | P1 |
| TXT-07 | Vertical trim: size text boxes from cap height to baseline instead of full line height. | P2 |

### 3.12 Images

| ID | Requirement | Pri |
|---|---|---|
| IMG-01 | Crop images in place, with fill / fit / crop / tile modes. | P1 |
| IMG-02 | Image adjustments: exposure, contrast, saturation, temperature, tint, highlights, shadows. | P1 |
| IMG-03 | Remove image background (on-device ML, no upload). | P2 |
| IMG-04 | Upscale low-resolution images. | P2 |

### 3.13 Developer handoff

| ID | Requirement | Pri |
|---|---|---|
| DEV-01 | Annotations and measurements: pin notes and spacing measurements to layers for developers; included in PDF export. | P1 |
| DEV-02 | Inspect mode: read-only view that shows sizes, spacing, colors, fonts and assets of any selected layer. | P2 |
| DEV-03 | Copy as code: CSS and Jetpack Compose snippets for a selected layer (see open question 4). | P2 |

### 3.14 AI-assisted features

All AI features are optional, clearly labelled, and run on-device where possible; anything that
needs a server requires explicit opt-in (see NFR-08).

| ID | Requirement | Pri |
|---|---|---|
| AI-01 | Rename layers automatically from their content (e.g. "Login button", "Avatar"). | P2 |
| AI-02 | Fill placeholder content with realistic text; rewrite, shorten or translate selected text. | P2 |
| AI-03 | Generate an image or icon from a text description; edit part of an image. | P2 |
| AI-04 | Visual search: find assets, icons and components by description or by a sketch/image. | P2 |
| AI-05 | Auto-wire a prototype: suggest links between frames from button labels. | P2 |
| AI-06 | Generate a first-draft wireframe from a text prompt using the built-in wireframe kit. | P2 |

## 4. Non-functional requirements

| ID | Requirement |
|---|---|
| NFR-01 **Performance** | Pan/zoom at the display's refresh rate (≥ 60 fps; 120 fps on 120 Hz tablets) with 5,000 objects on a reference mid-range pen tablet (2023 mid-tier SoC, 8 GB RAM). Pen-to-pixel latency for wet ink < 20 ms with prediction; pen tool and node drags follow the tip with no visible lag. Cold start < 1.5 s to home screen. |
| NFR-02 **Scale** | Documents up to 50,000 objects and 200 MB of embedded images without crashing; degrade gracefully (simplified rendering while moving). |
| NFR-03 **Reliability** | No data loss on crash, low-memory kill, or battery death. Crash-free sessions ≥ 99.5%. |
| NFR-04 **Precision** | Geometry stored in double precision; export coordinates round-trip SVG → import → SVG without drift beyond 0.01 px. |
| NFR-05 **Compatibility** | minSdk 29 (Android 10), target latest SDK. Target devices: Android tablets ≥ 8" (sw600dp+) with an active pen — Samsung Galaxy Tab S series (S Pen), USI 2.0 pen tablets (e.g. Pixel Tablet with a USI pen, Lenovo, OnePlus, Xiaomi pads with their pens), ChromeOS tablets, unfolded foldables with pen support. Features needing newer APIs (e.g. handwriting, hover icons) turn on where available. |
| NFR-06 **Accessibility** | TalkBack labels on all UI; minimum 48 dp targets for finger-reachable controls (pen-only canvas handles may be smaller but have a larger hit area); dynamic font scale in UI chrome; high-contrast theme; layers panel navigable by screen reader; left-handed mode (INP-07). |
| NFR-07 **Localization** | All strings externalized; RTL layout support (Arabic first non-English locale) for UI and right-to-left text in the text tool. |
| NFR-08 **Privacy** | No analytics without consent; documents stay on device unless the user exports or enables sync. |
| NFR-09 **Battery** | No continuous redraw when idle; render on demand. |
| NFR-10 **App size** | Install size < 40 MB (fonts and icon packs downloaded on demand). |
| NFR-11 **Openness** | `.vframes` format versioned and documented; forward migrations for every format change. |
| NFR-13 **Ergonomics** | Usable in landscape and portrait, held or flat on a desk; no frequently used control sits where the palm of the pen hand rests; panels never cover the area being drawn on. |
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
8. Pen-first tablet input: palm rejection, low-latency ink, hover, pen buttons and radial menu, off-hand modifier strip, left/right-handed modes, shape recognition
9. A path model that supports vector networks (VEC-11), even if the branching-path editing UI comes in v1.0

## 6. Success metrics

- Time to first exported wireframe for a new user < 5 minutes, using the pen only.
- Measured pen-to-pixel latency < 20 ms on the reference tablet.
- ≥ 80% of editing time is done with the pen (on devices with a pen).
- D7 retention ≥ 25% for beta users.
- ≥ 40% of active users export at least once per week.
- SVG export opens correctly in major browsers and desktop vector tools with no visual diff in golden tests.

## 7. Open questions

1. Monetization model: one-time Pro unlock vs. subscription vs. fully free/open source?
2. ~~Phone-first or tablet-first?~~ **Decided:** Android tablets with a pen; phones are a basic fallback.
3. Cloud sync & collaboration: in scope for v1.x, or v2?
4. Code export (Jetpack Compose / Flutter / HTML) — wanted, and how early?
5. Brand/visual identity for the app itself.
