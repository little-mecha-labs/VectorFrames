package com.littlemechalabs.vectorframes.core.model

import com.littlemechalabs.vectorframes.core.geometry.Affine
import com.littlemechalabs.vectorframes.core.geometry.VectorNetwork
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * A layer in the document. Nodes live in a flat map keyed by [NodeId] (DESIGN §7.4); containers
 * hold the ids of their children in z-order (first = bottom).
 */
@Serializable
sealed interface Node {
    val id: NodeId
    val name: String
    val transform: Affine
    val visible: Boolean
    val locked: Boolean
    val opacity: Float

    fun withTransform(transform: Affine): Node

    fun withName(name: String): Node
}

/** A node that contains other nodes. */
sealed interface ContainerNode : Node {
    val children: List<NodeId>

    fun withChildren(children: List<NodeId>): ContainerNode
}

@Serializable
@SerialName("frame")
data class FrameNode(
    override val id: NodeId,
    override val name: String,
    val width: Double,
    val height: Double,
    val fills: List<Paint> = listOf(Paint.Solid(Color.White)),
    val clipContent: Boolean = true,
    override val children: List<NodeId> = emptyList(),
    override val transform: Affine = Affine.Identity,
    override val visible: Boolean = true,
    override val locked: Boolean = false,
    override val opacity: Float = 1f,
) : ContainerNode {
    override fun withTransform(transform: Affine) = copy(transform = transform)

    override fun withName(name: String) = copy(name = name)

    override fun withChildren(children: List<NodeId>) = copy(children = children)
}

@Serializable
@SerialName("group")
data class GroupNode(
    override val id: NodeId,
    override val name: String,
    override val children: List<NodeId> = emptyList(),
    override val transform: Affine = Affine.Identity,
    override val visible: Boolean = true,
    override val locked: Boolean = false,
    override val opacity: Float = 1f,
) : ContainerNode {
    override fun withTransform(transform: Affine) = copy(transform = transform)

    override fun withName(name: String) = copy(name = name)

    override fun withChildren(children: List<NodeId>) = copy(children = children)
}

@Serializable
sealed interface ShapeSpec {
    @Serializable
    @SerialName("rectangle")
    data class Rectangle(
        val width: Double,
        val height: Double,
        /** Corner radii: top-left, top-right, bottom-right, bottom-left. */
        val cornerRadii: List<Double> = listOf(0.0, 0.0, 0.0, 0.0),
    ) : ShapeSpec

    @Serializable
    @SerialName("ellipse")
    data class Ellipse(
        val width: Double,
        val height: Double,
    ) : ShapeSpec
}

@Serializable
@SerialName("shape")
data class ShapeNode(
    override val id: NodeId,
    override val name: String,
    val shape: ShapeSpec,
    val fills: List<Paint> = emptyList(),
    val stroke: Stroke? = null,
    override val transform: Affine = Affine.Identity,
    override val visible: Boolean = true,
    override val locked: Boolean = false,
    override val opacity: Float = 1f,
) : Node {
    override fun withTransform(transform: Affine) = copy(transform = transform)

    override fun withName(name: String) = copy(name = name)
}

@Serializable
@SerialName("path")
data class PathNode(
    override val id: NodeId,
    override val name: String,
    val network: VectorNetwork,
    val fills: List<Paint> = emptyList(),
    val stroke: Stroke? = Stroke(Paint.Solid(Color.Black)),
    override val transform: Affine = Affine.Identity,
    override val visible: Boolean = true,
    override val locked: Boolean = false,
    override val opacity: Float = 1f,
) : Node {
    override fun withTransform(transform: Affine) = copy(transform = transform)

    override fun withName(name: String) = copy(name = name)
}

@Serializable
@SerialName("text")
data class TextNode(
    override val id: NodeId,
    override val name: String,
    val text: String,
    val fontFamily: String = "sans-serif",
    val fontSize: Double = 16.0,
    val fill: Paint = Paint.Solid(Color.Black),
    /** Null = auto width (point text); otherwise a fixed-width text box. */
    val boxWidth: Double? = null,
    override val transform: Affine = Affine.Identity,
    override val visible: Boolean = true,
    override val locked: Boolean = false,
    override val opacity: Float = 1f,
) : Node {
    override fun withTransform(transform: Affine) = copy(transform = transform)

    override fun withName(name: String) = copy(name = name)
}
