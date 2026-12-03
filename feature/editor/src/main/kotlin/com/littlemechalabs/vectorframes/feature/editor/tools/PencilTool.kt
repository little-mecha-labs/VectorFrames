package com.littlemechalabs.vectorframes.feature.editor.tools

import com.littlemechalabs.vectorframes.core.geometry.Affine
import com.littlemechalabs.vectorframes.core.geometry.CubicBezier
import com.littlemechalabs.vectorframes.core.geometry.CurveFitting
import com.littlemechalabs.vectorframes.core.geometry.RecognizedShape
import com.littlemechalabs.vectorframes.core.geometry.Rect
import com.littlemechalabs.vectorframes.core.geometry.ShapeRecognizer
import com.littlemechalabs.vectorframes.core.geometry.Vec2
import com.littlemechalabs.vectorframes.core.geometry.VectorNetwork
import com.littlemechalabs.vectorframes.core.input.PenEvent
import com.littlemechalabs.vectorframes.core.model.AddNode
import com.littlemechalabs.vectorframes.core.model.Color
import com.littlemechalabs.vectorframes.core.model.Node
import com.littlemechalabs.vectorframes.core.model.NodeId
import com.littlemechalabs.vectorframes.core.model.Paint
import com.littlemechalabs.vectorframes.core.model.PathNode
import com.littlemechalabs.vectorframes.core.model.ShapeNode
import com.littlemechalabs.vectorframes.core.model.ShapeSpec
import com.littlemechalabs.vectorframes.core.model.Stroke

/**
 * Pencil (VEC-04, VEC-05): draw freely with the pen; on release the stroke is smoothed into a
 * few Bézier curves. Hold the pen still at the end of the stroke to snap it to a clean line,
 * rectangle, ellipse or polygon (the snapped shape previews while you hold). One undo step.
 */
class PencilTool(
    private val newId: () -> NodeId = NodeId::random,
    /** How smooth the result is, relative to the hit slop: higher = fewer, smoother curves. */
    private val smoothing: Double = DEFAULT_SMOOTHING,
) : ToolController {
    private val points = mutableListOf<Vec2>()
    private var id: NodeId? = null
    private var holdAnchor: Vec2? = null
    private var holdStartMillis = 0L

    override fun onPen(
        event: PenEvent,
        context: ToolContext,
    ): ToolUpdate {
        if (event.phase == PenEvent.Phase.Cancel) {
            reset()
            return ToolUpdate()
        }
        if (event.phase == PenEvent.Phase.Down) {
            reset()
            id = newId()
        }
        var lastMillis = holdStartMillis
        event.points.forEach { point ->
            points += point.document
            lastMillis = point.timeMillis
            val anchor = holdAnchor
            if (anchor == null || anchor.distanceTo(point.document) > context.tolerance) {
                holdAnchor = point.document
                holdStartMillis = point.timeMillis
            }
        }
        val holding = points.size > 2 && lastMillis - holdStartMillis >= HOLD_MILLIS
        val recognized = if (holding) recognizedCommand(context) else null
        return if (event.phase == PenEvent.Phase.Up) {
            val created = id
            val command = recognized ?: fittedCommand(context)
            reset()
            ToolUpdate(commit = command, selection = if (command != null && created != null) setOf(created) else null)
        } else {
            ToolUpdate(pending = recognized ?: rawCommand(context))
        }
    }

    override fun reset() {
        points.clear()
        id = null
        holdAnchor = null
        holdStartMillis = 0L
    }

    private fun rawCommand(context: ToolContext): AddNode? {
        if (points.size < 2) return null
        return pathCommand(context, VectorNetwork.polyline(points))
    }

    private fun fittedCommand(context: ToolContext): AddNode? {
        val curves = CurveFitting.fit(points, maxError = context.tolerance * smoothing)
        if (curves.isEmpty()) return null
        return pathCommand(context, chain(curves))
    }

    private fun recognizedCommand(context: ToolContext): AddNode? =
        when (val shape = ShapeRecognizer.recognize(points)) {
            null -> {
                null
            }

            is RecognizedShape.Line -> {
                pathCommand(context, VectorNetwork.polyline(listOf(shape.start, shape.end)))
            }

            is RecognizedShape.Polygon -> {
                pathCommand(context, VectorNetwork.polyline(shape.vertices, closed = true))
            }

            is RecognizedShape.Rectangle -> {
                shapeCommand(
                    context,
                    shape.bounds,
                    ShapeSpec.Rectangle(shape.bounds.width, shape.bounds.height),
                    "Rectangle",
                )
            }

            is RecognizedShape.Ellipse -> {
                shapeCommand(
                    context,
                    shape.bounds,
                    ShapeSpec.Ellipse(shape.bounds.width, shape.bounds.height),
                    "Ellipse",
                )
            }
        }

    /** A path whose network is given in page coordinates. */
    private fun pathCommand(
        context: ToolContext,
        pageNetwork: VectorNetwork,
    ): AddNode? {
        val nodeId = id ?: return null
        val origin = pageNetwork.vertices.firstOrNull() ?: return null
        val placement = context.placementAt(origin)
        val originInParent = placement.toParent.apply(origin)
        val local =
            pageNetwork.transformed(Affine.translate(-originInParent.x, -originInParent.y) * placement.toParent)
        return AddNode(
            PathNode(
                nodeId,
                "Pencil",
                local,
                stroke = stroke(),
                transform = Affine.translate(originInParent.x, originInParent.y),
            ),
            placement.parent,
        )
    }

    private fun shapeCommand(
        context: ToolContext,
        bounds: Rect,
        spec: ShapeSpec,
        name: String,
    ): AddNode? {
        val nodeId = id ?: return null
        val placement = context.placementAt(Vec2(bounds.left, bounds.top))
        val topLeft = placement.toParent.apply(Vec2(bounds.left, bounds.top))
        val node: Node =
            ShapeNode(nodeId, name, spec, stroke = stroke(), transform = Affine.translate(topLeft.x, topLeft.y))
        return AddNode(node, placement.parent)
    }

    private fun stroke() = Stroke(Paint.Solid(Color.Black), width = STROKE_WIDTH)

    private companion object {
        const val HOLD_MILLIS = 500L
        const val DEFAULT_SMOOTHING = 0.5
        const val STROKE_WIDTH = 2.0

        /** Turns a chain of curves into an open vector network (handles relative to vertices). */
        fun chain(curves: List<CubicBezier>): VectorNetwork {
            val vertices = listOf(curves.first().p0) + curves.map { it.p3 }
            val segments = curves.mapIndexed { i, c -> VectorNetwork.Segment(i, i + 1, c.p1 - c.p0, c.p2 - c.p3) }
            return VectorNetwork(vertices, segments)
        }
    }
}
