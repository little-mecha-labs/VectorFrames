package com.littlemechalabs.vectorframes.core.geometry

import assertk.assertThat
import assertk.assertions.isCloseTo
import assertk.assertions.isEqualTo
import assertk.assertions.isTrue
import io.kotest.property.Arb
import io.kotest.property.arbitrary.double
import io.kotest.property.checkAll
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class CubicBezierTest {
    private val curve = CubicBezier(Vec2(0.0, 0.0), Vec2(0.0, 10.0), Vec2(10.0, 10.0), Vec2(10.0, 0.0))

    @Test
    fun `endpoints are hit at t 0 and 1`() {
        assertThat(curve.pointAt(0.0)).isEqualTo(curve.p0)
        assertThat(curve.pointAt(1.0)).isEqualTo(curve.p3)
    }

    @Test
    fun `symmetric curve peaks at the middle`() {
        assertThat(curve.pointAt(0.5)).isEqualTo(Vec2(5.0, 7.5))
    }

    @Test
    fun `split halves trace the same curve`() =
        runTest {
            checkAll(
                Arb.double(0.05, 0.95, includeNaNs = false),
                Arb.double(0.0, 1.0, includeNaNs = false),
            ) { splitAt, t ->
                val (first, second) = curve.split(splitAt)
                val expected = curve.pointAt(t)
                val actual =
                    if (t <= splitAt) {
                        first.pointAt(t / splitAt)
                    } else {
                        second.pointAt((t - splitAt) / (1 - splitAt))
                    }
                assertThat(actual.x).isCloseTo(expected.x, 1e-9)
                assertThat(actual.y).isCloseTo(expected.y, 1e-9)
            }
        }

    @Test
    fun `flattened points stay inside control bounds`() {
        val bounds = curve.controlBounds()
        assertThat(curve.flatten().all { it in bounds }).isTrue()
    }
}
