package com.littlemechalabs.vectorframes.core.geometry

import assertk.assertThat
import assertk.assertions.isCloseTo
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isTrue
import org.junit.jupiter.api.Test

class HitGeometryTest {
    private val corners = listOf(Vec2(0.0, 0.0), Vec2(100.0, 0.0), Vec2(100.0, 100.0), Vec2(0.0, 100.0))
    private val square = VectorNetwork.polyline(corners, closed = true)

    @Test
    fun `distance to segments, vertices and empty networks`() {
        assertThat(Vec2(50.0, 10.0).distanceToSegment(Vec2.Zero, Vec2(100.0, 0.0))).isEqualTo(10.0)
        assertThat(Vec2(-30.0, 40.0).distanceToSegment(Vec2.Zero, Vec2(100.0, 0.0))).isEqualTo(50.0)
        assertThat(Vec2(3.0, 4.0).distanceToSegment(Vec2.Zero, Vec2.Zero)).isEqualTo(5.0)
        assertThat(square.distanceTo(Vec2(50.0, 50.0))).isCloseTo(50.0, 1e-9)
        assertThat(VectorNetwork(vertices = listOf(Vec2.Zero)).distanceTo(Vec2(0.0, 2.0))).isEqualTo(2.0)
        assertThat(VectorNetwork().distanceTo(Vec2.Zero)).isEqualTo(Double.POSITIVE_INFINITY)
    }

    @Test
    fun `curved segments are measured along the curve`() {
        val arch =
            VectorNetwork(
                vertices = listOf(Vec2.Zero, Vec2(100.0, 0.0)),
                segments =
                    listOf(
                        VectorNetwork.Segment(0, 1, startHandle = Vec2(0.0, -80.0), endHandle = Vec2(0.0, -80.0)),
                    ),
            )
        // The arch peaks at y = -60; its chord is far from that point.
        assertThat(arch.distanceTo(Vec2(50.0, -60.0))).isCloseTo(0.0, 0.5)
    }

    @Test
    fun `region containment with both fill rules`() {
        assertThat(square.regionContains(Vec2(50.0, 50.0))).isTrue()
        assertThat(square.regionContains(Vec2(150.0, 50.0))).isFalse()
        assertThat(VectorNetwork.polyline(square.vertices).regionContains(Vec2(50.0, 50.0))).isFalse()

        // Outer square with an inner square hole, even-odd.
        val vertices =
            listOf(
                Vec2(0.0, 0.0),
                Vec2(100.0, 0.0),
                Vec2(100.0, 100.0),
                Vec2(0.0, 100.0),
                Vec2(25.0, 25.0),
                Vec2(75.0, 25.0),
                Vec2(75.0, 75.0),
                Vec2(25.0, 75.0),
            )
        val outer = (0 until 4).map { VectorNetwork.Segment(it, (it + 1) % 4) }
        val inner = (0 until 4).map { VectorNetwork.Segment(4 + it, 4 + (it + 1) % 4) }
        val segments = outer + inner
        val ring =
            VectorNetwork(
                vertices,
                segments,
                listOf(
                    VectorNetwork.Region(
                        listOf(listOf(0, 1, 2, 3), listOf(4, 5, 6, 7)),
                        VectorNetwork.FillRule.EvenOdd,
                    ),
                ),
            )
        assertThat(ring.regionContains(Vec2(10.0, 50.0))).isTrue()
        assertThat(ring.regionContains(Vec2(50.0, 50.0))).isFalse()
    }
}
