package com.littlemechalabs.vectorframes.feature.editor.tools

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isInstanceOf
import assertk.assertions.isLessThan
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import com.littlemechalabs.vectorframes.core.geometry.Affine
import com.littlemechalabs.vectorframes.core.geometry.Vec2
import com.littlemechalabs.vectorframes.core.input.Modifiers
import com.littlemechalabs.vectorframes.core.input.PenEvent
import com.littlemechalabs.vectorframes.core.input.PenEvent.Phase
import com.littlemechalabs.vectorframes.core.input.PenPoint
import com.littlemechalabs.vectorframes.core.model.AddNode
import com.littlemechalabs.vectorframes.core.model.Document
import com.littlemechalabs.vectorframes.core.model.FrameNode
import com.littlemechalabs.vectorframes.core.model.NodeId
import com.littlemechalabs.vectorframes.core.model.PathNode
import com.littlemechalabs.vectorframes.core.model.ShapeNode
import com.littlemechalabs.vectorframes.core.model.ShapeSpec
import org.junit.Test
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class PencilToolTest {
    private val frame = FrameNode(NodeId("frame"), "Phone", 360.0, 800.0, transform = Affine.translate(2000.0, 0.0))
    private val doc = Document.blank().let { AddNode(frame, Document.Parent.OfPage(it.pages.first().id)).apply(it) }
    private val context = ToolContext(doc, doc.pages.first().id, emptySet(), tolerance = 4.0)
    private val id = NodeId("stroke")

    private fun event(
        phase: Phase,
        points: List<Pair<Vec2, Long>>,
    ) = PenEvent(phase, points.map { (p, t) -> PenPoint(p, p, 1f, 0f, t) }, Modifiers.None, eraser = false)

    /** Draws [points] 10 ms apart, then optionally holds still for [holdMillis] before lifting. */
    private fun draw(
        points: List<Vec2>,
        holdMillis: Long = 0,
    ): ToolUpdate {
        val tool = PencilTool({ id })
        tool.onPen(event(Phase.Down, listOf(points.first() to 0L)), context)
        val timed = points.drop(1).mapIndexed { i, p -> p to (i + 1) * 10L }
        tool.onPen(event(Phase.Move, timed), context)
        val end = timed.last()
        return tool.onPen(event(Phase.Up, listOf(end.first to end.second + holdMillis)), context)
    }

    private val circle =
        (0..60).map {
            val a = it / 60.0 * 2 * PI
            Vec2(300 + 80 * cos(a), 300 + 80 * sin(a))
        }

    @Test
    fun a_quick_stroke_becomes_a_smooth_path_with_few_curves() {
        val update = draw(circle)
        val path = update.commit!!.apply(doc).node(id) as PathNode
        assertThat(path.network.segments.size).isLessThan(12)
        assertThat(update.selection).isEqualTo(setOf(id))
    }

    @Test
    fun holding_at_the_end_snaps_to_the_recognised_shape() {
        val node = draw(circle, holdMillis = 600).commit!!.apply(doc).node(id)
        assertThat(node).isNotNull().isInstanceOf(ShapeNode::class)
        assertThat((node as ShapeNode).shape).isInstanceOf(ShapeSpec.Ellipse::class)
        assertThat(node.transform.tx).isEqualTo(220.0)
    }

    @Test
    fun holding_on_something_unrecognisable_keeps_the_smoothed_stroke() {
        val squiggle = (0..40).map { Vec2(it * 10.0, if (it % 2 == 0) 0.0 else 40.0) }
        assertThat(
            draw(squiggle, holdMillis = 600).commit!!.apply(doc).node(id),
        ).isNotNull().isInstanceOf(PathNode::class)
    }

    @Test
    fun strokes_inside_a_frame_go_into_it() {
        val line = (0..20).map { Vec2(2010.0 + it * 5, 50.0) }
        val result = draw(line, holdMillis = 600).commit!!.apply(doc)
        assertThat(result.parentOf(id)).isEqualTo(Document.Parent.OfNode(frame.id))
        assertThat((result.node(id) as PathNode).transform).isEqualTo(Affine.translate(10.0, 50.0))
    }

    @Test
    fun preview_while_drawing_and_nothing_for_a_tap_or_cancel() {
        val tool = PencilTool({ id })
        tool.onPen(event(Phase.Down, listOf(Vec2.Zero to 0L)), context)
        assertThat(tool.onPen(event(Phase.Move, listOf(Vec2(50.0, 0.0) to 10L)), context).pending).isNotNull()
        assertThat(tool.onPen(event(Phase.Cancel, listOf(Vec2(50.0, 0.0) to 20L)), context).commit).isNull()

        tool.onPen(event(Phase.Down, listOf(Vec2.Zero to 0L)), context)
        assertThat(tool.onPen(event(Phase.Up, listOf(Vec2.Zero to 5L)), context).commit).isNull()
    }
}
