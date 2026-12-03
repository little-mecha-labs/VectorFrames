# Competitive reference: Figma Design feature inventory

Status: Draft v0.1 · Compiled Dec 2026 · For scoping only — VectorFrames does not copy Figma's
UI, branding, or file format.

This lists the features of **Figma Design** (the design editor, not FigJam, Slides, Sites,
Make or Buzz), grouped by area. The **VectorFrames** column maps each one to our
[requirements](REQUIREMENTS.md):

- **P0 / P1 / P2** — already in our requirements at that priority (with the ID).
- **Gap** — not in our requirements yet; worth considering (see §18).
- **No** — deliberately out of scope (desktop/team/enterprise-only, or not meaningful on Android).

Items marked *(beta)* were announced recently and may not be generally available; items
marked *(2026)* came from Config 2026 (June 2026) and are based on press coverage.

---

## 1. Files, pages & workspace

| Feature | VectorFrames |
|---|---|
| File browser: drafts, teams, projects, recents, favorites, search | P0 DOC-01 (local only) |
| Multiple pages per file; page dividers | P0 DOC-03 |
| Templates and Community files (duplicate others' files) | P1 DOC-08 (templates only) |
| Version history with named versions and restore | P1 DOC-06 |
| Branching and merging of files (review & merge changes) | No (v2+) |
| Save local copy (`.fig`), import `.fig` and Sketch files | Gap — import of other formats is a non-goal; own format P0 IO-08 |
| Cover/thumbnail for files | P0 (auto thumbnails) |
| Autosave to cloud | P0 DOC-04 (local) / P2 ACC-02 (cloud) |

## 2. Canvas & navigation

| Feature | VectorFrames |
|---|---|
| Infinite canvas, zoom/pan, zoom to fit/selection/100% | P0 CAN-01/02 |
| Pixel grid and snap to pixel grid | P0 CAN-06 / P1 CAN-03 |
| Layout guides: columns, rows, grid (per frame), saved as styles | P1 CAN-03 (styles: Gap) |
| Rulers and guides | P1 CAN-04 |
| Smart selection & spacing handles (drag to rearrange evenly spaced items) | Gap |
| Smart guides, red distance measurement (Alt hover) | P0 CAN-05 |
| Outline mode | P1 CAN-08 |
| Sections (large labelled regions to organize frames, with status) | Gap |
| Nudge amount settings, keyboard nudging | P1 INP-04 |
| Quick actions / command palette, full keyboard shortcuts | P1 INP-04 (palette: Gap) |
| Canvas background color per page | P0 (Page.background) |

## 3. Frames, groups & layout

| Feature | VectorFrames |
|---|---|
| Frames with device/screen presets, clip content | P0 WF-01 |
| Nested frames, groups, select/enter group | P0 OBJ-04 |
| Constraints (left/right/center/scale/left+right) | P1 WF-07 |
| Scale tool (resize keeping stroke/effect proportions) | Gap |
| Auto layout: horizontal/vertical, gap, padding, alignment, hug/fill/fixed | P1 WF-06 |
| Auto layout: wrap, min/max width/height, absolute position inside, "auto" spacing, reverse z-order, baseline alignment, strokes included in layout | Gap (extend WF-06) |
| Grid auto layout (CSS-grid-like rows/columns, spans) | Gap |
| Responsive resizing preview of frames | Gap |

## 4. Shapes & vector editing

| Feature | VectorFrames |
|---|---|
| Rectangle, line, arrow, ellipse, polygon, star | P0 VEC-01 |
| Ellipse arcs (pie / donut via arc handles) | Gap |
| Independent corner radius; **corner smoothing** (squircle) | P0 VEC-01 (smoothing: Gap) |
| Pen tool with Bézier handles | P0 VEC-02 |
| **Vector networks** (a node may connect to more than two segments) | Gap — architectural decision for VectorPath |
| Bend tool, paint bucket (fill regions of a vector network) | Gap |
| Pencil (freehand) | P0 VEC-04 |
| Boolean ops: union, subtract, intersect, exclude; flatten | P1 VEC-06 |
| Outline stroke, offset path, simplify vertices | P1 VEC-07 |
| Shape builder (merge/remove regions by dragging) *(Figma Draw, 2025)* | Gap |
| Brushes (stretch, scatter), textured brushes *(Figma Draw)* | Gap |
| Variable-width strokes (width tool) *(Figma Draw)* | P2 VEC-09 |
| Lasso selection of vector points *(Figma Draw)* | P0 OBJ-01 (lasso for objects; points: Gap) |
| Multi-edit (edit several vector paths at once) | Gap |
| Text on a path *(Figma Draw)* | Gap |
| Cut / scissors on paths | P2 VEC-10 |
| 3D transforms (perspective, rotate X/Y) *(2026, beta)* | No |

## 5. Text & typography

| Feature | VectorFrames |
|---|---|
| Point text, fixed-size text box, auto width/auto height resizing | P0 VEC-08 |
| Font family, weight, size, line height, letter spacing, paragraph spacing, alignment | P0 VEC-08 |
| Google Fonts built in; local fonts; organization shared fonts | Gap (downloadable fonts noted in NFR-10) |
| Variable font axes | Gap |
| OpenType features (ligatures, tabular numbers, stylistic sets, etc.) | Gap |
| Case, decoration (underline/strikethrough), lists (bulleted/numbered), hyperlinks | Gap |
| Text truncation / max lines | Gap |
| Vertical trim (cap height to baseline) | Gap |
| Text styles (shared) | P1 STY-06 |
| Convert text to outlines | P0 VEC-08 |
| RTL and CJK text | P0 NFR-07 |
| Spell check, find & replace text | Gap |

## 6. Fills, strokes, effects & color

| Feature | VectorFrames |
|---|---|
| Solid, linear, radial gradient fills | P0 / P1 STY-01 |
| Angular and diamond gradients | Gap |
| Image fills (fill/fit/crop/tile), video fills | P1 STY-01 (image); video: No |
| Patterns (tile a layer as a fill) *(Figma Draw)* | Gap |
| Multiple fills and strokes per layer | P0 STY-01 (strokes: extend STY-02) |
| Stroke: inside/center/outside, per-side widths, dashes, caps, joins, arrowheads | P0 STY-02 (per-side: Gap) |
| Layer opacity and blend modes | P0 / P1 STY-03 |
| Drop shadow (incl. spread), inner shadow, layer blur, background blur | P1 STY-04 (background blur: Gap) |
| Progressive blur, noise, texture, glass effects | Gap |
| Masks: alpha, vector outline, luminance | P1 OBJ-07 (alpha/luminance: Gap) |
| Color picker, eyedropper, hex/RGB/HSL/HSB, document colors | P0 STY-05 |
| Color spaces: sRGB and Display P3 | Gap |
| Color/effect/grid styles | P1 STY-06 |
| Shaders (GPU procedural fills, generated from prompts) *(2026, beta)* | No |

## 7. Images & media

| Feature | VectorFrames |
|---|---|
| Place images (drag/drop, paste, multi-place) | P0 IO-06 |
| Crop, image adjustments (exposure, contrast, saturation, temperature, tint, highlights, shadows) | Gap |
| Remove background, upscale (AI) | Gap (on-device ML possible) |
| GIF and video in designs/prototypes | No |

## 8. Components & design systems

| Feature | VectorFrames |
|---|---|
| Components and instances, overrides, reset/detach | P1 WF-04 |
| Variants (component sets) | P2 WF-05 |
| Component properties: boolean, text, instance swap, variant | Gap (extend WF-04/05) |
| Nested instances, exposed nested properties, preferred values | Gap |
| Slots (flexible content areas in components) *(beta)* | Gap |
| Publish libraries, update notifications, accept updates, library analytics | No (single-user; could be "shared library files" later) |
| Built-in UI kits (Material, iOS, etc.) | P0 WF-02 (wireframe kit) |
| Styles: color, text, effect, layout grid | P1 STY-06 |
| **Variables**: color, number, string, boolean; collections; modes (light/dark, breakpoints, locales); aliasing; scoping | P2 STY-07 |
| Extended collections (brand theming on top of a base system) | No |
| Check designs / design linting against the design system | Gap |
| Swap library, find components/assets panel with search | P0 (assets panel) |

## 9. Prototyping

| Feature | VectorFrames |
|---|---|
| Connections from layers to frames; flows and starting points | P1 PRO-01 / PRO-04 |
| Triggers: on tap, drag, while hovering/pressing, key/gamepad, mouse enter/leave, after delay | P1 PRO-01 (tap only; others: Gap) |
| Actions: navigate, back, scroll to, open/swap/close overlay, open link | P1 PRO-01 (overlay/scroll: Gap) |
| Transitions: instant, dissolve, move in/out, push, slide, **smart animate**; easing & spring curves | P1 PRO-02 (smart animate: Gap) |
| Scrolling frames (overflow), fixed/sticky elements | Gap |
| Interactive components (state changes inside components) | Gap |
| Variables in prototypes: set variable, conditionals, expressions, multiple actions | No (v2) |
| Device frames in presentation, presentation view, share prototype link (password) | P1 PRO-03 / P2 PRO-05 |
| Mobile app mirror / view prototypes on phone | P1 PRO-03 (native present mode) |
| Video playback in prototypes | No |

## 10. Motion *(2026, open beta)*

| Feature | VectorFrames |
|---|---|
| Timeline animation with keyframes and presets | No (v2 candidate) |
| Export animation to CSS, JSON, React, MP4, WebM, animated SVG, GIF | No |

## 11. Collaboration

| Feature | VectorFrames |
|---|---|
| Real-time multiplayer editing, live cursors, observation mode, spotlight | No (v2; model designed for it) |
| Cursor chat, audio conversations | No |
| Comments with mentions, pins on canvas, resolve, notifications | P1 WF-10 (local notes only) |
| Annotations & measurements for developers | Gap |
| Sharing links with permissions (view/edit), embeds | No (export/share sheet instead) |
| Widgets on canvas | No |

## 12. Developer handoff (Dev Mode)

| Feature | VectorFrames |
|---|---|
| Inspect panel: sizes, spacing, colors, typography | Gap (simple inspect view would be cheap) |
| Code snippets: CSS, iOS (SwiftUI/UIKit), Android (Compose/XML) | Open question #4 (code export) |
| Code Connect (map design components to real code components) | No |
| Ready-for-dev status, compare changes between versions, focus view | No |
| Asset export from inspect panel | P0 IO-01..03 |
| IDE extension, MCP server for AI coding agents | No |
| Code layers: interactive code inside designs, GitHub sync *(2026, early access)* | No |

## 13. Import & export

| Feature | VectorFrames |
|---|---|
| Export PNG, JPG, SVG, PDF at multiple scales with suffixes; per-layer export settings | P0 IO-01..03 / P1 IO-09 |
| Copy as PNG / SVG / CSS / code | P1 IO-10 (CSS: Gap) |
| Import images, SVG paste | P0 IO-05/06 |
| Import Sketch / `.fig` files | No |
| Android VectorDrawable export | P1 IO-04 (not in Figma natively — our advantage) |

## 14. AI features

| Feature | VectorFrames |
|---|---|
| Generate designs / first draft from prompt | Gap (v2 candidate) |
| Rename layers automatically | Gap |
| Replace/generate placeholder content, translate, rewrite, shorten text | P1 WF-08 (placeholder only) |
| Generate and edit images, remove background, boost resolution | Gap |
| Visual / asset search (search by image or description) | Gap |
| Make prototype automatically (wire up connections) | Gap |
| AI agent with skills, connectors and plugin generation *(2026)* | No |

## 15. Extensibility

| Feature | VectorFrames |
|---|---|
| Plugins (Plugin API), Community plugin marketplace | No (v2+) |
| Widgets | No |
| REST API, webhooks | No |

## 16. Platform & accessibility

| Feature | VectorFrames |
|---|---|
| Browser and desktop apps (macOS/Windows) | No — Android native is our platform |
| Mobile app (view, comment, mirror; limited editing) | **Our core differentiator: full editing on Android** |
| Limited offline editing | P0 ACC-01 (fully offline) |
| Localized UI (several languages) | P0 NFR-07 |
| Screen reader support, keyboard navigation of canvas/layers | P0 NFR-06 |

## 17. Admin & plans (not relevant to a single-user app)

Organizations/enterprise, SSO/SCIM, activity logs, seat management, workspaces, idle-seat
removal, private plugins, data residency. — **No.**

---

## 18. Gaps worth adding to VectorFrames requirements

Ranked by value for a mobile vector + wireframe app vs. effort:

| Rank | Gap | Suggested priority |
|---|---|---|
| 1 | **Vector networks** in the path model (decide now; expensive to change later) | Decide in M0 |
| 2 | Auto layout extras: wrap, min/max size, absolute position | P1 |
| 3 | Component properties (boolean, text, instance swap) + nested instance overrides | P1 |
| 4 | Corner smoothing, ellipse arcs, angular/diamond gradients | P1 |
| 5 | Image crop and basic adjustments | P1 |
| 6 | Sections for organizing frames | P1 |
| 7 | Scrolling frames, overlays, smart-animate-style transitions in prototypes | P1/P2 |
| 8 | Typography: variable fonts, OpenType features, lists, truncation, Google Fonts download | P1 |
| 9 | Simple developer inspect view (measurements, colors, Compose snippet) | P2 |
| 10 | Shape builder, brushes, text on path | P2 |
| 11 | On-device AI: background removal, auto-rename layers, placeholder content | P2 |
| 12 | Background blur, progressive blur, noise/texture effects, Display P3 color | P2 |

## Sources

- [Figma Help Center — Figma Design](https://help.figma.com/hc/en-us/categories/360002042553)
- [Figma Learn — Design tools and shapes](https://help.figma.com/hc/en-us/sections/4403912808599-Design-tools-and-shapes)
- [Figma — Design overview](https://www.figma.com/design/)
- [Classmethod — Summary of Figma's new features announced at Config 2026](https://dev.classmethod.jp/en/articles/figma-config-2026-recap/)
- [CMSWire — Figma launches Code Layers & Motion at Config 2026](https://www.cmswire.com/digital-experience/figma-launches-code-layers-motion-at-config-2026/)
- [TechTimes — Figma Config 2026: Code Layers, GPU shaders](https://www.techtimes.com/articles/319041/20260625/figma-config-2026-code-layers-challenge-cursor-gpu-shaders-hit-paid-plans.htm)
- Remaining items from general product knowledge of Figma Design up to 2026; verify any
  specific feature against Figma's help center before relying on it.
