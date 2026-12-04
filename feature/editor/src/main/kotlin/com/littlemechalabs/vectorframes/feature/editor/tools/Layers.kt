package com.littlemechalabs.vectorframes.feature.editor.tools

import com.littlemechalabs.vectorframes.core.model.ContainerNode
import com.littlemechalabs.vectorframes.core.model.Document
import com.littlemechalabs.vectorframes.core.model.NodeId

/** One row of the layers panel (OBJ-05). */
data class LayerRow(
    val id: NodeId,
    val name: String,
    val depth: Int,
    val visible: Boolean,
    val locked: Boolean,
)

/** The first page's layer tree, top-most layer first (as in design tools), children indented. */
fun Document.layerRows(): List<LayerRow> {
    val page = pages.firstOrNull() ?: return emptyList()
    val rows = mutableListOf<LayerRow>()

    fun visit(
        ids: List<NodeId>,
        depth: Int,
    ) {
        ids.asReversed().forEach { id ->
            val node = node(id) ?: return@forEach
            rows += LayerRow(id, node.name, depth, node.visible, node.locked)
            if (node is ContainerNode) visit(node.children, depth + 1)
        }
    }
    visit(page.children, 0)
    return rows
}
