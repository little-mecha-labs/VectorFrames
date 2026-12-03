package com.littlemechalabs.vectorframes.core.geometry

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max

/** A clean shape recognised from a rough pen stroke (VEC-05). */
sealed interface RecognizedShape {
    data class Line(
        val start: Vec2,
        val end: Vec2,
    ) : RecognizedShape

    /** Axis-aligned rectangle. */
    data class Rectangle(
        val bounds: Rect,
    ) : RecognizedShape

    /** Axis-aligned ellipse inscribed in [bounds]. */
    data class Ellipse(
        val bounds: Rect,
    ) : RecognizedShape

    /** Closed polygon (triangles, rotated rectangles, pentagons…). */
    data class Polygon(
        val vertices: List<Vec2>,
    ) : RecognizedShape
}

/**
 * Recognises lines, rectangles, ellipses and polygons in hand-drawn strokes. Thresholds are
 * relative to the stroke's size, so it works at any zoom.
 */
object ShapeRecognizer {
    /** Chord / path length above which a stroke counts as straight. */
    private const val STRAIGHTNESS = 0.94

    /** Max distance from the chord, relative to its length, for a line. */
    private const val LINE_DEVIATION = 0.06

    /** End-to-start gap, relative to the stroke length, under which a stroke is closed. */
    private const val CLOSED_GAP = 0.2

    /** Corner detection tolerance, relative to the bounds diagonal. */
    private const val CORNER_TOLERANCE = 0.08

    /** Mean distance to the nearest bounds edge (relative to half the short side) for an axis-aligned box. */
    private const val BOX_ERROR = 0.05

    /** Mean normalised radial error under which a closed stroke is an ellipse. */
    private const val ELLIPSE_ERROR = 0.15

    /** Max deviation from a right angle at rectangle corners, and from an axis for alignment. */
    private val RIGHT_ANGLE_TOLERANCE = Math.toRadians(20.0)
    private val AXIS_TOLERANCE = Math.toRadians(12.0)

    private const val MIN_SIZE = 1e-6
    private const val MAX_POLYGON_CORNERS = 8
    private const val TRIANGLE = 3
    private const val QUADRILATERAL = 4

    fun recognize(points: List<Vec2>): RecognizedShape? {
        val bounds = Rect.fromPoints(points)
        if (points.size < TRIANGLE || bounds == null || hypot(bounds.width, bounds.height) < MIN_SIZE) return null
        val diagonal = hypot(bounds.width, bounds.height)
        val length = points.zipWithNext { a, b -> a.distanceTo(b) }.sum()
        val start = points.first()
        val end = points.last()
        return when {
            isLine(points, length) -> RecognizedShape.Line(start, end)
            start.distanceTo(end) > CLOSED_GAP * length -> null
            boxError(points, bounds) < BOX_ERROR -> RecognizedShape.Rectangle(bounds)
            ellipseError(points, bounds) < ELLIPSE_ERROR -> RecognizedShape.Ellipse(bounds)
            else -> polygonOrRectangle(closedCorners(points, CORNER_TOLERANCE * diagonal))
        }
    }

    private fun polygonOrRectangle(corners: List<Vec2>): RecognizedShape? =
        when {
            corners.size == QUADRILATERAL && isRectangle(corners) -> {
                if (isAxisAligned(
                        corners,
                    )
                ) {
                    RecognizedShape.Rectangle(Rect.fromPoints(corners)!!)
                } else {
                    RecognizedShape.Polygon(corners)
                }
            }

            corners.size in TRIANGLE..MAX_POLYGON_CORNERS -> {
                RecognizedShape.Polygon(corners)
            }

            else -> {
                null
            }
        }

    private fun isLine(
        points: List<Vec2>,
        length: Double,
    ): Boolean {
        val chord = points.first().distanceTo(points.last())
        if (chord < STRAIGHTNESS * length) return false
        return points.all { distanceToLine(it, points.first(), points.last()) <= LINE_DEVIATION * chord }
    }

    private fun boxError(
        points: List<Vec2>,
        bounds: Rect,
    ): Double {
        // Relative to half the short side: ≈0.1 for a circle, ≈0.02 for a rough box.
        val shortSide = max(minOf(bounds.width, bounds.height) / 2, MIN_SIZE)
        return points
            .map { p ->
                minOf(p.x - bounds.left, bounds.right - p.x, p.y - bounds.top, bounds.bottom - p.y)
            }.average() / shortSide
    }

    private fun ellipseError(
        points: List<Vec2>,
        bounds: Rect,
    ): Double {
        val rx = max(bounds.width / 2, MIN_SIZE)
        val ry = max(bounds.height / 2, MIN_SIZE)
        val center = bounds.center
        return points
            .map { p ->
                val dx = (p.x - center.x) / rx
                val dy = (p.y - center.y) / ry
                abs(hypot(dx, dy) - 1)
            }.average()
    }

    /** Corners of a closed stroke: split at the point farthest from the start, simplify each half. */
    private fun closedCorners(
        points: List<Vec2>,
        tolerance: Double,
    ): List<Vec2> {
        val farthest = points.indices.maxBy { points[it].distanceTo(points.first()) }
        val firstHalf = simplify(points.subList(0, farthest + 1), tolerance)
        val secondHalf = simplify(points.subList(farthest, points.size) + points.first(), tolerance)
        // Drop the duplicated join and closing points.
        val loop = (firstHalf + secondHalf.drop(1)).dropLast(1)
        return mergeClose(loop, tolerance)
    }

    /** Ramer–Douglas–Peucker simplification. */
    private fun simplify(
        points: List<Vec2>,
        tolerance: Double,
    ): List<Vec2> {
        if (points.size < TRIANGLE) return points
        val first = points.first()
        val last = points.last()
        val (index, distance) =
            (1 until points.size - 1)
                .map { it to distanceToLine(points[it], first, last) }
                .maxBy { it.second }
        if (distance <= tolerance) return listOf(first, last)
        return simplify(points.subList(0, index + 1), tolerance).dropLast(1) +
            simplify(points.subList(index, points.size), tolerance)
    }

    private fun mergeClose(
        loop: List<Vec2>,
        tolerance: Double,
    ): List<Vec2> {
        val merged = mutableListOf<Vec2>()
        loop.forEach { p -> if (merged.isEmpty() || merged.last().distanceTo(p) > tolerance) merged += p }
        if (merged.size > 1 && merged.first().distanceTo(merged.last()) <= tolerance) merged.removeAt(merged.lastIndex)
        return merged
    }

    private fun isRectangle(corners: List<Vec2>): Boolean =
        corners.indices.all { i ->
            val previous = corners[(i + corners.size - 1) % corners.size]
            val next = corners[(i + 1) % corners.size]
            abs(angleBetween(previous - corners[i], next - corners[i]) - PI / 2) < RIGHT_ANGLE_TOLERANCE
        }

    private fun isAxisAligned(corners: List<Vec2>): Boolean =
        corners.indices.all { i ->
            val edge = corners[(i + 1) % corners.size] - corners[i]
            val angle = abs(atan2(edge.y, edge.x)) % (PI / 2)
            angle < AXIS_TOLERANCE || PI / 2 - angle < AXIS_TOLERANCE
        }

    private fun angleBetween(
        a: Vec2,
        b: Vec2,
    ): Double = acos(((a dot b) / (a.length * b.length).coerceAtLeast(MIN_SIZE)).coerceIn(-1.0, 1.0))

    private fun distanceToLine(
        p: Vec2,
        a: Vec2,
        b: Vec2,
    ): Double {
        val ab = b - a
        val length = ab.length
        if (length < MIN_SIZE) return p.distanceTo(a)
        return abs(ab.x * (p.y - a.y) - ab.y * (p.x - a.x)) / length
    }
}
