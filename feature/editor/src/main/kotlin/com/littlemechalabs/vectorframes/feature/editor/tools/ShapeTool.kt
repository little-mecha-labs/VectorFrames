package com.littlemechalabs.vectorframes.feature.editor.tools

import com.littlemechalabs.vectorframes.core.geometry.Affine
import com.littlemechalabs.vectorframes.core.geometry.Rect
import com.littlemechalabs.vectorframes.core.geometry.Vec2
import com.littlemechalabs.vectorframes.core.input.Modifiers
import com.littlemechalabs.vectorframes.core.input.PenEvent
import com.littlemechalabs.vectorframes.core.model.AddNode
import com.littlemechalabs.vectorframes.core.model.Color
import com.littlemechalabs.vectorframes.core.model.Document
import com.littlemechalabs.vectorframes.core.model.FrameNode
import com.littlemechalabs.vectorframes.core.model.Node
import com.littlemechalabs.vectorframes.core.model.NodeId
import com.littlemechalabs.vectorframes.core.model.Paint
import com.littlemechalabs.vectorframes.core.model.ShapeNode
import com.littlemechalabs.vectorframes.core.model.ShapeSpec
import com.littlemechalabs.vectorframes.core.model.Stroke
import com.littlemechalabs.vectorframes.core.model.frameAt
import com.littlemechalabs.vectorframes.core.model.worldTransform
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Drag with the pen to draw a rectangle, ellipse or frame (VEC-01, WF-01).
 * Shift = square / circle; Alt = draw from the center. A tap places a default-size shape.
 * Shapes drawn over a frame go inside it.
 */
class ShapeTool(
    private val kind: Kind,
    private val newId: () -> NodeId = NodeId::random,
) : ToolController {
    enum class Kind { Rectangle, Ellipse, Frame }

    private var start: Vec2? = null
    private var id: NodeId? = null

    override fun onPen(
        event: PenEvent,
        context: ToolContext,
    ): ToolUpdate {
        val point = event.points.lastOrNull()?.document ?: return ToolUpdate()
        return when (event.phase) {
            PenEvent.Phase.Down -> {
                start = point
                id = newId()
                ToolUpdate(selection = emptySet())
            }

            PenEvent.Phase.Move -> {
                ToolUpdate(pending = command(point, event.modifiers, context, isFinal = false))
            }

            PenEvent.Phase.Up -> {
                val created = id
                val commit = command(point, event.modifiers, context, isFinal = true)
                reset()
                ToolUpdate(commit = commit, selection = if (commit != null && created != null) setOf(created) else null)
            }

            PenEvent.Phase.Cancel -> {
                ToolUpdate().also { reset() }
            }
        }
    }

    override fun reset() {
        start = null
        id = null
    }

    private fun command(
        point: Vec2,
        modifiers: Modifiers,
        context: ToolContext,
        isFinal: Boolean,
    ): AddNode? {
        val origin = start ?: return null
        val nodeId = id ?: return null
        val rect = rectFor(origin, point, modifiers) ?: if (isFinal) defaultRect(origin) else return null
        return addCommand(nodeId, rect, context)
    }

    private fun rectFor(
        origin: Vec2,
        point: Vec2,
        modifiers: Modifiers,
    ): Rect? {
        var dx = point.x - origin.x
        var dy = point.y - origin.y
        if (abs(dx) < MIN_SIZE && abs(dy) < MIN_SIZE) return null
        if (modifiers.shift) {
            val side = max(abs(dx), abs(dy))
            dx = if (dx < 0) -side else side
            dy = if (dy < 0) -side else side
        }
        return if (modifiers.alt) {
            Rect(origin.x - abs(dx), origin.y - abs(dy), origin.x + abs(dx), origin.y + abs(dy))
        } else {
            Rect(
                min(origin.x, origin.x + dx),
                min(origin.y, origin.y + dy),
                max(origin.x, origin.x + dx),
                max(
                    origin.y,
                    origin.y + dy,
                ),
            )
        }
    }

    private fun defaultRect(origin: Vec2) = Rect.ofSize(origin, DEFAULT_SIZE, DEFAULT_SIZE)

    private fun addCommand(
        nodeId: NodeId,
        rect: Rect,
        context: ToolContext,
    ): AddNode {
        val doc = context.document
        val frame = if (kind == Kind.Frame) null else doc.frameAt(context.pageId, Vec2(rect.left, rect.top))
        val parent = frame?.let { Document.Parent.OfNode(it) } ?: Document.Parent.OfPage(context.pageId)
        // Position in the parent's coordinates.
        val toParent = frame?.let { doc.worldTransform(it).inverse() } ?: Affine.Identity
        val topLeft = toParent.apply(Vec2(rect.left, rect.top))
        val transform = Affine.translate(topLeft.x, topLeft.y)
        return AddNode(node(nodeId, rect, transform), parent)
    }

    private fun node(
        nodeId: NodeId,
        rect: Rect,
        transform: Affine,
    ): Node =
        when (kind) {
            Kind.Rectangle -> {
                ShapeNode(
                    nodeId,
                    "Rectangle",
                    ShapeSpec.Rectangle(rect.width, rect.height),
                    listOf(Paint.Solid(ShapeFill)),
                    Stroke(Paint.Solid(ShapeStroke)),
                    transform,
                )
            }

            Kind.Ellipse -> {
                ShapeNode(
                    nodeId,
                    "Ellipse",
                    ShapeSpec.Ellipse(rect.width, rect.height),
                    listOf(Paint.Solid(ShapeFill)),
                    Stroke(Paint.Solid(ShapeStroke)),
                    transform,
                )
            }

            Kind.Frame -> {
                FrameNode(nodeId, "Frame", rect.width, rect.height, transform = transform)
            }
        }

    private companion object {
        /** Drags shorter than this (page units) count as a tap. */
        const val MIN_SIZE = 2.0
        const val DEFAULT_SIZE = 100.0
        val ShapeFill = Color(0xFFD9D9D9)
        val ShapeStroke = Color(0xFF7A7A7A)
    }
}
