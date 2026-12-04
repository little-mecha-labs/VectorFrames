package com.littlemechalabs.vectorframes.feature.editor.tools

import assertk.assertThat
import assertk.assertions.isEqualTo
import com.littlemechalabs.vectorframes.core.model.AddNode
import com.littlemechalabs.vectorframes.core.model.Document
import com.littlemechalabs.vectorframes.core.model.FrameNode
import com.littlemechalabs.vectorframes.core.model.NodeId
import com.littlemechalabs.vectorframes.core.model.ShapeNode
import com.littlemechalabs.vectorframes.core.model.ShapeSpec
import org.junit.Test

class LayersTest {
    @Test
    fun rows_list_top_most_first_with_children_indented() {
        val base = Document.blank()
        val page = Document.Parent.OfPage(base.pages.first().id)
        val frame = FrameNode(NodeId("f"), "Phone", 360.0, 800.0)
        val doc =
            listOf(
                AddNode(ShapeNode(NodeId("bg"), "Background", ShapeSpec.Rectangle(1.0, 1.0)), page),
                AddNode(frame, page),
                AddNode(
                    ShapeNode(NodeId("a"), "Button", ShapeSpec.Rectangle(1.0, 1.0)),
                    Document.Parent.OfNode(frame.id),
                ),
                AddNode(
                    ShapeNode(NodeId("b"), "Title", ShapeSpec.Rectangle(1.0, 1.0)),
                    Document.Parent.OfNode(frame.id),
                ),
            ).fold(base) { d, c -> c.apply(d) }

        assertThat(doc.layerRows().map { it.name to it.depth })
            .isEqualTo(listOf("Phone" to 0, "Title" to 1, "Button" to 1, "Background" to 0))
    }
}
