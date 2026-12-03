# 0001. Vector networks as the path model

- Status: accepted
- Date: 2026-12-03

## Context

Requirement VEC-11 asks for vector networks: a path point that can connect to more than two
segments (a "T" or "Y" join), with fillable regions formed by any closed loop. The classic
alternative is an ordered list of points per sub-path (as in SVG `<path>`).

Changing the stored path model after the editor, file format and renderer depend on it would
be expensive, so the decision is made in M0.

## Decision

`core:geometry` defines `VectorNetwork`:

- `vertices`: list of points.
- `segments`: pairs of vertex indices with cubic Bézier handles stored *relative* to their
  endpoint vertices (moving a vertex carries its handles).
- `regions`: lists of segment loops with a fill rule; only regions are filled.

A simple path is the special case where every vertex has at most two segments
(`VectorNetwork.isSimplePath`).

## Consequences

- One model covers simple paths and networks; the pen tool can branch from any point.
- SVG / PDF / VectorDrawable export must convert regions and stroke-only segments into
  ordinary sub-paths; SVG import produces simple-path networks. Both live in `core:io`.
- Boolean operations (VEC-06) and the paint bucket (VEC-16) work on regions.
- The renderer draws strokes per segment and fills per region.
