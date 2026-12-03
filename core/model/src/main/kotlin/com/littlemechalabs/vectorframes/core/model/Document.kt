package com.littlemechalabs.vectorframes.core.model

import kotlinx.serialization.Serializable

/** Light neutral grey canvas behind frames. */
val DefaultPageBackground = Color(0xFFF5F5F5)

@Serializable
data class Page(
    val id: PageId,
    val name: String,
    val background: Color = DefaultPageBackground,
    /** Top-level nodes on the page, in z-order (first = bottom). */
    val children: List<NodeId> = emptyList(),
)

/**
 * An immutable document snapshot. Every edit produces a new [Document] (DESIGN §7.3).
 *
 * The flat [nodes] map plus child-id lists keeps lookups O(1) and reparenting cheap. Collections
 * are plain read-only Kotlin collections for now; switching to persistent collections for
 * structural sharing is a performance task once real documents exist.
 */
@Serializable
data class Document(
    val formatVersion: Int = CURRENT_FORMAT_VERSION,
    val name: String,
    val pages: List<Page>,
    val nodes: Map<NodeId, Node> = emptyMap(),
) {
    init {
        require(pages.isNotEmpty()) { "A document needs at least one page" }
    }

    fun node(id: NodeId): Node? = nodes[id]

    fun page(id: PageId): Page? = pages.firstOrNull { it.id == id }

    /** The page or container that holds [id] directly. */
    fun parentOf(id: NodeId): Parent? {
        pages.firstOrNull { id in it.children }?.let { return Parent.OfPage(it.id) }
        return nodes.values
            .filterIsInstance<ContainerNode>()
            .firstOrNull { id in it.children }
            ?.let { Parent.OfNode(it.id) }
    }

    /** [id] and all nodes nested inside it. */
    fun subtree(id: NodeId): List<NodeId> {
        val node = nodes[id] ?: return emptyList()
        val children = (node as? ContainerNode)?.children.orEmpty()
        return listOf(id) + children.flatMap(::subtree)
    }

    sealed interface Parent {
        data class OfPage(
            val pageId: PageId,
        ) : Parent

        data class OfNode(
            val nodeId: NodeId,
        ) : Parent
    }

    companion object {
        /** Version of the saved model; bump with a migration in core:io (NFR-11). */
        const val CURRENT_FORMAT_VERSION = 1

        fun blank(name: String = "Untitled"): Document =
            Document(
                name = name,
                pages = listOf(Page(PageId.random(), "Page 1")),
            )
    }
}
