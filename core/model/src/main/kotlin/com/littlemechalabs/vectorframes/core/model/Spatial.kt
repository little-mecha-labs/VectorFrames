package com.littlemechalabs.vectorframes.core.model

import com.littlemechalabs.vectorframes.core.geometry.Affine
import com.littlemechalabs.vectorframes.core.geometry.Rect
import com.littlemechalabs.vectorframes.core.geometry.Vec2
import com.littlemechalabs.vectorframes.core.geometry.distanceTo
import com.littlemechalabs.vectorframes.core.geometry.regionContains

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
 * With [frameArea] false, a frame's empty area doesn't count (the eraser must never delete a
 * whole screen because the stroke crossed its background).
 */
fun Document.hitTest(
    pageId: PageId,
    point: Vec2,
    tolerance: Double = 0.0,
    frameArea: Boolean = true,
): NodeId? {
    val page = page(pageId) ?: return null
    return hitAmong(page.children, point, tolerance, frameArea)
}

private fun Document.hitAmong(
    children: List<NodeId>,
    point: Vec2,
    tolerance: Double,
    frameArea: Boolean,
): NodeId? =
    children.asReversed().firstNotNullOfOrNull { id ->
        when (val node = node(id)?.takeIf { it.visible && !it.locked }) {
            null -> {
                null
            }

            is FrameNode -> {
                hitAmong(node.children, point, tolerance, frameArea)
                    ?: id.takeIf { frameArea && contains(id, point, tolerance) }
            }

            is GroupNode -> {
                id.takeIf { hitAmong(node.children, point, tolerance, frameArea = true) != null }
            }

            else -> {
                id.takeIf { contains(id, point, tolerance) }
            }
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
    val slop = tolerance * kotlin.math.sqrt(kotlin.math.abs(inverse.determinant))
    if (local !in bounds.inflate(slop)) return false
    return when (val node = node(id)) {
        // Paths: inside a filled region, or near the stroke (VEC-03 needs precise picking).
        is PathNode -> {
            val halfStroke = (node.stroke?.width ?: 0.0) / 2
            (node.fills.isNotEmpty() && node.network.regionContains(local)) ||
                node.network.distanceTo(local) <= slop + halfStroke
        }

        is ShapeNode -> {
            when (val shape = node.shape) {
                is ShapeSpec.Ellipse -> insideEllipse(local, shape.width, shape.height, slop)
                is ShapeSpec.Rectangle -> true
            }
        }

        else -> {
            true
        }
    }
}

private fun insideEllipse(
    p: Vec2,
    width: Double,
    height: Double,
    slop: Double,
): Boolean {
    val rx = width / 2 + slop
    val ry = height / 2 + slop
    if (rx <= 0 || ry <= 0) return false
    val dx = (p.x - width / 2) / rx
    val dy = (p.y - height / 2) / ry
    return dx * dx + dy * dy <= 1.0
}

private fun corners(rect: Rect) =
    listOf(
        Vec2(rect.left, rect.top),
        Vec2(rect.right, rect.top),
        Vec2(rect.right, rect.bottom),
        Vec2(rect.left, rect.bottom),
    )
