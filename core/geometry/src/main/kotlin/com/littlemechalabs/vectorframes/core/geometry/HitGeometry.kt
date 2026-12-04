package com.littlemechalabs.vectorframes.core.geometry

/** Straight-line pieces per curve when hit-testing; plenty for pen-sized tolerances. */
private const val HIT_FLATTEN_SEGMENTS = 24

/** Distance from this point to the segment [a]–[b]. */
fun Vec2.distanceToSegment(
    a: Vec2,
    b: Vec2,
): Double {
    val ab = b - a
    val lengthSquared = ab dot ab
    if (lengthSquared == 0.0) return distanceTo(a)
    val t = (((this - a) dot ab) / lengthSquared).coerceIn(0.0, 1.0)
    return distanceTo(a + ab * t)
}

/** Shortest distance from [point] to any segment (or lone vertex) of the network. */
fun VectorNetwork.distanceTo(point: Vec2): Double {
    if (segments.isEmpty()) return vertices.minOfOrNull { it.distanceTo(point) } ?: Double.POSITIVE_INFINITY
    return segments.indices.minOf { index ->
        curveOf(index).flatten(HIT_FLATTEN_SEGMENTS).zipWithNext().minOf { (a, b) -> point.distanceToSegment(a, b) }
    }
}

/** True when [point] is inside any filled region, honouring each region's fill rule. */
fun VectorNetwork.regionContains(point: Vec2): Boolean =
    regionContours().any { region ->
        val polygons =
            region.contours.map { contour ->
                contour.flatMap { it.flatten(HIT_FLATTEN_SEGMENTS).dropLast(1) }
            }
        val winding = polygons.sumOf { windingNumber(it, point) }
        when (region.fillRule) {
            VectorNetwork.FillRule.NonZero -> winding != 0
            VectorNetwork.FillRule.EvenOdd -> polygons.sumOf { crossings(it, point) } % 2 == 1
        }
    }

/** Winding number of a closed polygon around [p] (Sunday's algorithm). */
private fun windingNumber(
    polygon: List<Vec2>,
    p: Vec2,
): Int {
    var winding = 0
    polygon.indices.forEach { i ->
        val a = polygon[i]
        val b = polygon[(i + 1) % polygon.size]
        val side = (b.x - a.x) * (p.y - a.y) - (p.x - a.x) * (b.y - a.y)
        if (a.y <= p.y) {
            if (b.y > p.y && side > 0) winding++
        } else if (b.y <= p.y && side < 0) {
            winding--
        }
    }
    return winding
}

/** Number of polygon edges a horizontal ray from [p] crosses. */
private fun crossings(
    polygon: List<Vec2>,
    p: Vec2,
): Int =
    polygon.indices.count { i ->
        val a = polygon[i]
        val b = polygon[(i + 1) % polygon.size]
        (a.y > p.y) != (b.y > p.y) && p.x < (b.x - a.x) * (p.y - a.y) / (b.y - a.y) + a.x
    }
