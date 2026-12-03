package com.littlemechalabs.vectorframes.feature.editor.tools

import com.littlemechalabs.vectorframes.core.geometry.Affine
import com.littlemechalabs.vectorframes.core.geometry.Vec2
import com.littlemechalabs.vectorframes.core.geometry.VectorNetwork
import com.littlemechalabs.vectorframes.core.input.PenEvent
import com.littlemechalabs.vectorframes.core.model.AddNode
import com.littlemechalabs.vectorframes.core.model.Color
import com.littlemechalabs.vectorframes.core.model.Document
import com.littlemechalabs.vectorframes.core.model.NodeId
import com.littlemechalabs.vectorframes.core.model.Paint
import com.littlemechalabs.vectorframes.core.model.PathNode
import com.littlemechalabs.vectorframes.core.model.Stroke
import com.littlemechalabs.vectorframes.core.model.frameAt
import com.littlemechalabs.vectorframes.core.model.worldTransform
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Bézier pen (VEC-02, DESIGN §4): pen tap = corner point, pen drag = smooth point (mirrored
 * handles; Shift snaps the handle to 45°). Tap the first point to close, tap the last point to
 * finish an open path, or switch tools. Hover previews the next segment. The whole path is one
 * undo step, committed when it is finished.
 */
class PenTool(
    private val newId: () -> NodeId = NodeId::random,
) : ToolController {
    private data class Anchor(
        val position: Vec2,
        /** Handles relative to [position]. */
        val handleIn: Vec2 = Vec2.Zero,
        val handleOut: Vec2 = Vec2.Zero,
    )

    private enum class Gesture { Add, Close, Finish }

    private val anchors = mutableListOf<Anchor>()
    private var id: NodeId? = null
    private var gesture: Gesture? = null
    private var hover: Vec2? = null

    override fun onPen(
        event: PenEvent,
        context: ToolContext,
    ): ToolUpdate {
        val point = event.points.lastOrNull()?.document ?: return ToolUpdate()
        return when (event.phase) {
            PenEvent.Phase.Down -> {
                down(point, context)
            }

            PenEvent.Phase.Move -> {
                drag(point, event.modifiers.shift, context.tolerance)
                ToolUpdate(pending = preview(context))
            }

            PenEvent.Phase.Up -> {
                up(point, event.modifiers.shift, context)
            }

            PenEvent.Phase.Cancel -> {
                if (gesture == Gesture.Add) anchors.removeAt(anchors.lastIndex)
                gesture = null
                ToolUpdate(pending = preview(context))
            }
        }
    }

    override fun onHover(
        point: Vec2?,
        context: ToolContext,
    ): ToolUpdate? {
        if (anchors.isEmpty() || gesture != null) return null
        hover = point
        return ToolUpdate(pending = preview(context))
    }

    override fun finish(context: ToolContext): ToolUpdate = commit(closed = false, context)

    override fun reset() {
        anchors.clear()
        id = null
        gesture = null
        hover = null
    }

    private fun down(
        point: Vec2,
        context: ToolContext,
    ): ToolUpdate {
        hover = null
        val near = { anchor: Anchor -> anchor.position.distanceTo(point) <= context.tolerance }
        gesture =
            when {
                anchors.size >= 2 && near(anchors.first()) -> {
                    Gesture.Close
                }

                anchors.isNotEmpty() && near(anchors.last()) -> {
                    Gesture.Finish
                }

                else -> {
                    if (anchors.isEmpty()) id = newId()
                    anchors += Anchor(point)
                    Gesture.Add
                }
            }
        return ToolUpdate(pending = preview(context), selection = emptySet())
    }

    /** Dragging pulls out mirrored handles from the anchor being placed (or the first one, when closing). */
    private fun drag(
        point: Vec2,
        snap: Boolean,
        tolerance: Double,
    ) {
        val index =
            when (gesture) {
                Gesture.Add -> anchors.lastIndex
                Gesture.Close -> 0
                else -> return
            }
        val anchor = anchors[index]
        var handle = point - anchor.position
        // A tap (movement within the hit slop) keeps a sharp corner.
        if (handle.length <= tolerance) handle = Vec2.Zero
        if (snap) handle = snapTo45(handle)
        anchors[index] = anchor.copy(handleOut = handle, handleIn = handle * -1.0)
    }

    private fun up(
        point: Vec2,
        snap: Boolean,
        context: ToolContext,
    ): ToolUpdate {
        drag(point, snap, context.tolerance)
        return when (gesture) {
            Gesture.Close -> {
                commit(closed = true, context)
            }

            Gesture.Finish -> {
                commit(closed = false, context)
            }

            else -> {
                gesture = null
                ToolUpdate(pending = preview(context))
            }
        }
    }

    private fun commit(
        closed: Boolean,
        context: ToolContext,
    ): ToolUpdate {
        val created = id
        val command = if (anchors.size >= 2 && created != null) addCommand(created, anchors, closed, context) else null
        reset()
        return ToolUpdate(
            commit = command,
            selection =
                if (command != null &&
                    created != null
                ) {
                    setOf(created)
                } else {
                    null
                },
        )
    }

    private fun preview(context: ToolContext): AddNode? {
        val created = id ?: return null
        val points = anchors.toMutableList()
        hover?.let { points += Anchor(it) }
        return if (points.isEmpty()) null else addCommand(created, points, closed = false, context)
    }

    private fun addCommand(
        nodeId: NodeId,
        points: List<Anchor>,
        closed: Boolean,
        context: ToolContext,
    ): AddNode {
        val doc = context.document
        val origin = points.first().position
        val frame = doc.frameAt(context.pageId, origin)
        val parent = frame?.let { Document.Parent.OfNode(it) } ?: Document.Parent.OfPage(context.pageId)
        // Express everything relative to the first anchor, in the parent's coordinates.
        val toParent = frame?.let { doc.worldTransform(it).inverse() } ?: Affine.Identity
        val linear = toParent.copy(tx = 0.0, ty = 0.0)
        val originInParent = toParent.apply(origin)
        val vertices = points.map { toParent.apply(it.position) - originInParent }
        val count = points.size
        val segments =
            (0 until count - 1).map {
                VectorNetwork.Segment(
                    it,
                    it + 1,
                    linear.apply(points[it].handleOut),
                    linear.apply(
                        points[
                            it +
                                1,
                        ].handleIn,
                    ),
                )
            } +
                if (closed && count > 2) {
                    listOf(
                        VectorNetwork.Segment(
                            count - 1,
                            0,
                            linear.apply(points.last().handleOut),
                            linear.apply(points.first().handleIn),
                        ),
                    )
                } else {
                    emptyList()
                }
        val regions =
            if (closed &&
                count > 2
            ) {
                listOf(VectorNetwork.Region(listOf(segments.indices.toList())))
            } else {
                emptyList()
            }
        val node =
            PathNode(
                id = nodeId,
                name = "Path",
                network = VectorNetwork(vertices, segments, regions),
                stroke = Stroke(Paint.Solid(Color.Black), width = STROKE_WIDTH),
                transform = Affine.translate(originInParent.x, originInParent.y),
            )
        return AddNode(node, parent)
    }

    private companion object {
        const val STROKE_WIDTH = 2.0
        const val EIGHTH_TURN = PI / 4

        fun snapTo45(v: Vec2): Vec2 {
            val angle = (atan2(v.y, v.x) / EIGHTH_TURN).roundToInt() * EIGHTH_TURN
            return Vec2(cos(angle), sin(angle)) * v.length
        }
    }
}
