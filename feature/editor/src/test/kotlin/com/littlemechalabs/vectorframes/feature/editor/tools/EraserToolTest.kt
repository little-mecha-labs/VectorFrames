package com.littlemechalabs.vectorframes.feature.editor.tools

import assertk.assertThat
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import com.littlemechalabs.vectorframes.core.geometry.Affine
import com.littlemechalabs.vectorframes.core.input.PenEvent.Phase
import com.littlemechalabs.vectorframes.core.model.AddNode
import com.littlemechalabs.vectorframes.core.model.Document
import com.littlemechalabs.vectorframes.core.model.NodeId
import com.littlemechalabs.vectorframes.core.model.ShapeNode
import com.littlemechalabs.vectorframes.core.model.ShapeSpec
import org.junit.Test

class EraserToolTest {
    private val a = ShapeNode(NodeId("a"), "A", ShapeSpec.Rectangle(100.0, 100.0))
    private val b =
        ShapeNode(NodeId("b"), "B", ShapeSpec.Rectangle(100.0, 100.0), transform = Affine.translate(200.0, 0.0))
    private val doc =
        Document.blank().let { d ->
            val page = Document.Parent.OfPage(d.pages.first().id)
            AddNode(b, page).apply(AddNode(a, page).apply(d))
        }
    private val context = ToolContext(doc, doc.pages.first().id, setOf(a.id, b.id), tolerance = 0.0)

    @Test
    fun one_stroke_erases_everything_it_crosses_as_one_step() {
        val tool = EraserTool()
        tool.onPen(pen(Phase.Down, 50.0, 50.0), context)
        tool.onPen(pen(Phase.Move, 250.0, 50.0), context)
        val up = tool.onPen(pen(Phase.Up, 400.0, 50.0), context)
        val result = up.commit!!.apply(doc)
        assertThat(result.nodes.keys).isEmpty()
        assertThat(up.selection!!).isEmpty()
    }

    @Test
    fun missing_everything_commits_nothing_and_cancel_restores() {
        val tool = EraserTool()
        tool.onPen(pen(Phase.Down, 150.0, 500.0), context)
        assertThat(tool.onPen(pen(Phase.Up, 150.0, 500.0), context).commit).isNull()

        tool.onPen(pen(Phase.Down, 50.0, 50.0), context)
        tool.onPen(pen(Phase.Cancel, 50.0, 50.0), context)
        assertThat(tool.onPen(pen(Phase.Up, 150.0, 500.0), context).selection).isEqualTo(setOf(a.id, b.id))
    }

    @Test
    fun crossing_a_frame_background_erases_only_what_is_inside_the_stroke() {
        val frame =
            com.littlemechalabs.vectorframes.core.model
                .FrameNode(NodeId("f"), "Phone", 1000.0, 1000.0)
        val inside =
            ShapeNode(NodeId("in"), "In", ShapeSpec.Rectangle(50.0, 50.0), transform = Affine.translate(100.0, 100.0))
        val framed =
            Document.blank().let { d ->
                val page = Document.Parent.OfPage(d.pages.first().id)
                AddNode(inside, Document.Parent.OfNode(frame.id)).apply(AddNode(frame, page).apply(d))
            }
        val frameContext = ToolContext(framed, framed.pages.first().id, emptySet(), tolerance = 0.0)
        val tool = EraserTool()
        tool.onPen(pen(Phase.Down, 500.0, 500.0), frameContext)
        tool.onPen(pen(Phase.Move, 120.0, 120.0), frameContext)
        val result = tool.onPen(pen(Phase.Up, 800.0, 800.0), frameContext).commit!!.apply(framed)
        assertThat(result.node(frame.id) != null).isEqualTo(true)
        assertThat(result.node(inside.id)).isNull()
    }
}
