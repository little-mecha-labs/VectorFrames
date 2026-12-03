package com.littlemechalabs.vectorframes.core.model

import com.littlemechalabs.vectorframes.core.geometry.Vec2
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** sRGB color with alpha, stored as 0xAARRGGBB. */
@JvmInline
@Serializable
value class Color(
    val argb: Long,
) {
    init {
        require(argb in 0..MAX_ARGB) { "Color out of range: $argb" }
    }

    companion object {
        private const val MAX_ARGB = 0xFFFFFFFFL
        val Black = Color(0xFF000000)
        val White = Color(0xFFFFFFFF)
        val Transparent = Color(0x00000000)
    }
}

@Serializable
sealed interface Paint {
    val opacity: Float

    @Serializable
    @SerialName("solid")
    data class Solid(
        val color: Color,
        override val opacity: Float = 1f,
    ) : Paint

    @Serializable
    @SerialName("linear")
    data class LinearGradient(
        /** Start and end in the layer's local coordinates. */
        val start: Vec2,
        val end: Vec2,
        val stops: List<GradientStop>,
        override val opacity: Float = 1f,
    ) : Paint
}

@Serializable
data class GradientStop(
    val position: Float,
    val color: Color,
)

@Serializable
data class Stroke(
    val paint: Paint,
    val width: Double = 1.0,
    val align: StrokeAlign = StrokeAlign.Center,
)

enum class StrokeAlign { Inside, Center, Outside }
