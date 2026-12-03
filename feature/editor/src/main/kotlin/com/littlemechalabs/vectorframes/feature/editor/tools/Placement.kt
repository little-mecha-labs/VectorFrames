package com.littlemechalabs.vectorframes.feature.editor.tools

import com.littlemechalabs.vectorframes.core.geometry.Affine
import com.littlemechalabs.vectorframes.core.geometry.Vec2
import com.littlemechalabs.vectorframes.core.model.Document
import com.littlemechalabs.vectorframes.core.model.frameAt
import com.littlemechalabs.vectorframes.core.model.worldTransform

/** Where new content drawn at a page point goes: inside the frame under it, or on the page. */
internal data class Placement(
    val parent: Document.Parent,
    /** Page → parent coordinates. */
    val toParent: Affine,
) {
    /** Page → parent for directions (handles), ignoring translation. */
    val toParentLinear: Affine get() = toParent.copy(tx = 0.0, ty = 0.0)
}

internal fun ToolContext.placementAt(point: Vec2): Placement {
    val frame = document.frameAt(pageId, point)
    return Placement(
        parent = frame?.let { Document.Parent.OfNode(it) } ?: Document.Parent.OfPage(pageId),
        toParent = frame?.let { document.worldTransform(it).inverse() } ?: Affine.Identity,
    )
}
