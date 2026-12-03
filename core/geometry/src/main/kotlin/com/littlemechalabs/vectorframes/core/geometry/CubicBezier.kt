package com.littlemechalabs.vectorframes.core.geometry

/** A cubic Bézier segment from [p0] to [p3] with control points [p1] and [p2]. */
data class CubicBezier(
    val p0: Vec2,
    val p1: Vec2,
    val p2: Vec2,
    val p3: Vec2,
) {
    /** Point at parameter [t] in 0..1 (de Casteljau). */
    fun pointAt(t: Double): Vec2 {
        val a = lerp(p0, p1, t)
        val b = lerp(p1, p2, t)
        val c = lerp(p2, p3, t)
        return lerp(lerp(a, b, t), lerp(b, c, t), t)
    }

    /** Splits the curve at [t] into two curves that together trace the same path. */
    fun split(t: Double): Pair<CubicBezier, CubicBezier> {
        val a = lerp(p0, p1, t)
        val b = lerp(p1, p2, t)
        val c = lerp(p2, p3, t)
        val ab = lerp(a, b, t)
        val bc = lerp(b, c, t)
        val mid = lerp(ab, bc, t)
        return CubicBezier(p0, a, ab, mid) to CubicBezier(mid, bc, c, p3)
    }

    /** First derivative (tangent, not normalised) at [t]. */
    @Suppress("MagicNumber")
    fun derivativeAt(t: Double): Vec2 {
        val u = 1 - t
        return (p1 - p0) * (3 * u * u) + (p2 - p1) * (6 * u * t) + (p3 - p2) * (3 * t * t)
    }

    /** Second derivative at [t]. */
    @Suppress("MagicNumber")
    fun secondDerivativeAt(t: Double): Vec2 = (p2 - p1 * 2.0 + p0) * (6 * (1 - t)) + (p3 - p2 * 2.0 + p1) * (6 * t)

    /** The same curve traversed from [p3] to [p0]. */
    fun reversed(): CubicBezier = CubicBezier(p3, p2, p1, p0)

    /** Bounding box of the control polygon; always contains the curve. */
    fun controlBounds(): Rect = Rect.fromPoints(listOf(p0, p1, p2, p3))!!

    /** Approximates the curve with [segments] straight lines. */
    fun flatten(segments: Int = DEFAULT_FLATTEN_SEGMENTS): List<Vec2> {
        require(segments > 0)
        return (0..segments).map { pointAt(it.toDouble() / segments) }
    }

    companion object {
        const val DEFAULT_FLATTEN_SEGMENTS = 16
    }
}
