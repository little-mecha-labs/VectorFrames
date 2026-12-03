package com.littlemechalabs.vectorframes.core.model

import assertk.assertThat
import assertk.assertions.isCloseTo
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import com.littlemechalabs.vectorframes.core.geometry.Affine
import com.littlemechalabs.vectorframes.core.geometry.Rect
import com.littlemechalabs.vectorframes.core.geometry.Vec2
import com.littlemechalabs.vectorframes.core.model.Fixtures.frameId
import com.littlemechalabs.vectorframes.core.model.Fixtures.pageId
import com.littlemechalabs.vectorframes.core.model.Fixtures.pathId
import com.littlemechalabs.vectorframes.core.model.Fixtures.rectId
import com.littlemechalabs.vectorframes.core.model.Fixtures.textId
import org.junit.jupiter.api.Test
import kotlin.math.PI

class SpatialTest {
    // Frame at (100, 50); rect inside it at (20, 700), 120×48.
    private val doc = SetTransform(frameId, Affine.translate(100.0, 50.0)).apply(Fixtures.populated)

    @Test
    fun `world transform and bounds include the parent chain`() {
        assertThat(doc.worldTransform(rectId)).isEqualTo(Affine.translate(120.0, 750.0))
        assertThat(doc.worldBounds(rectId)).isEqualTo(Rect(120.0, 750.0, 240.0, 798.0))
        assertThat(doc.worldBounds(frameId)).isEqualTo(Rect(100.0, 50.0, 460.0, 850.0))
    }

    @Test
    fun `local bounds of each node type`() {
        assertThat(doc.localBounds(pathId)).isEqualTo(Rect(0.0, 0.0, 20.0, 10.0))
        assertThat(doc.localBounds(textId)!!.height).isEqualTo(24.0 * 1.2)
        assertThat(doc.localBounds(NodeId("missing"))).isNull()
    }

    @Test
    fun `hit test prefers frame children, then the frame`() {
        assertThat(doc.hitTest(pageId, Vec2(130.0, 760.0))).isEqualTo(rectId)
        assertThat(doc.hitTest(pageId, Vec2(400.0, 400.0))).isEqualTo(frameId)
        assertThat(doc.hitTest(pageId, Vec2(0.0, 0.0))).isNull()
        assertThat(doc.hitTest(PageId("missing"), Vec2(0.0, 0.0))).isNull()
    }

    @Test
    fun `tolerance widens the hit area`() {
        val justOutside = Vec2(245.0, 760.0)
        assertThat(doc.hitTest(pageId, justOutside)).isEqualTo(frameId)
        assertThat(doc.hitTest(pageId, justOutside, tolerance = 8.0)).isEqualTo(rectId)
    }

    @Test
    fun `groups are selected as a whole and rotated nodes hit precisely`() {
        val group = GroupNode(NodeId("g"), "Group", transform = Affine.translate(1000.0, 0.0))
        val child = ShapeNode(NodeId("c"), "Box", ShapeSpec.Rectangle(100.0, 10.0), transform = Affine.rotate(PI / 2))
        val grouped =
            listOf(
                AddNode(group, Document.Parent.OfPage(pageId)),
                AddNode(child, Document.Parent.OfNode(group.id)),
            ).fold(doc) { d, c -> c.apply(d) }

        // Rotated 90°: the 100×10 box now spans x ∈ [990, 1000], y ∈ [0, 100].
        assertThat(grouped.hitTest(pageId, Vec2(995.0, 50.0))).isEqualTo(group.id)
        assertThat(grouped.hitTest(pageId, Vec2(1050.0, 5.0))).isNull()
        assertThat(grouped.worldBounds(group.id)!!.width).isCloseTo(10.0, 1e-9)
    }

    @Test
    fun `hidden and locked nodes are skipped`() {
        val locked = doc.copy(nodes = doc.nodes + (rectId to (doc.node(rectId) as ShapeNode).copy(locked = true)))
        assertThat(locked.hitTest(pageId, Vec2(130.0, 760.0))).isEqualTo(frameId)
        val hidden = doc.copy(nodes = doc.nodes + (frameId to (doc.node(frameId) as FrameNode).copy(visible = false)))
        assertThat(hidden.hitTest(pageId, Vec2(130.0, 760.0))).isNull()
    }
}
