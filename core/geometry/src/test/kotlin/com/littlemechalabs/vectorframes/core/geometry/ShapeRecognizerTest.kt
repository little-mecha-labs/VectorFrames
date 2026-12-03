package com.littlemechalabs.vectorframes.core.geometry

import assertk.assertThat
import assertk.assertions.hasSize
import assertk.assertions.isCloseTo
import assertk.assertions.isInstanceOf
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import org.junit.jupiter.api.Test
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

class ShapeRecognizerTest {
    private val random = Random(42)

    private fun jitter(
        p: Vec2,
        amount: Double = 2.0,
    ) = Vec2(p.x + random.nextDouble(-amount, amount), p.y + random.nextDouble(-amount, amount))

    /** Samples along the polygon [corners] (closed), with hand jitter and a small closing gap. */
    private fun stroke(
        corners: List<Vec2>,
        perEdge: Int = 25,
    ): List<Vec2> {
        val points =
            corners.indices.flatMap { i ->
                val a = corners[i]
                val b = corners[(i + 1) % corners.size]
                (0 until perEdge).map { jitter(lerp(a, b, it.toDouble() / perEdge)) }
            }
        return points + jitter(corners.first() + Vec2(4.0, 3.0))
    }

    @Test
    fun `a wobbly circle becomes an ellipse with matching bounds`() {
        val points =
            (0..120).map {
                val angle = it / 120.0 * 2 * PI
                jitter(Vec2(200 + 80 * cos(angle), 150 + 50 * sin(angle)))
            }
        val shape = ShapeRecognizer.recognize(points)
        assertThat(shape).isNotNull().isInstanceOf(RecognizedShape.Ellipse::class)
        val bounds = (shape as RecognizedShape.Ellipse).bounds
        assertThat(bounds.center.x).isCloseTo(200.0, 4.0)
        assertThat(bounds.width).isCloseTo(160.0, 6.0)
        assertThat(bounds.height).isCloseTo(100.0, 6.0)
    }

    @Test
    fun `a rough axis-aligned box becomes a rectangle`() {
        val shape =
            ShapeRecognizer.recognize(
                stroke(listOf(Vec2(0.0, 0.0), Vec2(200.0, 0.0), Vec2(200.0, 120.0), Vec2(0.0, 120.0))),
            )
        assertThat(shape).isNotNull().isInstanceOf(RecognizedShape.Rectangle::class)
        val bounds = (shape as RecognizedShape.Rectangle).bounds
        assertThat(bounds.width).isCloseTo(200.0, 6.0)
        assertThat(bounds.height).isCloseTo(120.0, 6.0)
    }

    @Test
    fun `a rotated box keeps its rotation as a four-corner polygon`() {
        val rotate = Affine.rotate(PI / 6)
        val corners = listOf(Vec2(0.0, 0.0), Vec2(200.0, 0.0), Vec2(200.0, 120.0), Vec2(0.0, 120.0)).map(rotate::apply)
        val shape = ShapeRecognizer.recognize(stroke(corners))
        assertThat(shape).isNotNull().isInstanceOf(RecognizedShape.Polygon::class)
        assertThat((shape as RecognizedShape.Polygon).vertices).hasSize(4)
    }

    @Test
    fun `a triangle becomes a three-corner polygon`() {
        val shape = ShapeRecognizer.recognize(stroke(listOf(Vec2(0.0, 200.0), Vec2(100.0, 0.0), Vec2(200.0, 200.0))))
        assertThat(shape).isNotNull().isInstanceOf(RecognizedShape.Polygon::class)
        assertThat((shape as RecognizedShape.Polygon).vertices).hasSize(3)
    }

    @Test
    fun `a shaky straight stroke becomes a line`() {
        val points = (0..40).map { jitter(Vec2(it * 7.0, it * 3.0), 1.5) }
        assertThat(ShapeRecognizer.recognize(points)).isNotNull().isInstanceOf(RecognizedShape.Line::class)
    }

    @Test
    fun `open curves and tiny strokes are not shapes`() {
        val arc =
            (0..40).map {
                val a = it / 40.0 * PI
                Vec2(100 * cos(a), 100 * sin(a))
            }
        assertThat(ShapeRecognizer.recognize(arc)).isNull()
        assertThat(ShapeRecognizer.recognize(listOf(Vec2.Zero, Vec2.Zero, Vec2.Zero))).isNull()
        assertThat(ShapeRecognizer.recognize(listOf(Vec2.Zero, Vec2(1.0, 1.0)))).isNull()
    }

    @Test
    fun `a perfect circle is an ellipse, not a box`() {
        val circle =
            (0..60).map {
                val a = it / 60.0 * 2 * PI
                Vec2(80 * cos(a), 80 * sin(a))
            }
        assertThat(ShapeRecognizer.recognize(circle)).isNotNull().isInstanceOf(RecognizedShape.Ellipse::class)
    }
}
