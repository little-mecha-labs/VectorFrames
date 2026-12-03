package com.littlemechalabs.vectorframes.feature.editor.tools

import com.littlemechalabs.vectorframes.core.geometry.Vec2
import com.littlemechalabs.vectorframes.core.geometry.VectorNetwork
import com.littlemechalabs.vectorframes.core.input.PenEvent
import com.littlemechalabs.vectorframes.core.model.Document
import com.littlemechalabs.vectorframes.core.model.NodeId
import com.littlemechalabs.vectorframes.core.model.PathNode
import com.littlemechalabs.vectorframes.core.model.SetPathNetwork
import com.littlemechalabs.vectorframes.core.model.hitTest
import com.littlemechalabs.vectorframes.core.model.worldTransform
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2

/** A Bézier handle of a path: which segment end it belongs to, and where it is on the page. */
data class HandleRef(
    val segment: Int,
    val atStart: Boolean,
    val vertex: Int,
    val anchor: Vec2,
    val position: Vec2,
)

/** Page-space vertices and non-zero handles of path [id], for drawing and hit-testing. */
fun Document.pathPoints(id: NodeId): Pair<List<Vec2>, List<HandleRef>> {
    val path = node(id) as? PathNode ?: return emptyList<Vec2>() to emptyList()
    val world = worldTransform(id)
    val network = path.network
    val vertices = network.vertices.map(world::apply)
    val handles =
        network.segments.flatMapIndexed { index, segment ->
            listOfNotNull(
                segment.startHandle.takeIf { it != Vec2.Zero }?.let {
                    HandleRef(
                        index,
                        true,
                        segment.start,
                        vertices[segment.start],
                        world.apply(network.vertices[segment.start] + it),
                    )
                },
                segment.endHandle.takeIf { it != Vec2.Zero }?.let {
                    HandleRef(
                        index,
                        false,
                        segment.end,
                        vertices[segment.end],
                        world.apply(network.vertices[segment.end] + it),
                    )
                },
            )
        }
    return vertices to handles
}

/**
 * Point editing (VEC-03): with one path selected, drag its points or handles with the pen.
 * Smooth points keep their handles mirrored; hold Alt to move one handle on its own. Tapping
 * elsewhere selects what is under the pen. Each drag is one undo step.
 */
class DirectSelectTool : ToolController {
    private sealed interface Drag {
        val path: NodeId

        data class Vertex(
            override val path: NodeId,
            val vertex: Int,
        ) : Drag

        data class Handle(
            override val path: NodeId,
            val handle: HandleRef,
        ) : Drag
    }

    private var drag: Drag? = null

    override fun onPen(
        event: PenEvent,
        context: ToolContext,
    ): ToolUpdate {
        val point = event.points.lastOrNull()?.document ?: return ToolUpdate()
        return when (event.phase) {
            PenEvent.Phase.Down -> down(point, context)
            PenEvent.Phase.Move -> ToolUpdate(pending = command(point, event.modifiers.alt, context))
            PenEvent.Phase.Up -> ToolUpdate(commit = command(point, event.modifiers.alt, context)).also { reset() }
            PenEvent.Phase.Cancel -> ToolUpdate().also { reset() }
        }
    }

    override fun reset() {
        drag = null
    }

    private fun down(
        point: Vec2,
        context: ToolContext,
    ): ToolUpdate {
        val doc = context.document
        val selected = context.selection.singleOrNull()?.takeIf { doc.node(it) is PathNode }
        if (selected != null) {
            val (vertices, handles) = doc.pathPoints(selected)
            // Handles first: they can sit on top of their own vertex.
            handles
                .minByOrNull { it.position.distanceTo(point) }
                ?.takeIf {
                    it.position.distanceTo(point) <=
                        context.tolerance
                }?.let {
                    drag = Drag.Handle(selected, it)
                    return ToolUpdate()
                }
            vertices.indices
                .minByOrNull { vertices[it].distanceTo(point) }
                ?.takeIf {
                    vertices[it].distanceTo(point) <=
                        context.tolerance
                }?.let {
                    drag = Drag.Vertex(selected, it)
                    return ToolUpdate()
                }
        }
        val hit = doc.hitTest(context.pageId, point, context.tolerance)
        return ToolUpdate(selection = setOfNotNull(hit))
    }

    private fun command(
        point: Vec2,
        independent: Boolean,
        context: ToolContext,
    ): SetPathNetwork? {
        val current = drag ?: return null
        val path = context.document.node(current.path) as? PathNode ?: return null
        val inverse = context.document.worldTransform(current.path).inverse() ?: return null
        val local = inverse.apply(point)
        val network =
            when (current) {
                is Drag.Vertex -> path.network.moveVertex(current.vertex, local)
                is Drag.Handle -> path.network.withHandle(current.handle, local, mirror = !independent)
            }
        return if (network == path.network) null else SetPathNetwork(current.path, network)
    }

    private companion object {
        const val COLLINEAR_TOLERANCE = 1e-3

        /** Sets [ref]'s handle to point at [local]; mirrors the opposite handle of a smooth point. */
        fun VectorNetwork.withHandle(
            ref: HandleRef,
            local: Vec2,
            mirror: Boolean,
        ): VectorNetwork {
            val newHandle = local - vertices[ref.vertex]
            val updated = segments.toMutableList()
            val old = updated[ref.segment]
            val oldHandle = if (ref.atStart) old.startHandle else old.endHandle
            updated[ref.segment] =
                if (ref.atStart) old.copy(startHandle = newHandle) else old.copy(endHandle = newHandle)

            if (mirror && degreeOf(ref.vertex) == 2) {
                val otherIndex =
                    segments.indices.first {
                        it != ref.segment &&
                            (segments[it].start == ref.vertex || segments[it].end == ref.vertex)
                    }
                val other = segments[otherIndex]
                val otherAtStart = other.start == ref.vertex
                val otherHandle = if (otherAtStart) other.startHandle else other.endHandle
                if (isSmooth(oldHandle, otherHandle)) {
                    val mirrored = newHandle * (-otherHandle.length / newHandle.length.coerceAtLeast(MIN_LENGTH))
                    updated[otherIndex] =
                        if (otherAtStart) other.copy(startHandle = mirrored) else other.copy(endHandle = mirrored)
                }
            }
            return copy(segments = updated)
        }

        private const val MIN_LENGTH = 1e-9

        /** Two handles of one point are smooth when they point in opposite directions. */
        fun isSmooth(
            a: Vec2,
            b: Vec2,
        ): Boolean {
            if (a == Vec2.Zero || b == Vec2.Zero) return false
            val difference = abs(atan2(a.y, a.x) - atan2(b.y, b.x))
            return abs(difference - PI) < COLLINEAR_TOLERANCE
        }
    }
}
