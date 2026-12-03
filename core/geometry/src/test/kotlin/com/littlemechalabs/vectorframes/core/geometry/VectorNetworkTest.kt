package com.littlemechalabs.vectorframes.core.geometry

import assertk.assertFailure
import assertk.assertThat
import assertk.assertions.hasSize
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNull
import assertk.assertions.isTrue
import org.junit.jupiter.api.Test

class VectorNetworkTest {
    private val square =
        VectorNetwork.polyline(
            listOf(Vec2(0.0, 0.0), Vec2(10.0, 0.0), Vec2(10.0, 10.0), Vec2(0.0, 10.0)),
            closed = true,
        )

    @Test
    fun `closed polyline makes one filled region`() {
        assertThat(square.segments).hasSize(4)
        assertThat(square.regions).hasSize(1)
        assertThat(square.isSimplePath).isTrue()
        assertThat(square.bounds()).isEqualTo(Rect(0.0, 0.0, 10.0, 10.0))
    }

    @Test
    fun `open polyline has no region`() {
        val line = VectorNetwork.polyline(listOf(Vec2.Zero, Vec2(5.0, 5.0)))
        assertThat(line.segments).hasSize(1)
        assertThat(line.regions).hasSize(0)
    }

    @Test
    fun `a vertex joining three segments is a true network`() {
        // A "T" shape: centre vertex 0 connects to three others.
        val t =
            VectorNetwork(
                vertices = listOf(Vec2(5.0, 5.0), Vec2(0.0, 0.0), Vec2(10.0, 0.0), Vec2(5.0, 10.0)),
                segments =
                    listOf(
                        VectorNetwork.Segment(0, 1),
                        VectorNetwork.Segment(0, 2),
                        VectorNetwork.Segment(0, 3),
                    ),
            )
        assertThat(t.degreeOf(0)).isEqualTo(3)
        assertThat(t.isSimplePath).isFalse()
    }

    @Test
    fun `handles move with their vertex and follow transforms`() {
        val curved =
            VectorNetwork(
                vertices = listOf(Vec2.Zero, Vec2(10.0, 0.0)),
                segments =
                    listOf(
                        VectorNetwork.Segment(0, 1, startHandle = Vec2(0.0, 5.0), endHandle = Vec2(0.0, 5.0)),
                    ),
            )
        val moved = curved.moveVertex(0, Vec2(2.0, 0.0))
        assertThat(moved.curveOf(0).p1).isEqualTo(Vec2(2.0, 5.0))

        val scaled = curved.transformed(Affine.translate(1.0, 1.0) * Affine.scale(2.0))
        assertThat(scaled.vertices[1]).isEqualTo(Vec2(21.0, 1.0))
        assertThat(scaled.segments[0].startHandle).isEqualTo(Vec2(0.0, 10.0))
    }

    @Test
    fun `empty network has no bounds`() {
        assertThat(VectorNetwork().bounds()).isNull()
    }

    @Test
    fun `segments must reference existing vertices`() {
        assertFailure { VectorNetwork(vertices = listOf(Vec2.Zero), segments = listOf(VectorNetwork.Segment(0, 1))) }
    }
}

class RegionContoursTest {
    @Test
    fun `loops with mixed segment directions chain into one closed contour`() {
        // Triangle 0→1, 2→1 (reversed), 2→0.
        val network =
            VectorNetwork(
                vertices = listOf(Vec2(0.0, 0.0), Vec2(10.0, 0.0), Vec2(5.0, 10.0)),
                segments =
                    listOf(
                        VectorNetwork.Segment(0, 1),
                        VectorNetwork.Segment(2, 1),
                        VectorNetwork.Segment(2, 0),
                    ),
                regions = listOf(VectorNetwork.Region(listOf(listOf(0, 1, 2)), VectorNetwork.FillRule.EvenOdd)),
            )
        val region = network.regionContours().single()
        assertThat(region.fillRule).isEqualTo(VectorNetwork.FillRule.EvenOdd)
        val contour = region.contours.single()
        assertThat(contour.map { it.p0 }).isEqualTo(listOf(Vec2(0.0, 0.0), Vec2(10.0, 0.0), Vec2(5.0, 10.0)))
        // Each curve ends where the next starts, and the last returns to the start.
        contour.zipWithNext().forEach { (a, b) -> assertThat(a.p3).isEqualTo(b.p0) }
        assertThat(contour.last().p3).isEqualTo(contour.first().p0)
    }

    @Test
    fun `first segment is flipped when needed and broken loops are skipped`() {
        val network =
            VectorNetwork(
                vertices = listOf(Vec2(0.0, 0.0), Vec2(10.0, 0.0), Vec2(5.0, 10.0), Vec2(50.0, 50.0)),
                segments =
                    listOf(
                        VectorNetwork.Segment(1, 0),
                        VectorNetwork.Segment(1, 2),
                        VectorNetwork.Segment(2, 0),
                        VectorNetwork.Segment(3, 3),
                    ),
                regions = listOf(VectorNetwork.Region(listOf(listOf(0, 1, 2), listOf(0, 3)))),
            )
        val contours = network.regionContours().single().contours
        assertThat(contours).hasSize(1)
        assertThat(contours.single().first().p0).isEqualTo(Vec2(0.0, 0.0))
        assertThat(VectorNetwork().regionContours()).hasSize(0)
    }
}
