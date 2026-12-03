package com.littlemechalabs.vectorframes.core.geometry

import kotlinx.serialization.Serializable
import kotlin.math.max
import kotlin.math.min

/** Axis-aligned rectangle. [left] <= [right] and [top] <= [bottom] (y grows downwards). */
@Serializable
data class Rect(
    val left: Double,
    val top: Double,
    val right: Double,
    val bottom: Double,
) {
    init {
        require(left <= right && top <= bottom) { "Invalid rect: $this" }
    }

    val width: Double get() = right - left
    val height: Double get() = bottom - top
    val center: Vec2 get() = Vec2((left + right) / 2, (top + bottom) / 2)

    operator fun contains(point: Vec2): Boolean = point.x in left..right && point.y in top..bottom

    fun intersects(other: Rect): Boolean =
        left <= other.right && other.left <= right && top <= other.bottom && other.top <= bottom

    fun union(other: Rect): Rect =
        Rect(min(left, other.left), min(top, other.top), max(right, other.right), max(bottom, other.bottom))

    fun inflate(amount: Double): Rect = Rect(left - amount, top - amount, right + amount, bottom + amount)

    companion object {
        fun fromPoints(points: Iterable<Vec2>): Rect? {
            val iterator = points.iterator()
            if (!iterator.hasNext()) return null
            val first = iterator.next()
            var minX = first.x
            var minY = first.y
            var maxX = first.x
            var maxY = first.y
            for (p in iterator) {
                minX = min(minX, p.x)
                minY = min(minY, p.y)
                maxX = max(maxX, p.x)
                maxY = max(maxY, p.y)
            }
            return Rect(minX, minY, maxX, maxY)
        }

        fun ofSize(
            origin: Vec2,
            width: Double,
            height: Double,
        ) = Rect(origin.x, origin.y, origin.x + width, origin.y + height)
    }
}
