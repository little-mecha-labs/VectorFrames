package com.littlemechalabs.vectorframes.library.wireframe

import com.littlemechalabs.vectorframes.core.geometry.Affine
import com.littlemechalabs.vectorframes.core.geometry.Vec2
import com.littlemechalabs.vectorframes.core.geometry.VectorNetwork
import com.littlemechalabs.vectorframes.core.model.AddNode
import com.littlemechalabs.vectorframes.core.model.Batch
import com.littlemechalabs.vectorframes.core.model.Color
import com.littlemechalabs.vectorframes.core.model.Command
import com.littlemechalabs.vectorframes.core.model.Document
import com.littlemechalabs.vectorframes.core.model.GroupNode
import com.littlemechalabs.vectorframes.core.model.Node
import com.littlemechalabs.vectorframes.core.model.NodeId
import com.littlemechalabs.vectorframes.core.model.Paint
import com.littlemechalabs.vectorframes.core.model.PathNode
import com.littlemechalabs.vectorframes.core.model.ShapeNode
import com.littlemechalabs.vectorframes.core.model.ShapeSpec
import com.littlemechalabs.vectorframes.core.model.Stroke
import com.littlemechalabs.vectorframes.core.model.TextNode

/**
 * Built-in wireframe kit (WF-02). Each item builds a small group of plain layers in a neutral
 * grey lo-fi style. This first cut covers the most common items; the full list in WF-02 is
 * tracked as M2 work.
 */
enum class WireframeItem(
    val displayName: String,
    val width: Double,
    val height: Double,
) {
    Button("Button", 120.0, 48.0),
    TextField("Text field", 280.0, 56.0),
    ImagePlaceholder("Image", 160.0, 120.0),
    Avatar("Avatar", 48.0, 48.0),
    ;

    /** Command that inserts this item at [position] inside [parent], as one undo step. */
    fun insert(
        parent: Document.Parent,
        position: Vec2,
        newId: () -> NodeId = NodeId::random,
    ): Command {
        val parts = parts(newId)
        val group =
            GroupNode(
                id = newId(),
                name = displayName,
                transform = Affine.translate(position.x, position.y),
            )
        val groupParent = Document.Parent.OfNode(group.id)
        return Batch(
            label = "Add $displayName",
            commands = listOf(AddNode(group, parent)) + parts.map { AddNode(it, groupParent) },
        )
    }

    private fun parts(newId: () -> NodeId): List<Node> =
        when (this) {
            Button -> {
                listOf(
                    box(newId(), "Background", cornerRadius = 8.0),
                    label(newId(), "Button", Vec2(24.0, 14.0)),
                )
            }

            TextField -> {
                listOf(
                    box(newId(), "Outline", cornerRadius = 4.0, fill = Color.White),
                    label(newId(), "Placeholder", Vec2(16.0, 18.0), color = Grey),
                )
            }

            ImagePlaceholder -> {
                listOf(
                    box(newId(), "Frame"),
                    cross(newId()),
                )
            }

            Avatar -> {
                listOf(
                    ShapeNode(
                        id = newId(),
                        name = "Circle",
                        shape = ShapeSpec.Ellipse(width, height),
                        fills = listOf(Paint.Solid(LightGrey)),
                    ),
                )
            }
        }

    private fun box(
        id: NodeId,
        name: String,
        cornerRadius: Double = 0.0,
        fill: Color = LightGrey,
    ) = ShapeNode(
        id = id,
        name = name,
        shape = ShapeSpec.Rectangle(width, height, List(CORNERS) { cornerRadius }),
        fills = listOf(Paint.Solid(fill)),
        stroke = Stroke(Paint.Solid(Grey)),
    )

    private fun label(
        id: NodeId,
        text: String,
        at: Vec2,
        color: Color = DarkGrey,
    ) = TextNode(id = id, name = text, text = text, fill = Paint.Solid(color), transform = Affine.translate(at.x, at.y))

    private fun cross(id: NodeId) =
        PathNode(
            id = id,
            name = "Cross",
            network =
                VectorNetwork(
                    vertices = listOf(Vec2.Zero, Vec2(width, height), Vec2(width, 0.0), Vec2(0.0, height)),
                    segments =
                        listOf(
                            VectorNetwork.Segment(0, 1),
                            VectorNetwork.Segment(2, 3),
                        ),
                ),
            stroke = Stroke(Paint.Solid(Grey)),
        )

    private companion object {
        const val CORNERS = 4
        val LightGrey = Color(0xFFE0E0E0)
        val Grey = Color(0xFF9E9E9E)
        val DarkGrey = Color(0xFF424242)
    }
}
