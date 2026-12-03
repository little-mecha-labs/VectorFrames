package com.littlemechalabs.vectorframes.core.model

import assertk.assertFailure
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isInstanceOf
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import com.littlemechalabs.vectorframes.core.geometry.Affine
import com.littlemechalabs.vectorframes.core.model.Fixtures.frameId
import com.littlemechalabs.vectorframes.core.model.Fixtures.pageId
import com.littlemechalabs.vectorframes.core.model.Fixtures.pathId
import com.littlemechalabs.vectorframes.core.model.Fixtures.rectId
import com.littlemechalabs.vectorframes.core.model.Fixtures.textId
import org.junit.jupiter.api.Test

class CommandTest {
    private val doc = Fixtures.populated

    @Test
    fun `add places nodes in z-order under their parent`() {
        assertThat(doc.page(pageId)!!.children).containsExactly(frameId)
        assertThat((doc.node(frameId) as FrameNode).children).containsExactly(rectId, pathId, textId)
        assertThat(doc.parentOf(rectId)).isEqualTo(Document.Parent.OfNode(frameId))
        assertThat(doc.parentOf(frameId)).isEqualTo(Document.Parent.OfPage(pageId))
    }

    @Test
    fun `add at index inserts below existing nodes`() {
        val extra = Fixtures.rect.copy(id = NodeId("bottom"))
        val result = AddNode(extra, Document.Parent.OfNode(frameId), index = 0).apply(doc)
        assertThat((result.node(frameId) as FrameNode).children.first()).isEqualTo(NodeId("bottom"))
    }

    @Test
    fun `add rejects duplicate ids and non-container parents`() {
        assertFailure { AddNode(Fixtures.rect, Document.Parent.OfNode(frameId)).apply(doc) }
        val child = Fixtures.rect.copy(id = NodeId("x"))
        assertFailure { AddNode(child, Document.Parent.OfNode(rectId)).apply(doc) }
    }

    @Test
    fun `remove deletes the whole subtree`() {
        val result = RemoveNode(frameId).apply(doc)
        assertThat(result.nodes.keys).isEmpty()
        assertThat(result.page(pageId)!!.children).isEmpty()
    }

    @Test
    fun `remove of unknown node changes nothing`() {
        assertThat(RemoveNode(NodeId("missing")).apply(doc)).isEqualTo(doc)
    }

    @Test
    fun `transform and rename update a single node`() {
        val moved = SetTransform(rectId, Affine.translate(1.0, 2.0)).apply(doc)
        assertThat(moved.node(rectId)!!.transform).isEqualTo(Affine.translate(1.0, 2.0))
        val renamed = Rename(textId, "Heading").apply(doc)
        assertThat(renamed.node(textId)!!.name).isEqualTo("Heading")
        assertFailure { Rename(NodeId("missing"), "x").apply(doc) }
    }

    @Test
    fun `batch applies commands in order`() {
        val result =
            Batch("Tidy", listOf(Rename(rectId, "Primary"), SetTransform(rectId, Affine.Identity))).apply(doc)
        assertThat(result.node(rectId)!!.name).isEqualTo("Primary")
        assertThat(result.node(rectId)!!.transform).isEqualTo(Affine.Identity)
    }

    @Test
    fun `subtree and parent of unknown ids`() {
        assertThat(doc.subtree(NodeId("missing"))).isEmpty()
        assertThat(doc.parentOf(NodeId("missing"))).isNull()
        assertThat(
            Document
                .blank()
                .pages
                .single()
                .name,
        ).isEqualTo("Page 1")
        assertThat(doc.node(frameId)).isNotNull().isInstanceOf(ContainerNode::class)
    }

    @Test
    fun `set path network replaces the network of paths only`() {
        val network =
            com.littlemechalabs.vectorframes.core.geometry.VectorNetwork.polyline(
                listOf(
                    com.littlemechalabs.vectorframes.core.geometry.Vec2.Zero,
                    com.littlemechalabs.vectorframes.core.geometry
                        .Vec2(1.0, 1.0),
                ),
            )
        val result = SetPathNetwork(pathId, network).apply(doc)
        assertThat((result.node(pathId) as PathNode).network).isEqualTo(network)
        assertFailure { SetPathNetwork(rectId, network).apply(doc) }
    }
}
