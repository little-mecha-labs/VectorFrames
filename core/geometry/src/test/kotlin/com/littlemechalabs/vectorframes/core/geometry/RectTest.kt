package com.littlemechalabs.vectorframes.core.geometry

import assertk.assertFailure
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNull
import assertk.assertions.isTrue
import org.junit.jupiter.api.Test

class RectTest {
    private val rect = Rect(0.0, 0.0, 10.0, 20.0)

    @Test
    fun `size and center`() {
        assertThat(rect.width).isEqualTo(10.0)
        assertThat(rect.height).isEqualTo(20.0)
        assertThat(rect.center).isEqualTo(Vec2(5.0, 10.0))
    }

    @Test
    fun `contains and intersects`() {
        assertThat(Vec2(5.0, 5.0) in rect).isTrue()
        assertThat(Vec2(11.0, 5.0) in rect).isFalse()
        assertThat(rect.intersects(Rect(9.0, 19.0, 30.0, 30.0))).isTrue()
        assertThat(rect.intersects(Rect(11.0, 0.0, 12.0, 1.0))).isFalse()
    }

    @Test
    fun `union and inflate`() {
        assertThat(rect.union(Rect(-5.0, 5.0, 2.0, 30.0))).isEqualTo(Rect(-5.0, 0.0, 10.0, 30.0))
        assertThat(rect.inflate(1.0)).isEqualTo(Rect(-1.0, -1.0, 11.0, 21.0))
    }

    @Test
    fun `from points`() {
        assertThat(Rect.fromPoints(emptyList())).isNull()
        assertThat(Rect.fromPoints(listOf(Vec2(3.0, 1.0), Vec2(-1.0, 4.0))))
            .isEqualTo(Rect(-1.0, 1.0, 3.0, 4.0))
        assertThat(Rect.ofSize(Vec2(1.0, 2.0), 3.0, 4.0)).isEqualTo(Rect(1.0, 2.0, 4.0, 6.0))
    }

    @Test
    fun `rejects inverted rect`() {
        assertFailure { Rect(10.0, 0.0, 0.0, 1.0) }
    }
}
