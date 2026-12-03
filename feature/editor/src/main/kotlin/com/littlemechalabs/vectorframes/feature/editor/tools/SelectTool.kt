package com.littlemechalabs.vectorframes.feature.editor.tools

import com.littlemechalabs.vectorframes.core.geometry.Vec2
import com.littlemechalabs.vectorframes.core.input.PenEvent
import com.littlemechalabs.vectorframes.core.model.Batch
import com.littlemechalabs.vectorframes.core.model.Command
import com.littlemechalabs.vectorframes.core.model.NodeId
import com.littlemechalabs.vectorframes.core.model.SetTransform
import com.littlemechalabs.vectorframes.core.model.hitTest
import com.littlemechalabs.vectorframes.core.model.transformMovedBy
import kotlin.math.abs

/**
 * Select tool (DESIGN §4): pen tap selects the node under the tip (empty space clears the
 * selection); Shift (finger or strip) adds/removes; dragging moves the selection as one command.
 * Shift while dragging constrains the move to the horizontal or vertical axis.
 */
class SelectTool : ToolController {
    private var start: Vec2? = null
    private var dragging: Set<NodeId> = emptySet()

    override fun onPen(
        event: PenEvent,
        context: ToolContext,
    ): ToolUpdate {
        val point = event.points.lastOrNull()?.document ?: return ToolUpdate()
        return when (event.phase) {
            PenEvent.Phase.Down -> {
                down(point, event.modifiers.shift, context)
            }

            PenEvent.Phase.Move -> {
                ToolUpdate(pending = moveCommand(point, event.modifiers.shift, context))
            }

            PenEvent.Phase.Up -> {
                ToolUpdate(
                    commit = moveCommand(point, event.modifiers.shift, context),
                ).also { reset() }
            }

            PenEvent.Phase.Cancel -> {
                ToolUpdate().also { reset() }
            }
        }
    }

    override fun reset() {
        start = null
        dragging = emptySet()
    }

    private fun down(
        point: Vec2,
        shift: Boolean,
        context: ToolContext,
    ): ToolUpdate {
        val hit = context.document.hitTest(context.pageId, point, context.tolerance)
        val selection =
            when {
                hit == null -> if (shift) context.selection else emptySet()
                shift -> if (hit in context.selection) context.selection - hit else context.selection + hit
                hit in context.selection -> context.selection
                else -> setOf(hit)
            }
        start = point
        dragging = if (hit != null && hit in selection) selection else emptySet()
        return ToolUpdate(selection = selection)
    }

    private fun moveCommand(
        point: Vec2,
        constrain: Boolean,
        context: ToolContext,
    ): Command? {
        val origin = start ?: return null
        if (dragging.isEmpty()) return null
        var delta = point - origin
        if (constrain) delta = if (abs(delta.x) >= abs(delta.y)) Vec2(delta.x, 0.0) else Vec2(0.0, delta.y)
        if (delta == Vec2.Zero) return null
        val moves =
            dragging
                .filter {
                    context.document.node(it) != null
                }.map { SetTransform(it, context.document.transformMovedBy(it, delta)) }
        return Batch("Move", moves)
    }
}
