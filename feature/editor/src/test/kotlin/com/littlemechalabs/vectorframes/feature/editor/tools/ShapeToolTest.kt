package com.littlemechalabs.vectorframes.feature.editor.tools

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isInstanceOf
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import com.littlemechalabs.vectorframes.core.geometry.Affine
import com.littlemechalabs.vectorframes.core.input.Modifiers
import com.littlemechalabs.vectorframes.core.input.PenEvent.Phase
import com.littlemechalabs.vectorframes.core.model.AddNode
import com.littlemechalabs.vectorframes.core.model.Document
import com.littlemechalabs.vectorframes.core.model.FrameNode
import com.littlemechalabs.vectorframes.core.model.NodeId
import com.littlemechalabs.vectorframes.core.model.ShapeNode
import com.littlemechalabs.vectorframes.core.model.ShapeSpec
import org.junit.Test

class ShapeToolTest {
    private val frame = FrameNode(NodeId("frame"), "Phone", 360.0, 800.0, transform = Affine.translate(1000.0, 0.0))
    private val doc = Document.blank().let { AddNode(frame, Document.Parent.OfPage(it.pages.first().id)).apply(it) }
    private val context = ToolContext(doc, doc.pages.first().id, emptySet(), tolerance = 4.0)
    private val newId = NodeId("new")

    private fun draw(
        kind: ShapeTool.Kind,
        x0: Double,
        y0: Double,
        x1: Double,
        y1: Double,
        modifiers: Modifiers = Modifiers.None,
    ): Document {
        val tool = ShapeTool(kind) { newId }
        tool.onPen(pen(Phase.Down, x0, y0), context)
        assertThat(tool.onPen(pen(Phase.Move, (x0 + x1) / 2, (y0 + y1) / 2, modifiers), context).pending).isNotNull()
        val update = tool.onPen(pen(Phase.Up, x1, y1, modifiers), context)
        assertThat(update.selection).isEqualTo(setOf(newId))
        return update.commit!!.apply(doc)
    }

    @Test
    fun drag_draws_a_rectangle_in_any_direction() {
        val result = draw(ShapeTool.Kind.Rectangle, 300.0, 200.0, 100.0, 50.0)
        val node = result.node(newId) as ShapeNode
        assertThat(node.shape).isEqualTo(ShapeSpec.Rectangle(200.0, 150.0))
        assertThat(node.transform).isEqualTo(Affine.translate(100.0, 50.0))
    }

    @Test
    fun shift_makes_a_circle_and_alt_draws_from_the_center() {
        val circle =
            draw(
                ShapeTool.Kind.Ellipse,
                0.0,
                0.0,
                100.0,
                40.0,
                Modifiers(shift = true),
            ).node(newId) as ShapeNode
        assertThat(circle.shape).isEqualTo(ShapeSpec.Ellipse(100.0, 100.0))

        val centered =
            draw(
                ShapeTool.Kind.Rectangle,
                100.0,
                100.0,
                130.0,
                120.0,
                Modifiers(alt = true),
            ).node(newId) as ShapeNode
        assertThat(centered.shape).isEqualTo(ShapeSpec.Rectangle(60.0, 40.0))
        assertThat(centered.transform).isEqualTo(Affine.translate(70.0, 80.0))
    }

    @Test
    fun shapes_drawn_over_a_frame_go_inside_it() {
        val result = draw(ShapeTool.Kind.Rectangle, 1010.0, 20.0, 1110.0, 70.0)
        assertThat(result.parentOf(newId)).isEqualTo(Document.Parent.OfNode(frame.id))
        assertThat(result.node(newId)!!.transform).isEqualTo(Affine.translate(10.0, 20.0))
    }

    @Test
    fun frames_are_always_top_level() {
        val result = draw(ShapeTool.Kind.Frame, 1010.0, 20.0, 1110.0, 70.0)
        assertThat(result.node(newId)).isNotNull().isInstanceOf(FrameNode::class)
        assertThat(result.parentOf(newId)).isEqualTo(Document.Parent.OfPage(doc.pages.first().id))
    }

    @Test
    fun a_tap_places_a_default_size_shape_and_cancel_places_nothing() {
        val tool = ShapeTool(ShapeTool.Kind.Rectangle) { newId }
        tool.onPen(pen(Phase.Down, 10.0, 10.0), context)
        val tapped = tool.onPen(pen(Phase.Up, 10.0, 10.0), context).commit!!.apply(doc)
        assertThat((tapped.node(newId) as ShapeNode).shape).isEqualTo(ShapeSpec.Rectangle(100.0, 100.0))

        tool.onPen(pen(Phase.Down, 10.0, 10.0), context)
        assertThat(tool.onPen(pen(Phase.Cancel, 50.0, 50.0), context).commit).isNull()
    }
}
