package com.littlemechalabs.vectorframes.core.input

import android.view.MotionEvent

/** What a pointer is allowed to do on the canvas (INP-01). */
enum class PointerRole {
    /** Uses the active tool: draw, select, edit. */
    Pen,

    /** The pen's eraser end, or a pen in eraser mode. */
    Eraser,

    /** Navigation (two or more fingers) and modifiers (fingers held down). Never draws. */
    Finger,

    /** Ignored completely (INP-02). */
    Rejected,
}

/**
 * Routes a pointer by its [MotionEvent] tool type.
 *
 * @param fingerDrawingEnabled the finger-only fallback (INP-14): a single finger acts like the pen.
 */
fun roleForToolType(
    toolType: Int,
    fingerDrawingEnabled: Boolean = false,
): PointerRole =
    when (toolType) {
        MotionEvent.TOOL_TYPE_STYLUS -> PointerRole.Pen
        MotionEvent.TOOL_TYPE_ERASER -> PointerRole.Eraser
        MotionEvent.TOOL_TYPE_FINGER -> if (fingerDrawingEnabled) PointerRole.Pen else PointerRole.Finger
        MotionEvent.TOOL_TYPE_MOUSE -> PointerRole.Pen
        else -> PointerRole.Rejected
    }

/** Keyboard-style modifiers that fingers or the on-screen modifier strip can hold (INP-06). */
data class Modifiers(
    /** Constrain angles to 45°, keep aspect ratio, add to selection. */
    val shift: Boolean = false,
    /** Duplicate while dragging, draw from center. */
    val alt: Boolean = false,
) {
    companion object {
        val None = Modifiers()

        /** One held finger = Shift, two or more held fingers = Alt (DESIGN §4.1). */
        fun fromHeldFingers(count: Int): Modifiers =
            when {
                count <= 0 -> None
                count == 1 -> Modifiers(shift = true)
                else -> Modifiers(alt = true)
            }
    }
}
