package com.littlemechalabs.vectorframes.feature.editor.tools

import com.littlemechalabs.vectorframes.core.geometry.Vec2
import com.littlemechalabs.vectorframes.core.input.PenEvent
import com.littlemechalabs.vectorframes.core.model.Command
import com.littlemechalabs.vectorframes.core.model.Document
import com.littlemechalabs.vectorframes.core.model.NodeId
import com.littlemechalabs.vectorframes.core.model.PageId

/** What a tool sees when the pen moves. */
data class ToolContext(
    val document: Document,
    val pageId: PageId,
    val selection: Set<NodeId>,
    /** Hit-test slop in page units (a fixed screen distance divided by zoom). */
    val tolerance: Double,
)

/**
 * A tool's answer to a pen event.
 *
 * While the pen is down, [pending] is drawn as if applied (live preview) without touching undo
 * history. On pen-up the tool returns [commit], which becomes exactly one undo step (DESIGN §7.3).
 */
data class ToolUpdate(
    val pending: Command? = null,
    val commit: Command? = null,
    /** New selection, or null to keep the current one. */
    val selection: Set<NodeId>? = null,
)

/** A pen tool as a state machine: Idle → Down → Dragging → Up/Cancel. */
interface ToolController {
    fun onPen(
        event: PenEvent,
        context: ToolContext,
    ): ToolUpdate

    /**
     * Pen hover (INP-04). Returns a new preview, or null to leave the current one unchanged.
     * [point] is null when the pen leaves hover range.
     */
    fun onHover(
        point: Vec2?,
        context: ToolContext,
    ): ToolUpdate? = null

    /** Ends multi-stroke work (e.g. an open pen path) when the user switches tools. */
    fun finish(context: ToolContext): ToolUpdate = ToolUpdate().also { reset() }

    /** Drops any in-progress gesture (tool switched, document reloaded). */
    fun reset() {}
}

/** Tools that aren't built yet: they ignore the pen. */
object NoOpTool : ToolController {
    override fun onPen(
        event: PenEvent,
        context: ToolContext,
    ) = ToolUpdate()
}
