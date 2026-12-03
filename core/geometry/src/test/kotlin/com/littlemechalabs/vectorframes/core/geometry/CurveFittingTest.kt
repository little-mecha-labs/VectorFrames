package com.littlemechalabs.vectorframes.core.geometry

import assertk.assertFailure
import assertk.assertThat
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isLessThan
import assertk.assertions.isLessThanOrEqualTo
import org.junit.jupiter.api.Test
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class CurveFittingTest {
    /** Distance from [point] to the nearest of many samples along [curves]. */
    private fun distanceTo(
        curves: List<CubicBezier>,
        point: Vec2,
    ): Double = curves.flatMap { it.flatten(200) }.minOf { it.distanceTo(point) }

    @Test
    fun `points sampled from one cubic fit within tolerance with few segments`() {
        val source = CubicBezier(Vec2(0.0, 0.0), Vec2(30.0, 120.0), Vec2(170.0, -80.0), Vec2(200.0, 40.0))
        val samples = (0..60).map { source.pointAt(it / 60.0) }
        val fitted = CurveFitting.fit(samples, maxError = 1.0)
        assertThat(fitted.size).isLessThanOrEqualTo(2)
        samples.forEach { assertThat(distanceTo(fitted, it)).isLessThan(1.5) }
        assertThat(fitted.first().p0).isEqualTo(samples.first())
        assertThat(fitted.last().p3).isEqualTo(samples.last())
    }

    @Test
    fun `a straight line needs a single segment`() {
        val samples = (0..20).map { Vec2(it * 5.0, it * 2.0) }
        assertThat(CurveFitting.fit(samples, maxError = 0.5).size).isEqualTo(1)
    }

    @Test
    fun `a wobbly hand-drawn circle stays within tolerance and the chain is continuous`() {
        val samples =
            (0..180).map {
                val angle = it / 180.0 * 2 * PI
                val wobble = 1.5 * sin(angle * 13)
                Vec2((100 + wobble) * cos(angle), (100 + wobble) * sin(angle))
            }
        val fitted = CurveFitting.fit(samples, maxError = 4.0)
        samples.forEach { assertThat(distanceTo(fitted, it)).isLessThan(5.0) }
        fitted.zipWithNext().forEach { (a, b) -> assertThat(a.p3).isEqualTo(b.p0) }
        assertThat(fitted.size).isLessThan(16)
    }

    @Test
    fun `duplicates and tiny inputs are handled`() {
        assertThat(CurveFitting.fit(emptyList(), 1.0)).isEmpty()
        assertThat(CurveFitting.fit(listOf(Vec2.Zero, Vec2.Zero), 1.0)).isEmpty()
        val two = CurveFitting.fit(listOf(Vec2.Zero, Vec2.Zero, Vec2(30.0, 0.0)), 1.0)
        assertThat(two.single().p3).isEqualTo(Vec2(30.0, 0.0))
        assertFailure { CurveFitting.fit(listOf(Vec2.Zero, Vec2(1.0, 1.0)), 0.0) }
    }

    @Test
    fun `derivatives match finite differences`() {
        val curve = CubicBezier(Vec2(0.0, 0.0), Vec2(10.0, 40.0), Vec2(60.0, -20.0), Vec2(80.0, 10.0))
        val h = 1e-6
        val t = 0.37
        val numeric = (curve.pointAt(t + h) - curve.pointAt(t - h)) * (1 / (2 * h))
        assertThat(numeric.distanceTo(curve.derivativeAt(t))).isLessThan(1e-4)
        val numericSecond = (curve.derivativeAt(t + h) - curve.derivativeAt(t - h)) * (1 / (2 * h))
        assertThat(numericSecond.distanceTo(curve.secondDerivativeAt(t))).isLessThan(1e-3)
    }
}
