package com.littlemechalabs.vectorframes.core.geometry

import assertk.assertThat
import assertk.assertions.isCloseTo
import assertk.assertions.isEqualTo
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import io.kotest.property.Arb
import io.kotest.property.arbitrary.double
import io.kotest.property.checkAll
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import kotlin.math.PI

class AffineTest {
    private val tolerance = 1e-9
    private val coordinate = Arb.double(-1e4, 1e4, includeNaNs = false)

    @Test
    fun `identity leaves points unchanged`() {
        assertThat(Affine.Identity.apply(Vec2(3.0, -4.0))).isEqualTo(Vec2(3.0, -4.0))
    }

    @Test
    fun `composition applies right operand first`() {
        val t = Affine.translate(10.0, 0.0) * Affine.scale(2.0)
        assertThat(t.apply(Vec2(1.0, 1.0))).isEqualTo(Vec2(12.0, 2.0))
    }

    @Test
    fun `rotating a quarter turn maps x axis to y axis`() {
        val p = Affine.rotate(PI / 2).apply(Vec2(1.0, 0.0))
        assertThat(p.x).isCloseTo(0.0, tolerance)
        assertThat(p.y).isCloseTo(1.0, tolerance)
    }

    @Test
    fun `singular matrix has no inverse`() {
        assertThat(Affine.scale(0.0, 1.0).inverse()).isNull()
    }

    @Test
    fun `inverse undoes the transform for any point`() =
        runTest {
            val transform =
                Affine.translate(12.5, -3.0) * Affine.rotate(0.7) * Affine.scale(1.5, 0.25)
            val inverse = transform.inverse()
            assertThat(inverse).isNotNull()
            checkAll(coordinate, coordinate) { x, y ->
                val p = Vec2(x, y)
                val back = inverse!!.apply(transform.apply(p))
                assertThat(back.x).isCloseTo(p.x, 1e-6)
                assertThat(back.y).isCloseTo(p.y, 1e-6)
            }
        }
}
