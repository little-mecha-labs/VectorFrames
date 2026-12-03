package com.littlemechalabs.vectorframes.core.geometry

import assertk.assertThat
import assertk.assertions.isCloseTo
import assertk.assertions.isEqualTo
import io.kotest.property.Arb
import io.kotest.property.arbitrary.double
import io.kotest.property.checkAll
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import kotlin.math.PI

class ViewportTest {
    private val eps = 1e-6
    private val coordinate = Arb.double(-2000.0, 2000.0, includeNaNs = false)

    private fun assertClose(
        actual: Vec2,
        expected: Vec2,
        tolerance: Double = eps,
    ) {
        assertThat(actual.x).isCloseTo(expected.x, tolerance)
        assertThat(actual.y).isCloseTo(expected.y, tolerance)
    }

    @Test
    fun `screen and document coordinates round-trip`() =
        runTest {
            val viewport = Viewport(Affine.translate(100.0, 50.0) * Affine.rotate(0.3) * Affine.scale(2.5))
            checkAll(coordinate, coordinate) { x, y ->
                val p = Vec2(x, y)
                assertClose(viewport.toDocument(viewport.toScreen(p)), p, 1e-6)
            }
        }

    @Test
    fun `zoom and rotation are read from the transform`() {
        val viewport = Viewport(Affine.rotate(0.5) * Affine.scale(3.0))
        assertThat(viewport.zoom).isCloseTo(3.0, eps)
        assertThat(viewport.rotation).isCloseTo(0.5, eps)
    }

    @Test
    fun `two fingers moving together pan the canvas`() {
        val next = Viewport().afterGesture(Vec2(0.0, 0.0), Vec2(100.0, 0.0), Vec2(30.0, 40.0), Vec2(130.0, 40.0))
        assertClose(next.toScreen(Vec2.Zero), Vec2(30.0, 40.0))
        assertThat(next.zoom).isCloseTo(1.0, eps)
    }

    @Test
    fun `pinch keeps the document point under the first finger`() =
        runTest {
            val start = Viewport(Affine.translate(20.0, 10.0) * Affine.scale(1.5))
            checkAll(coordinate, coordinate, coordinate, coordinate) { ax, ay, dx, dy ->
                val a0 = Vec2(ax, ay)
                val b0 = a0 + Vec2(200.0, 0.0)
                val a1 = a0 + Vec2(dx / 10, dy / 10)
                // Spread to 1.5×, no rotation, well inside the zoom limits.
                val b1 = a1 + Vec2(300.0, 0.0)
                val underFinger = start.toDocument(a0)
                val next = start.afterGesture(a0, b0, a1, b1)
                assertClose(next.toScreen(underFinger), a1, 1e-6)
                assertThat(next.zoom).isCloseTo(2.25, 1e-9)
            }
        }

    @Test
    fun `zoom is clamped to its limits`() {
        val huge = Viewport().afterGesture(Vec2.Zero, Vec2(1.0, 0.0), Vec2.Zero, Vec2(1000.0, 0.0))
        assertThat(huge.zoom).isCloseTo(Viewport.MAX_ZOOM, eps)
        val tiny = Viewport().zoomedBy(1e-6, Vec2(50.0, 50.0))
        assertThat(tiny.zoom).isCloseTo(Viewport.MIN_ZOOM, eps)
    }

    @Test
    fun `twist rotates and snaps near right angles`() {
        val a0 = Vec2.Zero
        val b0 = Vec2(100.0, 0.0)
        // 30° twist: no snap.
        val thirty = Viewport().afterGesture(a0, b0, a0, Vec2.Zero + Vec2(86.6025, 50.0))
        assertThat(thirty.rotation).isCloseTo(PI / 6, 1e-4)
        // 88° twist: snaps to 90°.
        val almostQuarter = Affine.rotate(Math.toRadians(88.0)).apply(b0)
        assertThat(Viewport().afterGesture(a0, b0, a0, almostQuarter).rotation).isCloseTo(PI / 2, eps)
        // 2° twist: snaps back to 0.
        val small = Affine.rotate(Math.toRadians(2.0)).apply(b0)
        assertThat(Viewport().afterGesture(a0, b0, a0, small).rotation).isCloseTo(0.0, eps)
        // Rotation disabled.
        assertThat(
            Viewport().afterGesture(a0, b0, a0, almostQuarter, allowRotation = false).rotation,
        ).isCloseTo(0.0, eps)
    }

    @Test
    fun `rotation can be reset around a pivot`() {
        val pivot = Vec2(400.0, 300.0)
        val rotated = Viewport(Affine.rotate(0.8) * Affine.scale(2.0))
        val docAtPivot = rotated.toDocument(pivot)
        val reset = rotated.withoutRotation(pivot)
        assertThat(reset.rotation).isCloseTo(0.0, eps)
        assertThat(reset.zoom).isCloseTo(2.0, eps)
        assertClose(reset.toScreen(docAtPivot), pivot)
    }

    @Test
    fun `fit centres the bounds with padding`() {
        val viewport =
            Viewport.fit(
                Rect(0.0, 0.0, 360.0, 800.0),
                screenWidth = 1200.0,
                screenHeight = 900.0,
                padding = 50.0,
            )
        assertThat(viewport.zoom).isCloseTo(1.0, eps)
        assertClose(viewport.toScreen(Vec2(180.0, 400.0)), Vec2(600.0, 450.0))
    }

    @Test
    fun `degenerate gestures fall back to panning`() {
        val next = Viewport().afterGesture(Vec2.Zero, Vec2.Zero, Vec2(5.0, 5.0), Vec2(5.0, 5.0))
        assertThat(next).isEqualTo(Viewport(Affine.translate(5.0, 5.0)))
    }
}
