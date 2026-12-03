package com.littlemechalabs.vectorframes.feature.editor.tools

import assertk.assertThat
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import com.littlemechalabs.vectorframes.core.geometry.Affine
import com.littlemechalabs.vectorframes.core.input.Modifiers
import com.littlemechalabs.vectorframes.core.input.PenEvent.Phase
import com.littlemechalabs.vectorframes.core.model.AddNode
import com.littlemechalabs.vectorframes.core.model.Document
import com.littlemechalabs.vectorframes.core.model.NodeId
import com.littlemechalabs.vectorframes.core.model.ShapeNode
import com.littlemechalabs.vectorframes.core.model.ShapeSpec
import org.junit.Test

class SelectToolTest {
    private val a = ShapeNode(NodeId("a"), "A", ShapeSpec.Rectangle(100.0, 100.0))
    private val b =
        ShapeNode(NodeId("b"), "B", ShapeSpec.Rectangle(100.0, 100.0), transform = Affine.translate(200.0, 0.0))
    private val doc =
        Document.blank().let { d ->
            val page = Document.Parent.OfPage(d.pages.first().id)
            AddNode(b, page).apply(AddNode(a, page).apply(d))
        }
    private val tool = SelectTool()

    private fun context(selection: Set<NodeId> = emptySet()) =
        ToolContext(
            doc,
            doc.pages.first().id,
            selection,
            tolerance = 4.0,
        )

    @Test
    fun tap_selects_and_empty_space_clears() {
        assertThat(tool.onPen(pen(Phase.Down, 50.0, 50.0), context()).selection).isEqualTo(setOf(a.id))
        tool.reset()
        assertThat(tool.onPen(pen(Phase.Down, 500.0, 500.0), context(setOf(a.id))).selection!!).isEmpty()
    }

    @Test
    fun shift_toggles_membership() {
        val shift = Modifiers(shift = true)
        assertThat(tool.onPen(pen(Phase.Down, 250.0, 50.0, shift), context(setOf(a.id))).selection)
            .isEqualTo(setOf(a.id, b.id))
        tool.reset()
        assertThat(tool.onPen(pen(Phase.Down, 50.0, 50.0, shift), context(setOf(a.id, b.id))).selection)
            .isEqualTo(setOf(b.id))
    }

    @Test
    fun drag_previews_then_commits_one_move() {
        val selected = setOf(a.id)
        tool.onPen(pen(Phase.Down, 50.0, 50.0), context(selected))
        val preview = tool.onPen(pen(Phase.Move, 60.0, 55.0), context(selected)).pending
        assertThat(preview).isNotNull()
        val commit = tool.onPen(pen(Phase.Up, 80.0, 60.0), context(selected)).commit!!
        assertThat(commit.apply(doc).node(a.id)!!.transform).isEqualTo(Affine.translate(30.0, 10.0))
    }

    @Test
    fun shift_drag_is_constrained_to_an_axis() {
        val selected = setOf(a.id)
        tool.onPen(pen(Phase.Down, 50.0, 50.0), context(selected))
        val commit = tool.onPen(pen(Phase.Up, 90.0, 60.0, Modifiers(shift = true)), context(selected)).commit!!
        assertThat(commit.apply(doc).node(a.id)!!.transform).isEqualTo(Affine.translate(40.0, 0.0))
    }

    @Test
    fun tap_without_moving_commits_nothing_and_cancel_drops_the_drag() {
        tool.onPen(pen(Phase.Down, 50.0, 50.0), context())
        assertThat(tool.onPen(pen(Phase.Up, 50.0, 50.0), context(setOf(a.id))).commit).isNull()

        tool.onPen(pen(Phase.Down, 50.0, 50.0), context(setOf(a.id)))
        tool.onPen(pen(Phase.Cancel, 90.0, 50.0), context(setOf(a.id)))
        assertThat(tool.onPen(pen(Phase.Up, 90.0, 50.0), context(setOf(a.id))).commit).isNull()
    }
}
