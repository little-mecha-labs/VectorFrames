package com.littlemechalabs.vectorframes.feature.editor.tools

import com.littlemechalabs.vectorframes.core.input.PenEvent
import com.littlemechalabs.vectorframes.core.model.Batch
import com.littlemechalabs.vectorframes.core.model.NodeId
import com.littlemechalabs.vectorframes.core.model.RemoveNode
import com.littlemechalabs.vectorframes.core.model.hitTest

/**
 * Eraser (INP-05): every node the pen crosses during one stroke is deleted, as one undo step.
 * Used for the eraser tool and for the pen's eraser end whatever tool is active.
 * Frames are only erased through their content, never by crossing their empty background.
 * Cutting path segments with Alt comes with path editing in M1.
 */
class EraserTool : ToolController {
    private val erased = linkedSetOf<NodeId>()

    override fun onPen(
        event: PenEvent,
        context: ToolContext,
    ): ToolUpdate {
        if (event.phase == PenEvent.Phase.Cancel) {
            reset()
            return ToolUpdate()
        }
        if (event.phase == PenEvent.Phase.Down) erased.clear()
        // Hit-test against the document as already erased, so the stroke reaches nodes underneath.
        var working = command()?.apply(context.document) ?: context.document
        for (point in event.points) {
            val hit = working.hitTest(context.pageId, point.document, context.tolerance, frameArea = false) ?: continue
            erased += hit
            working = RemoveNode(hit).apply(working)
        }
        val command = command()
        return if (event.phase == PenEvent.Phase.Up) {
            reset()
            ToolUpdate(
                commit = command,
                selection =
                    context.selection.filterTo(mutableSetOf()) {
                        working.node(it) !=
                            null
                    },
            )
        } else {
            ToolUpdate(pending = command)
        }
    }

    override fun reset() = erased.clear()

    private fun command() = if (erased.isEmpty()) null else Batch("Erase", erased.map(::RemoveNode))
}
