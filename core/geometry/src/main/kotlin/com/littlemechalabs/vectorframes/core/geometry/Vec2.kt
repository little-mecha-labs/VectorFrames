package com.littlemechalabs.vectorframes.core.geometry

import kotlinx.serialization.Serializable
import kotlin.math.hypot

/** A 2D point or vector in document coordinates (double precision, NFR-04). */
@Serializable
data class Vec2(
    val x: Double,
    val y: Double,
) {
    operator fun plus(other: Vec2) = Vec2(x + other.x, y + other.y)

    operator fun minus(other: Vec2) = Vec2(x - other.x, y - other.y)

    operator fun times(scale: Double) = Vec2(x * scale, y * scale)

    val length: Double get() = hypot(x, y)

    fun distanceTo(other: Vec2): Double = (this - other).length

    infix fun dot(other: Vec2): Double = x * other.x + y * other.y

    /** Unit vector in the same direction, or [Zero] for the zero vector. */
    fun normalized(): Vec2 = if (length == 0.0) Zero else this * (1.0 / length)

    operator fun unaryMinus() = Vec2(-x, -y)

    companion object {
        val Zero = Vec2(0.0, 0.0)
    }
}

/** Linear interpolation between two points. */
fun lerp(
    a: Vec2,
    b: Vec2,
    t: Double,
): Vec2 = a + (b - a) * t
