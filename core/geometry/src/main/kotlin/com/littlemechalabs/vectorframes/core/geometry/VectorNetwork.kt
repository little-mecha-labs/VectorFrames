package com.littlemechalabs.vectorframes.core.geometry

import kotlinx.serialization.Serializable

/**
 * Path model for VectorFrames (requirement VEC-11, ADR 0001).
 *
 * Unlike a classic path (an ordered list of points), a vector network is a graph: any
 * vertex may join any number of segments. A simple open or closed path is the special case
 * where every vertex has at most two segments.
 *
 * Segment control points are stored relative to their endpoint vertices so that moving a
 * vertex moves its handles with it.
 */
@Serializable
data class VectorNetwork(
    val vertices: List<Vec2> = emptyList(),
    val segments: List<Segment> = emptyList(),
    /** Closed loops that can be filled; each is a list of segment indices forming a cycle. */
    val regions: List<Region> = emptyList(),
) {
    init {
        segments.forEach { s ->
            require(
                s.start in vertices.indices && s.end in vertices.indices,
            ) { "Segment $s references a missing vertex" }
        }
        regions.forEach { r ->
            r.loops.flatten().forEach { require(it in segments.indices) { "Region references missing segment $it" } }
        }
    }

    @Serializable
    data class Segment(
        val start: Int,
        val end: Int,
        /** Handle offset from the start vertex. Zero means no curve on that side. */
        val startHandle: Vec2 = Vec2.Zero,
        /** Handle offset from the end vertex. */
        val endHandle: Vec2 = Vec2.Zero,
    )

    @Serializable
    data class Region(
        val loops: List<List<Int>>,
        val fillRule: FillRule = FillRule.NonZero,
    )

    enum class FillRule { NonZero, EvenOdd }

    /** Number of segments touching each vertex. Any value > 2 makes this a true network. */
    fun degreeOf(vertex: Int): Int = segments.count { it.start == vertex || it.end == vertex }

    val isSimplePath: Boolean get() = vertices.indices.all { degreeOf(it) <= 2 }

    fun curveOf(segmentIndex: Int): CubicBezier {
        val s = segments[segmentIndex]
        val p0 = vertices[s.start]
        val p3 = vertices[s.end]
        return CubicBezier(p0, p0 + s.startHandle, p3 + s.endHandle, p3)
    }

    /**
     * Each region as closed contours (one per loop) of curves chained end to start, ready to
     * fill. Loops whose segments don't form a connected cycle are skipped.
     */
    fun regionContours(): List<RegionContours> =
        regions.map { region -> RegionContours(region.loops.mapNotNull(::chain), region.fillRule) }

    data class RegionContours(
        val contours: List<List<CubicBezier>>,
        val fillRule: FillRule,
    )

    private fun chain(loop: List<Int>): List<CubicBezier>? {
        if (loop.isEmpty()) return null
        val first = segments[loop.first()]
        // Orient the first segment so that it ends where the second one connects.
        val next = loop.getOrNull(1)?.let(segments::get)
        val firstForward = next == null || first.end == next.start || first.end == next.end
        var at = if (firstForward) first.end else first.start
        val curves = mutableListOf(curveOf(loop.first()).let { if (firstForward) it else it.reversed() })
        for (index in loop.drop(1)) {
            val segment = segments[index]
            curves +=
                when (at) {
                    segment.start -> curveOf(index).also { at = segment.end }
                    segment.end -> curveOf(index).reversed().also { at = segment.start }
                    else -> return null
                }
        }
        return curves
    }

    fun bounds(): Rect? {
        if (vertices.isEmpty()) return null
        val points = vertices + segments.indices.flatMap { curveOf(it).flatten() }
        return Rect.fromPoints(points)
    }

    fun transformed(transform: Affine): VectorNetwork {
        val linear = transform.copy(tx = 0.0, ty = 0.0)
        return copy(
            vertices = vertices.map(transform::apply),
            segments =
                segments.map {
                    it.copy(
                        startHandle = linear.apply(it.startHandle),
                        endHandle = linear.apply(it.endHandle),
                    )
                },
        )
    }

    fun moveVertex(
        index: Int,
        to: Vec2,
    ): VectorNetwork = copy(vertices = vertices.toMutableList().also { it[index] = to })

    companion object {
        /** A polyline or polygon through [points]. */
        fun polyline(
            points: List<Vec2>,
            closed: Boolean = false,
        ): VectorNetwork {
            val count = points.size
            val segmentCount = if (closed && count > 2) count else count - 1
            val segments = (0 until segmentCount.coerceAtLeast(0)).map { Segment(it, (it + 1) % count) }
            val regions = if (closed && count > 2) listOf(Region(listOf(segments.indices.toList()))) else emptyList()
            return VectorNetwork(points, segments, regions)
        }
    }
}
