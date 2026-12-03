package com.littlemechalabs.vectorframes.library.wireframe

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isInstanceOf
import assertk.assertions.isNotEmpty
import assertk.assertions.isNotNull
import com.littlemechalabs.vectorframes.core.geometry.Affine
import com.littlemechalabs.vectorframes.core.geometry.Vec2
import com.littlemechalabs.vectorframes.core.model.Document
import com.littlemechalabs.vectorframes.core.model.DocumentStore
import com.littlemechalabs.vectorframes.core.model.GroupNode
import com.littlemechalabs.vectorframes.core.model.NodeId
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource

class WireframeKitTest {
    @ParameterizedTest
    @EnumSource(WireframeItem::class)
    fun `every item inserts as one undoable group`(item: WireframeItem) {
        val doc = Document.blank()
        val page = Document.Parent.OfPage(doc.pages.first().id)
        var counter = 0
        val store = DocumentStore(doc)

        store.execute(item.insert(page, Vec2(10.0, 20.0)) { NodeId("n${counter++}") })

        val result = store.document.value
        val group =
            result.node(
                result.pages
                    .first()
                    .children
                    .single(),
            )
        assertThat(group).isNotNull().isInstanceOf(GroupNode::class)
        group as GroupNode
        assertThat(group.name).isEqualTo(item.displayName)
        assertThat(group.transform).isEqualTo(Affine.translate(10.0, 20.0))
        assertThat(group.children).isNotEmpty()
        assertThat(result.nodes.size).isEqualTo(group.children.size + 1)

        store.undo()
        assertThat(store.document.value).isEqualTo(doc)
    }
}
