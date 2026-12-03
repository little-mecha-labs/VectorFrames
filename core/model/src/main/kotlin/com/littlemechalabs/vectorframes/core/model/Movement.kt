package com.littlemechalabs.vectorframes.core.model

import com.littlemechalabs.vectorframes.core.geometry.Affine
import com.littlemechalabs.vectorframes.core.geometry.Vec2

/** Transform of [id]'s parent in page coordinates (identity for top-level nodes). */
fun Document.parentWorldTransform(id: NodeId): Affine =
    when (val parent = parentOf(id)) {
        is Document.Parent.OfNode -> worldTransform(parent.nodeId)
        else -> Affine.Identity
    }

/** [id]'s new local transform after moving it by [delta] in page coordinates. */
fun Document.transformMovedBy(
    id: NodeId,
    delta: Vec2,
): Affine {
    val node = requireNotNull(node(id)) { "No node $id" }
    val inverseParent = parentWorldTransform(id).inverse() ?: return node.transform
    val localDelta = inverseParent.copy(tx = 0.0, ty = 0.0).apply(delta)
    return Affine.translate(localDelta.x, localDelta.y) * node.transform
}

/** The top-most visible, unlocked top-level frame on [pageId] containing [point]. */
fun Document.frameAt(
    pageId: PageId,
    point: Vec2,
): NodeId? =
    page(pageId)?.children?.asReversed()?.firstOrNull { id ->
        val node = node(id)
        node is FrameNode && node.visible && !node.locked && contains(id, point, 0.0)
    }
