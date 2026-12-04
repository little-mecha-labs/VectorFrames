package com.littlemechalabs.vectorframes.core.input

import com.littlemechalabs.vectorframes.core.geometry.Vec2
import com.littlemechalabs.vectorframes.core.geometry.Viewport

/** What the router produces. The canvas view forwards these to the editor. */
interface InputListener {
    fun onPen(event: PenEvent) {}

    /** Pen hovering at [document] (null when the pen leaves hover range). */
    fun onHover(document: Vec2?) {}

    fun onViewportChanged(viewport: Viewport) {}

    fun onModifiersChanged(modifiers: Modifiers) {}

    fun onUndoGesture() {}

    fun onRedoGesture() {}
}

/**
 * Routes pen and finger input (INP-01, INP-02, INP-06, DESIGN §4.1–4.2):
 * - The pen (and eraser) drives tools; strokes are reported in document coordinates.
 * - Two fingers pan, zoom and rotate the canvas, unless the pen is down.
 * - Fingers held while the pen is in use are modifiers: one = Shift, two = Alt.
 * - Two- and three-finger taps are undo and redo.
 * - Palm contacts are ignored for the rest of their touch.
 */
class InputRouter(
    private val listener: InputListener,
    private val palmRejection: PalmRejection,
    var viewport: Viewport = Viewport(),
    var rightHanded: Boolean = true,
    var allowRotation: Boolean = true,
) {
    /** Modifiers held on the on-screen modifier strip; combined with finger modifiers. */
    var stripModifiers: Modifiers = Modifiers.None
        set(value) {
            field = value
            publishModifiers()
        }

    val modifiers: Modifiers
        get() {
            val fingers = if (gesture != null) Modifiers.None else Modifiers.fromHeldFingers(fingers.size)
            return Modifiers(shift = fingers.shift || stripModifiers.shift, alt = fingers.alt || stripModifiers.alt)
        }

    private class Finger(
        val start: Vec2,
        var current: Vec2,
    )

    private class Gesture(
        val first: Int,
        val second: Int,
        val a0: Vec2,
        val b0: Vec2,
        val startViewport: Viewport,
    )

    private class Tap(
        val startMillis: Long,
    ) {
        var maxFingers = 0
        var valid = true
    }

    private val fingers = linkedMapOf<Int, Finger>()
    private val rejected = mutableSetOf<Int>()
    private var penId: Int? = null
    private var penIsEraser = false
    private var lastPenPosition: Vec2? = null
    private var lastPenMillis = Long.MIN_VALUE / 2
    private var gesture: Gesture? = null
    private var tap: Tap? = null
    private var lastModifiers = Modifiers.None

    fun down(sample: PointerSample) {
        when (sample.role) {
            PointerRole.Rejected -> rejected += sample.pointerId
            PointerRole.Pen, PointerRole.Eraser -> penDown(sample)
            PointerRole.Finger -> fingerDown(sample)
        }
        publishModifiers()
    }

    /** Samples for any pointers that moved, oldest first (historical samples included). */
    fun move(samples: List<PointerSample>) {
        val penPoints = mutableListOf<PenPoint>()
        for (sample in samples) {
            val id = sample.pointerId
            when {
                id == penId -> {
                    penPoints += penPoint(sample)
                    notePen(sample)
                }

                id in fingers -> {
                    val finger = fingers.getValue(id)
                    finger.current = sample.position
                    if (finger.current.distanceTo(finger.start) > TAP_SLOP_PX) tap?.valid = false
                }
            }
        }
        if (penPoints.isNotEmpty()) emitPen(PenEvent.Phase.Move, penPoints)
        updateGesture()
    }

    fun up(
        sample: PointerSample,
        cancelled: Boolean = false,
    ) {
        val id = sample.pointerId
        when {
            id in rejected -> {
                rejected -= id
            }

            id == penId -> {
                notePen(sample)
                emitPen(if (cancelled) PenEvent.Phase.Cancel else PenEvent.Phase.Up, listOf(penPoint(sample)))
                penId = null
                // Fingers still resting on the screen go back to steering the canvas.
                if (fingers.size >= 2) startGesture()
            }

            id in fingers -> {
                fingerUp(id, sample.timeMillis, cancelled)
            }
        }
        publishModifiers()
    }

    /** Pen hover (INP-04); pass null when the pen leaves hover range. */
    fun hover(sample: PointerSample?) {
        if (sample == null) {
            listener.onHover(null)
            return
        }
        notePen(sample)
        listener.onHover(viewport.toDocument(sample.position))
    }

    private fun penDown(sample: PointerSample) {
        // The pen takes over: an ongoing canvas gesture ends and held fingers become modifiers.
        gesture = null
        tap?.valid = false
        penId = sample.pointerId
        penIsEraser = sample.role == PointerRole.Eraser
        notePen(sample)
        emitPen(PenEvent.Phase.Down, listOf(penPoint(sample)))
    }

    private fun fingerDown(sample: PointerSample) {
        if (isPalm(sample)) {
            rejected += sample.pointerId
            return
        }
        fingers[sample.pointerId] = Finger(sample.position, sample.position)
        if (penId == null) {
            val currentTap = tap ?: Tap(sample.timeMillis).also { tap = it }
            currentTap.maxFingers = maxOf(currentTap.maxFingers, fingers.size)
            if (gesture == null && fingers.size >= 2) startGesture()
        } else {
            tap?.valid = false
        }
    }

    private fun fingerUp(
        id: Int,
        timeMillis: Long,
        cancelled: Boolean,
    ) {
        fingers.remove(id)
        if (cancelled) tap?.valid = false
        val current = gesture
        if (current != null && (id == current.first || id == current.second)) {
            gesture = null
            if (fingers.size >= 2 && penId == null) startGesture()
        }
        if (fingers.isEmpty()) {
            finishTap(timeMillis)
            gesture = null
        }
    }

    private fun finishTap(endMillis: Long) {
        val finished = tap ?: return
        tap = null
        if (!finished.valid || endMillis - finished.startMillis > TAP_TIMEOUT_MS) return
        when (finished.maxFingers) {
            UNDO_FINGERS -> listener.onUndoGesture()
            REDO_FINGERS -> listener.onRedoGesture()
        }
    }

    private fun startGesture() {
        val (first, second) = fingers.keys.take(2)
        gesture = Gesture(first, second, fingers.getValue(first).current, fingers.getValue(second).current, viewport)
    }

    private fun updateGesture() {
        val current = gesture ?: return
        val a1 = fingers[current.first]?.current ?: return
        val b1 = fingers[current.second]?.current ?: return
        val next = current.startViewport.afterGesture(current.a0, current.b0, a1, b1, allowRotation)
        if (next != viewport) {
            viewport = next
            listener.onViewportChanged(next)
        }
    }

    private fun isPalm(sample: PointerSample): Boolean {
        val penNearby = penId != null || sample.timeMillis - lastPenMillis <= PEN_RECENT_MS
        return palmRejection.isPalm(
            touchMajorPx = sample.touchMajor,
            position = sample.position,
            penPosition = if (penNearby) lastPenPosition else null,
            rightHanded = rightHanded,
        )
    }

    private fun notePen(sample: PointerSample) {
        lastPenPosition = sample.position
        lastPenMillis = sample.timeMillis
    }

    private fun penPoint(sample: PointerSample) =
        PenPoint(viewport.toDocument(sample.position), sample.position, sample.pressure, sample.tilt, sample.timeMillis)

    private fun emitPen(
        phase: PenEvent.Phase,
        points: List<PenPoint>,
    ) = listener.onPen(PenEvent(phase, points, modifiers, penIsEraser))

    private fun publishModifiers() {
        val now = modifiers
        if (now != lastModifiers) {
            lastModifiers = now
            listener.onModifiersChanged(now)
        }
    }

    companion object {
        const val TAP_TIMEOUT_MS = 300L
        const val UNDO_FINGERS = 2
        const val REDO_FINGERS = 3
        const val TAP_SLOP_PX = 24.0

        /** Fingers this soon after pen activity near the pen are treated as the resting hand. */
        const val PEN_RECENT_MS = 600L
    }
}
