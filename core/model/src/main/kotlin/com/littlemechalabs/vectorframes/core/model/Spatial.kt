package com.littlemechalabs.vectorframes.core.model

import com.littlemechalabs.vectorframes.core.geometry.Affine
import com.littlemechalabs.vectorframes.core.geometry.Rect
import com.littlemechalabs.vectorframes.core.geometry.Vec2

/** Rough text metrics until real font measurement lands with the text tool (VEC-08). */
private const val AVERAGE_CHAR_WIDTH_EM = 0.6
private const val LINE_HEIGHT_EM = 1.2

/** Transform from the node's local coordinates to page (document) coordinates. */
fun Document.worldTransform(id: NodeId): Affine {
    val node = requireNotNull(node(id)) { "No node $id" }
    return when (val parent = parentOf(id)) {
        is Document.Parent.OfNode -> worldTransform(parent.nodeId) * node.transform
        is Document.Parent.OfPage, null -> node.transform
    }
}

/** Bounds of [id] in its own local coordinates, or null for empty content. */
fun Document.localBounds(id: NodeId): Rect? =
    when (val node = node(id)) {
        null -> {
            null
        }

        is FrameNode -> {
            Rect(0.0, 0.0, node.width, node.height)
        }

        is GroupNode -> {
            node.children
                .mapNotNull { child ->
                    val childNode = node(child) ?: return@mapNotNull null
                    localBounds(child)?.let { corners(it).map(childNode.transform::apply) }
                }.flatten()
                .let(Rect::fromPoints)
        }

        is ShapeNode -> {
            when (val shape = node.shape) {
                is ShapeSpec.Rectangle -> Rect(0.0, 0.0, shape.width, shape.height)
                is ShapeSpec.Ellipse -> Rect(0.0, 0.0, shape.width, shape.height)
            }
        }

        is PathNode -> {
            node.network.bounds()
        }

        is TextNode -> {
            val width = node.boxWidth ?: (node.text.length * node.fontSize * AVERAGE_CHAR_WIDTH_EM)
            Rect(0.0, 0.0, width, node.fontSize * LINE_HEIGHT_EM)
        }
    }

/** The four corners of [id]'s local bounds in page coordinates (rotated nodes give a rotated quad). */
fun Document.worldCorners(id: NodeId): List<Vec2> {
    val bounds = localBounds(id) ?: return emptyList()
    val transform = worldTransform(id)
    return corners(bounds).map(transform::apply)
}

/** Axis-aligned page-space bounds of [id]. */
fun Document.worldBounds(id: NodeId): Rect? = Rect.fromPoints(worldCorners(id))

/**
 * The node a pen tap at [point] (page coordinates) selects on [pageId], top-most first.
 *
 * Selection rules: frames act like artboards, so their children are selected directly and the
 * frame itself only when its empty area is hit; groups are selected as a whole. Hidden and
 * locked nodes are skipped. [tolerance] widens hit areas (in page units) for pen precision.
 */
fun Document.hitTest(
    pageId: PageId,
    point: Vec2,
    tolerance: Double = 0.0,
): NodeId? {
    val page = page(pageId) ?: return null
    return hitAmong(page.children, point, tolerance)
}

private fun Document.hitAmong(
    children: List<NodeId>,
    point: Vec2,
    tolerance: Double,
): NodeId? =
    children.asReversed().firstNotNullOfOrNull { id ->
        when (val node = node(id)?.takeIf { it.visible && !it.locked }) {
            null -> null
            is FrameNode -> hitAmong(node.children, point, tolerance) ?: id.takeIf { contains(id, point, tolerance) }
            is GroupNode -> id.takeIf { hitAmong(node.children, point, tolerance) != null }
            else -> id.takeIf { contains(id, point, tolerance) }
        }
    }

internal fun Document.contains(
    id: NodeId,
    point: Vec2,
    tolerance: Double,
): Boolean {
    val bounds = localBounds(id) ?: return false
    val inverse = worldTransform(id).inverse() ?: return false
    val local = inverse.apply(point)
    // Tolerance is in page units; convert to local units using the transform's scale.
    val scale = kotlin.math.sqrt(kotlin.math.abs(inverse.determinant))
    return local in bounds.inflate(tolerance * scale)
}

private fun corners(rect: Rect) =
    listOf(
        Vec2(rect.left, rect.top),
        Vec2(rect.right, rect.top),
        Vec2(rect.right, rect.bottom),
        Vec2(rect.left, rect.bottom),
    )
