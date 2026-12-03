package com.littlemechalabs.vectorframes.core.geometry

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Maps document coordinates to screen pixels (CAN-01, CAN-02, CAN-12).
 *
 * [transform] is a similarity transform (uniform scale, rotation, translation): document → screen.
 */
data class Viewport(
    val transform: Affine = Affine.Identity,
) {
    /** 1.0 = 100%. */
    val zoom: Double get() = sqrt(abs(transform.determinant))

    /** Canvas rotation in radians, in (-π, π]. */
    val rotation: Double get() = atan2(transform.b, transform.a)

    fun toScreen(document: Vec2): Vec2 = transform.apply(document)

    fun toDocument(screen: Vec2): Vec2 = requireNotNull(transform.inverse()) { "Degenerate viewport" }.apply(screen)

    /**
     * The viewport after a two-finger gesture that started with fingers at [a0], [b0] (screen)
     * when the viewport was `this`, and whose fingers are now at [a1], [b1].
     *
     * The document point under the first finger stays under it, unless zoom hits its limits
     * or rotation snaps to a right angle.
     */
    fun afterGesture(
        a0: Vec2,
        b0: Vec2,
        a1: Vec2,
        b1: Vec2,
        allowRotation: Boolean = true,
    ): Viewport {
        val before = b0 - a0
        val after = b1 - a1
        val startLength = before.length
        if (startLength < MIN_FINGER_DISTANCE) return panned(a1 - a0)

        val requestedZoom = zoom * after.length / startLength
        val scale = requestedZoom.coerceIn(MIN_ZOOM, MAX_ZOOM) / zoom

        var angle = if (allowRotation) atan2(after.y, after.x) - atan2(before.y, before.x) else 0.0
        if (allowRotation) angle += snapAdjustment(rotation + angle)

        val gesture =
            Affine.translate(a1.x, a1.y) * Affine.rotate(angle) * Affine.scale(scale) * Affine.translate(-a0.x, -a0.y)
        return Viewport(gesture * transform)
    }

    fun panned(delta: Vec2): Viewport = Viewport(Affine.translate(delta.x, delta.y) * transform)

    /** Zooms by [factor] keeping the screen point [pivot] fixed (trackpad, keyboard, buttons). */
    fun zoomedBy(
        factor: Double,
        pivot: Vec2,
    ): Viewport {
        val scale = (zoom * factor).coerceIn(MIN_ZOOM, MAX_ZOOM) / zoom
        return Viewport(aroundPivot(pivot, Affine.scale(scale)) * transform)
    }

    /** Removes canvas rotation, keeping the screen point [pivot] fixed (tap on the angle indicator). */
    fun withoutRotation(pivot: Vec2): Viewport = Viewport(aroundPivot(pivot, Affine.rotate(-rotation)) * transform)

    companion object {
        const val MIN_ZOOM = 0.01
        const val MAX_ZOOM = 64.0

        /** Rotation snaps to multiples of 90° when within this angle (radians, ≈ 4°). */
        const val ROTATION_SNAP = 0.07

        private const val MIN_FINGER_DISTANCE = 1e-6
        private const val QUARTER_TURN = PI / 2

        /** Fits [bounds] (document) into a [screenWidth]×[screenHeight] view with [padding] pixels around it. */
        fun fit(
            bounds: Rect,
            screenWidth: Double,
            screenHeight: Double,
            padding: Double = 0.0,
        ): Viewport {
            val availableWidth = (screenWidth - 2 * padding).coerceAtLeast(1.0)
            val availableHeight = (screenHeight - 2 * padding).coerceAtLeast(1.0)
            val zoom =
                min(
                    availableWidth / bounds.width.coerceAtLeast(MIN_FINGER_DISTANCE),
                    availableHeight / bounds.height.coerceAtLeast(MIN_FINGER_DISTANCE),
                ).coerceIn(MIN_ZOOM, MAX_ZOOM)
            val center = bounds.center
            val transform =
                Affine.translate(screenWidth / 2, screenHeight / 2) * Affine.scale(zoom) *
                    Affine.translate(-center.x, -center.y)
            return Viewport(transform)
        }

        private fun aroundPivot(
            pivot: Vec2,
            transform: Affine,
        ) = Affine.translate(pivot.x, pivot.y) * transform * Affine.translate(-pivot.x, -pivot.y)

        /** Angle to add to [total] so it lands exactly on a right angle when close to one. */
        private fun snapAdjustment(total: Double): Double {
            val nearest = (total / QUARTER_TURN).roundToInt() * QUARTER_TURN
            val difference = nearest - total
            return if (abs(difference) < ROTATION_SNAP) difference else 0.0
        }
    }
}
