package com.littlemechalabs.vectorframes.core.model

import com.littlemechalabs.vectorframes.core.geometry.Affine
import com.littlemechalabs.vectorframes.core.geometry.VectorNetwork

/**
 * A single user-visible edit. Tools emit commands; [DocumentStore] applies them and records
 * undo history (DESIGN §7.3). A drag gesture commits exactly one command on release.
 */
sealed interface Command {
    /** Short label for undo/redo UI, e.g. "Move". */
    val label: String

    fun apply(document: Document): Document
}

/** Adds [node] (and nothing else) to a page or container at [index] (null = on top). */
data class AddNode(
    val node: Node,
    val parent: Document.Parent,
    val index: Int? = null,
) : Command {
    override val label = "Add ${node.name}"

    override fun apply(document: Document): Document {
        require(node.id !in document.nodes) { "Node ${node.id} already exists" }
        val withNode = document.copy(nodes = document.nodes + (node.id to node))
        return withNode.updateChildren(parent) { children ->
            children.toMutableList().apply { add(index?.coerceIn(0, size) ?: size, node.id) }
        }
    }
}

/** Removes a node and everything nested in it. */
data class RemoveNode(
    val id: NodeId,
) : Command {
    override val label = "Delete"

    override fun apply(document: Document): Document {
        val parent = document.parentOf(id) ?: return document
        val removed = document.subtree(id).toSet()
        return document
            .copy(nodes = document.nodes - removed)
            .updateChildren(parent) { it - id }
    }
}

/** Replaces a node's transform (move, resize, rotate). */
data class SetTransform(
    val id: NodeId,
    val transform: Affine,
) : Command {
    override val label = "Transform"

    override fun apply(document: Document): Document = document.updateNode(id) { it.withTransform(transform) }
}

data class Rename(
    val id: NodeId,
    val name: String,
) : Command {
    override val label = "Rename"

    override fun apply(document: Document): Document = document.updateNode(id) { it.withName(name) }
}

/** Replaces a path's vector network (pen tool, point editing). */
data class SetPathNetwork(
    val id: NodeId,
    val network: VectorNetwork,
) : Command {
    override val label = "Edit path"

    override fun apply(document: Document): Document =
        document.updateNode(id) { node ->
            require(node is PathNode) { "$id is not a path" }
            node.copy(network = network)
        }
}

/** Applies several commands as one undo step. */
data class Batch(
    override val label: String,
    val commands: List<Command>,
) : Command {
    override fun apply(document: Document): Document = commands.fold(document) { doc, command -> command.apply(doc) }
}

private fun Document.updateNode(
    id: NodeId,
    update: (Node) -> Node,
): Document {
    val node = requireNotNull(nodes[id]) { "No node $id" }
    return copy(nodes = nodes + (id to update(node)))
}

private fun Document.updateChildren(
    parent: Document.Parent,
    update: (List<NodeId>) -> List<NodeId>,
): Document =
    when (parent) {
        is Document.Parent.OfPage -> {
            require(page(parent.pageId) != null) { "No page ${parent.pageId}" }
            copy(pages = pages.map { if (it.id == parent.pageId) it.copy(children = update(it.children)) else it })
        }

        is Document.Parent.OfNode -> {
            val container = nodes[parent.nodeId] as? ContainerNode
            requireNotNull(container) { "${parent.nodeId} is not a container" }
            copy(nodes = nodes + (container.id to container.withChildren(update(container.children))))
        }
    }
