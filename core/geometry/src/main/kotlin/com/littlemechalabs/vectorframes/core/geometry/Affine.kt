package com.littlemechalabs.vectorframes.core.geometry

import kotlinx.serialization.Serializable
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * 2D affine transform:
 * ```
 * | a c tx |
 * | b d ty |
 * | 0 0 1  |
 * ```
 */
@Serializable
data class Affine(
    val a: Double = 1.0,
    val b: Double = 0.0,
    val c: Double = 0.0,
    val d: Double = 1.0,
    val tx: Double = 0.0,
    val ty: Double = 0.0,
) {
    val determinant: Double get() = a * d - b * c

    fun apply(p: Vec2): Vec2 = Vec2(a * p.x + c * p.y + tx, b * p.x + d * p.y + ty)

    /** Returns `this ∘ other`: applies [other] first, then this transform. */
    operator fun times(other: Affine): Affine =
        Affine(
            a = a * other.a + c * other.b,
            b = b * other.a + d * other.b,
            c = a * other.c + c * other.d,
            d = b * other.c + d * other.d,
            tx = a * other.tx + c * other.ty + tx,
            ty = b * other.tx + d * other.ty + ty,
        )

    fun inverse(): Affine? {
        val det = determinant
        if (abs(det) < EPSILON) return null
        return Affine(
            a = d / det,
            b = -b / det,
            c = -c / det,
            d = a / det,
            tx = (c * ty - d * tx) / det,
            ty = (b * tx - a * ty) / det,
        )
    }

    companion object {
        private const val EPSILON = 1e-12
        val Identity = Affine()

        fun translate(
            dx: Double,
            dy: Double,
        ) = Affine(tx = dx, ty = dy)

        fun scale(
            sx: Double,
            sy: Double = sx,
        ) = Affine(a = sx, d = sy)

        fun rotate(radians: Double): Affine {
            val cos = cos(radians)
            val sin = sin(radians)
            return Affine(a = cos, b = sin, c = -sin, d = cos)
        }
    }
}
