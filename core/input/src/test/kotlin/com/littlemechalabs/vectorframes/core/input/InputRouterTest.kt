package com.littlemechalabs.vectorframes.core.input

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isCloseTo
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isTrue
import com.littlemechalabs.vectorframes.core.geometry.Affine
import com.littlemechalabs.vectorframes.core.geometry.Vec2
import com.littlemechalabs.vectorframes.core.geometry.Viewport
import org.junit.Test

class InputRouterTest {
    private class Recorder : InputListener {
        val pen = mutableListOf<PenEvent>()
        val viewports = mutableListOf<Viewport>()
        val modifiers = mutableListOf<Modifiers>()
        val hovers = mutableListOf<Vec2?>()
        var undos = 0
        var redos = 0

        override fun onPen(event: PenEvent) {
            pen += event
        }

        override fun onHover(document: Vec2?) {
            hovers += document
        }

        override fun onViewportChanged(viewport: Viewport) {
            viewports += viewport
        }

        override fun onModifiersChanged(modifiers: Modifiers) {
            this.modifiers += modifiers
        }

        override fun onUndoGesture() {
            undos++
        }

        override fun onRedoGesture() {
            redos++
        }
    }

    private val recorder = Recorder()
    private val router =
        InputRouter(recorder, PalmRejection(maxFingerSizePx = 60f, penExclusionRadiusPx = 80f))

    private fun pen(
        x: Double,
        y: Double,
        t: Long = 0,
        id: Int = 0,
    ) = PointerSample(id, PointerRole.Pen, Vec2(x, y), t, pressure = 0.5f)

    private fun finger(
        id: Int,
        x: Double,
        y: Double,
        t: Long = 0,
        size: Float = 20f,
    ) = PointerSample(id, PointerRole.Finger, Vec2(x, y), t, touchMajor = size)

    @Test
    fun pen_strokes_are_reported_in_document_coordinates() {
        router.viewport = Viewport(Affine.translate(100.0, 0.0) * Affine.scale(2.0))
        router.down(pen(100.0, 0.0))
        router.move(listOf(pen(110.0, 0.0, 5), pen(120.0, 0.0, 10)))
        router.up(pen(120.0, 0.0, 15))

        assertThat(recorder.pen.map { it.phase })
            .containsExactly(PenEvent.Phase.Down, PenEvent.Phase.Move, PenEvent.Phase.Up)
        assertThat(recorder.pen[1].points.map { it.document })
            .containsExactly(Vec2(5.0, 0.0), Vec2(10.0, 0.0))
        assertThat(
            recorder.pen[0]
                .points
                .single()
                .pressure,
        ).isEqualTo(0.5f)
    }

    @Test
    fun eraser_end_is_flagged() {
        router.down(PointerSample(0, PointerRole.Eraser, Vec2.Zero, 0))
        assertThat(recorder.pen.single().eraser).isTrue()
    }

    @Test
    fun two_fingers_pan_and_zoom_the_canvas() {
        router.down(finger(1, 0.0, 0.0))
        router.down(finger(2, 100.0, 0.0))
        router.move(listOf(finger(1, 10.0, 10.0, 50), finger(2, 210.0, 10.0, 50)))

        val viewport = recorder.viewports.last()
        assertThat(viewport.zoom).isCloseTo(2.0, 1e-9)
        assertThat(viewport.toScreen(Vec2.Zero)).isEqualTo(Vec2(10.0, 10.0))
        assertThat(router.viewport).isEqualTo(viewport)
        assertThat(recorder.pen).isEmpty()
    }

    @Test
    fun fingers_held_during_a_stroke_are_modifiers_not_gestures() {
        router.down(pen(500.0, 500.0))
        router.down(finger(1, 100.0, 100.0))
        router.move(listOf(pen(520.0, 500.0, 5)))
        assertThat(recorder.pen.last().modifiers).isEqualTo(Modifiers(shift = true))

        router.down(finger(2, 150.0, 100.0))
        router.move(listOf(finger(1, 300.0, 300.0, 10), finger(2, 400.0, 300.0, 10), pen(540.0, 500.0, 10)))
        assertThat(recorder.pen.last().modifiers).isEqualTo(Modifiers(alt = true))
        assertThat(recorder.viewports).isEmpty()
    }

    @Test
    fun strip_modifiers_combine_with_finger_modifiers() {
        router.stripModifiers = Modifiers(alt = true)
        router.down(finger(1, 100.0, 100.0))
        assertThat(router.modifiers).isEqualTo(Modifiers(shift = true, alt = true))
        assertThat(recorder.modifiers.last()).isEqualTo(Modifiers(shift = true, alt = true))
    }

    @Test
    fun two_and_three_finger_taps_undo_and_redo() {
        router.down(finger(1, 0.0, 0.0, 0))
        router.down(finger(2, 50.0, 0.0, 10))
        router.up(finger(1, 0.0, 0.0, 100))
        router.up(finger(2, 50.0, 0.0, 120))
        assertThat(recorder.undos).isEqualTo(1)

        router.down(finger(1, 0.0, 0.0, 1000))
        router.down(finger(2, 50.0, 0.0, 1010))
        router.down(finger(3, 100.0, 0.0, 1020))
        listOf(1, 2, 3).forEach { router.up(finger(it, 0.0, 0.0, 1100)) }
        assertThat(recorder.redos).isEqualTo(1)
    }

    @Test
    fun slow_or_moving_taps_do_nothing() {
        router.down(finger(1, 0.0, 0.0, 0))
        router.down(finger(2, 50.0, 0.0, 0))
        router.up(finger(1, 0.0, 0.0, 900))
        router.up(finger(2, 50.0, 0.0, 900))

        router.down(finger(1, 0.0, 0.0, 2000))
        router.down(finger(2, 50.0, 0.0, 2000))
        router.move(listOf(finger(1, 100.0, 0.0, 2050), finger(2, 150.0, 0.0, 2050)))
        router.up(finger(1, 100.0, 0.0, 2100))
        router.up(finger(2, 150.0, 0.0, 2100))
        assertThat(recorder.undos).isEqualTo(0)
    }

    @Test
    fun resting_palm_near_the_pen_is_ignored() {
        router.down(pen(500.0, 500.0, 0))
        // Below-right of the pen for a right-handed user: palm.
        router.down(finger(1, 650.0, 700.0, 10))
        router.move(listOf(finger(1, 700.0, 750.0, 20), pen(510.0, 500.0, 20)))
        assertThat(recorder.pen.last().modifiers).isEqualTo(Modifiers.None)

        // A large contact is a palm even far from the pen.
        router.down(finger(2, 0.0, 0.0, 30, size = 200f))
        assertThat(router.modifiers).isEqualTo(Modifiers.None)
    }

    @Test
    fun cancelled_pen_stroke_is_reported_as_cancel() {
        router.down(pen(0.0, 0.0))
        router.up(pen(0.0, 0.0, 5), cancelled = true)
        assertThat(recorder.pen.last().phase).isEqualTo(PenEvent.Phase.Cancel)
    }

    @Test
    fun hover_reports_document_position_and_exit() {
        router.viewport = Viewport(Affine.scale(2.0))
        router.hover(pen(20.0, 40.0))
        router.hover(null)
        assertThat(recorder.hovers).containsExactly(Vec2(10.0, 20.0), null)
    }

    @Test
    fun pen_down_ends_a_canvas_gesture() {
        router.down(finger(1, 0.0, 0.0))
        router.down(finger(2, 100.0, 0.0))
        router.down(pen(500.0, 100.0, 5))
        router.move(listOf(finger(1, 50.0, 50.0, 10), finger(2, 300.0, 50.0, 10)))
        assertThat(recorder.viewports).isEmpty()
        assertThat(router.modifiers).isEqualTo(Modifiers(alt = true))
    }

    @Test
    fun fingers_left_down_after_a_stroke_can_pan_again() {
        router.down(finger(1, 0.0, 0.0))
        router.down(finger(2, 100.0, 0.0))
        router.down(pen(500.0, 100.0, 5))
        router.up(pen(500.0, 100.0, 10))
        router.move(listOf(finger(1, 20.0, 0.0, 20), finger(2, 120.0, 0.0, 20)))
        assertThat(recorder.viewports.last().toScreen(Vec2.Zero)).isEqualTo(Vec2(20.0, 0.0))
    }
}
