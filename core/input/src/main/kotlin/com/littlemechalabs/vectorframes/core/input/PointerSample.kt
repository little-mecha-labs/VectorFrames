package com.littlemechalabs.vectorframes.core.input

import com.littlemechalabs.vectorframes.core.geometry.Vec2

/** One reading of one pointer, in screen pixels. Platform-independent so routing logic is JVM-testable. */
data class PointerSample(
    val pointerId: Int,
    val role: PointerRole,
    val position: Vec2,
    val timeMillis: Long,
    val pressure: Float = 1f,
    /** Pen tilt from perpendicular, radians (0 when unknown). */
    val tilt: Float = 0f,
    /** Touch-major axis in pixels; large contacts are palms. */
    val touchMajor: Float = 0f,
)

/** A point of a pen stroke, in document and screen coordinates. */
data class PenPoint(
    val document: Vec2,
    val screen: Vec2,
    val pressure: Float,
    val tilt: Float,
    val timeMillis: Long,
)

data class PenEvent(
    val phase: Phase,
    /** New points since the last event, oldest first (includes historical samples). */
    val points: List<PenPoint>,
    val modifiers: Modifiers,
    /** True for the pen's eraser end or eraser mode. */
    val eraser: Boolean,
) {
    enum class Phase { Down, Move, Up, Cancel }
}
