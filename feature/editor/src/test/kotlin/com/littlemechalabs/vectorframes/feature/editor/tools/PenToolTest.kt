package com.littlemechalabs.vectorframes.feature.editor.tools

import assertk.assertThat
import assertk.assertions.hasSize
import assertk.assertions.isCloseTo
import assertk.assertions.isEqualTo
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import com.littlemechalabs.vectorframes.core.geometry.Affine
import com.littlemechalabs.vectorframes.core.geometry.Vec2
import com.littlemechalabs.vectorframes.core.input.Modifiers
import com.littlemechalabs.vectorframes.core.input.PenEvent.Phase
import com.littlemechalabs.vectorframes.core.model.Document
import com.littlemechalabs.vectorframes.core.model.NodeId
import com.littlemechalabs.vectorframes.core.model.PathNode
import org.junit.Test

class PenToolTest {
    private val doc = Document.blank()
    private val context = ToolContext(doc, doc.pages.first().id, emptySet(), tolerance = 5.0)
    private val id = NodeId("path")
    private val tool = PenTool { id }

    private fun tap(
        x: Double,
        y: Double,
    ): ToolUpdate {
        tool.onPen(pen(Phase.Down, x, y), context)
        return tool.onPen(pen(Phase.Up, x, y), context)
    }

    private fun pathIn(update: ToolUpdate) = update.commit!!.apply(doc).node(id) as PathNode

    @Test
    fun tapping_back_on_the_first_point_closes_the_path() {
        tap(0.0, 0.0)
        tap(100.0, 0.0)
        tap(50.0, 80.0)
        val update = tap(1.0, 1.0)
        val path = pathIn(update)
        assertThat(path.network.segments).hasSize(3)
        assertThat(path.network.regions).hasSize(1)
        assertThat(path.network.vertices[2]).isEqualTo(Vec2(50.0, 80.0))
        assertThat(update.selection).isEqualTo(setOf(id))
    }

    @Test
    fun tapping_the_last_point_finishes_an_open_path() {
        tap(10.0, 20.0)
        tap(110.0, 20.0)
        val path = pathIn(tap(111.0, 21.0))
        assertThat(path.transform).isEqualTo(Affine.translate(10.0, 20.0))
        assertThat(path.network.vertices).isEqualTo(listOf(Vec2.Zero, Vec2(100.0, 0.0)))
        assertThat(path.network.regions).hasSize(0)
    }

    @Test
    fun dragging_makes_mirrored_handles_and_shift_snaps_them() {
        tap(0.0, 0.0)
        tool.onPen(pen(Phase.Down, 100.0, 0.0), context)
        tool.onPen(pen(Phase.Move, 120.0, 30.0), context)
        tool.onPen(pen(Phase.Up, 130.0, 20.0), context)
        val segment = pathIn(tool.finish(context)).network.segments.single()
        assertThat(segment.endHandle).isEqualTo(Vec2(-30.0, -20.0))

        tap(0.0, 0.0)
        tool.onPen(pen(Phase.Down, 100.0, 0.0), context)
        tool.onPen(pen(Phase.Up, 130.0, 25.0, Modifiers(shift = true)), context)
        val snapped =
            pathIn(tool.finish(context))
                .network.segments
                .single()
                .endHandle
        // Snapped to 45°: x and y equal in size.
        assertThat(snapped.x).isCloseTo(snapped.y, 1e-9)
    }

    @Test
    fun switching_tools_commits_open_paths_but_not_single_points() {
        tap(0.0, 0.0)
        assertThat(tool.finish(context).commit).isNull()
        tap(0.0, 0.0)
        tap(50.0, 0.0)
        assertThat(tool.finish(context).commit).isNotNull()
    }

    @Test
    fun hover_previews_the_next_segment() {
        assertThat(tool.onHover(Vec2(5.0, 5.0), context)).isNull()
        tap(0.0, 0.0)
        val preview =
            tool
                .onHover(Vec2(40.0, 30.0), context)!!
                .pending!!
                .apply(doc)
                .node(id) as PathNode
        assertThat(preview.network.vertices).isEqualTo(listOf(Vec2.Zero, Vec2(40.0, 30.0)))
    }

    @Test
    fun cancelled_stroke_removes_the_point_it_added() {
        tap(0.0, 0.0)
        tool.onPen(pen(Phase.Down, 50.0, 0.0), context)
        tool.onPen(pen(Phase.Cancel, 50.0, 0.0), context)
        tap(0.0, 50.0)
        val path = pathIn(tool.finish(context))
        assertThat(path.network.vertices).isEqualTo(listOf(Vec2.Zero, Vec2(0.0, 50.0)))
    }
}
