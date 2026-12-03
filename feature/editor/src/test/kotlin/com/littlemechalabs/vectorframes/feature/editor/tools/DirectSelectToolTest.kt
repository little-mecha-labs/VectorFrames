package com.littlemechalabs.vectorframes.feature.editor.tools

import assertk.assertThat
import assertk.assertions.hasSize
import assertk.assertions.isCloseTo
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import com.littlemechalabs.vectorframes.core.geometry.Affine
import com.littlemechalabs.vectorframes.core.geometry.Vec2
import com.littlemechalabs.vectorframes.core.geometry.VectorNetwork
import com.littlemechalabs.vectorframes.core.input.Modifiers
import com.littlemechalabs.vectorframes.core.input.PenEvent.Phase
import com.littlemechalabs.vectorframes.core.model.AddNode
import com.littlemechalabs.vectorframes.core.model.Document
import com.littlemechalabs.vectorframes.core.model.NodeId
import com.littlemechalabs.vectorframes.core.model.PathNode
import org.junit.Test

class DirectSelectToolTest {
    // Smooth point at vertex 1: handles (-20, 0) and (+10, 0). Path placed at (100, 100).
    private val id = NodeId("p")
    private val network =
        VectorNetwork(
            vertices = listOf(Vec2(0.0, 0.0), Vec2(50.0, 0.0), Vec2(100.0, 0.0)),
            segments =
                listOf(
                    VectorNetwork.Segment(0, 1, endHandle = Vec2(-20.0, 0.0)),
                    VectorNetwork.Segment(1, 2, startHandle = Vec2(10.0, 0.0)),
                ),
        )
    private val doc =
        Document.blank().let {
            AddNode(
                PathNode(id, "Path", network, transform = Affine.translate(100.0, 100.0)),
                Document.Parent.OfPage(it.pages.first().id),
            ).apply(it)
        }
    private val context = ToolContext(doc, doc.pages.first().id, setOf(id), tolerance = 4.0)
    private val tool = DirectSelectTool()

    private fun dragFrom(
        x0: Double,
        y0: Double,
        x1: Double,
        y1: Double,
        modifiers: Modifiers = Modifiers.None,
    ): VectorNetwork {
        tool.onPen(pen(Phase.Down, x0, y0), context)
        tool.onPen(pen(Phase.Move, x1, y1, modifiers), context)
        val update = tool.onPen(pen(Phase.Up, x1, y1, modifiers), context)
        return (update.commit!!.apply(doc).node(id) as PathNode).network
    }

    @Test
    fun points_and_handles_are_reported_in_page_space() {
        val (vertices, handles) = doc.pathPoints(id)
        assertThat(vertices[1]).isEqualTo(Vec2(150.0, 100.0))
        assertThat(handles).hasSize(2)
        assertThat(handles.map { it.position }).isEqualTo(listOf(Vec2(130.0, 100.0), Vec2(160.0, 100.0)))
    }

    @Test
    fun dragging_a_point_moves_it_with_its_handles() {
        val moved = dragFrom(150.0, 100.0, 150.0, 140.0)
        assertThat(moved.vertices[1]).isEqualTo(Vec2(50.0, 40.0))
        assertThat(moved.segments[0].endHandle).isEqualTo(Vec2(-20.0, 0.0))
    }

    @Test
    fun dragging_a_smooth_handle_mirrors_the_other_keeping_its_length() {
        // Rotate the out-handle (at 160,100) to point straight down.
        val edited = dragFrom(160.0, 100.0, 150.0, 110.0)
        assertThat(edited.segments[1].startHandle).isEqualTo(Vec2(0.0, 10.0))
        val mirrored = edited.segments[0].endHandle
        assertThat(mirrored.x).isCloseTo(0.0, 1e-9)
        assertThat(mirrored.y).isCloseTo(-20.0, 1e-9)
    }

    @Test
    fun alt_moves_one_handle_on_its_own() {
        val edited = dragFrom(160.0, 100.0, 150.0, 110.0, Modifiers(alt = true))
        assertThat(edited.segments[0].endHandle).isEqualTo(Vec2(-20.0, 0.0))
    }

    @Test
    fun tapping_away_from_points_selects_what_is_under_the_pen() {
        tool.onPen(pen(Phase.Down, 900.0, 900.0), context).let { assertThat(it.selection).isEqualTo(emptySet()) }
        assertThat(tool.onPen(pen(Phase.Up, 900.0, 900.0), context).commit).isNull()
    }
}
