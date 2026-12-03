package com.littlemechalabs.vectorframes.core.input

import com.littlemechalabs.vectorframes.core.geometry.Vec2

/**
 * Palm rejection rules from DESIGN §4.2 that don't depend on the platform's own palm flag.
 * All sizes are in pixels.
 */
class PalmRejection(
    /** Contacts with a larger touch-major axis are treated as a palm. */
    private val maxFingerSizePx: Float,
    /** Radius around the pen tip in which fingers are ignored while the pen hovers or touches. */
    private val penExclusionRadiusPx: Float,
) {
    fun isPalm(
        touchMajorPx: Float,
        position: Vec2,
        penPosition: Vec2?,
        rightHanded: Boolean,
    ): Boolean {
        if (touchMajorPx > maxFingerSizePx) return true
        val pen = penPosition ?: return false
        // The pen hand rests below the tip and towards the dominant-hand side.
        val belowPen = position.y >= pen.y
        val onHandSide =
            if (rightHanded) {
                position.x >= pen.x - penExclusionRadiusPx
            } else {
                position.x <= pen.x + penExclusionRadiusPx
            }
        return (belowPen && onHandSide) || position.distanceTo(pen) < penExclusionRadiusPx
    }
}
