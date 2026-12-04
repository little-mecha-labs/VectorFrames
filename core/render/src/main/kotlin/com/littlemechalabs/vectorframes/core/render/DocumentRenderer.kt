package com.littlemechalabs.vectorframes.core.render

import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Path
import android.graphics.RectF
import com.littlemechalabs.vectorframes.core.geometry.Affine
import com.littlemechalabs.vectorframes.core.geometry.CubicBezier
import com.littlemechalabs.vectorframes.core.geometry.Rect
import com.littlemechalabs.vectorframes.core.geometry.VectorNetwork
import com.littlemechalabs.vectorframes.core.geometry.Viewport
import com.littlemechalabs.vectorframes.core.model.ContainerNode
import com.littlemechalabs.vectorframes.core.model.Document
import com.littlemechalabs.vectorframes.core.model.FrameNode
import com.littlemechalabs.vectorframes.core.model.GroupNode
import com.littlemechalabs.vectorframes.core.model.Node
import com.littlemechalabs.vectorframes.core.model.NodeId
import com.littlemechalabs.vectorframes.core.model.PathNode
import com.littlemechalabs.vectorframes.core.model.ShapeNode
import com.littlemechalabs.vectorframes.core.model.ShapeSpec
import com.littlemechalabs.vectorframes.core.model.TextNode
import com.littlemechalabs.vectorframes.core.model.worldBounds
import android.graphics.Paint as AndroidPaint
import com.littlemechalabs.vectorframes.core.model.Paint as VfPaint

/**
 * Draws a document page onto an Android [Canvas]. This is the straightforward first renderer;
 * path caching, spatial indexing and tiling (DESIGN §7.5) come in M0/M1.
 */
class DocumentRenderer {
    private val fillPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply { style = AndroidPaint.Style.FILL }
    private val strokePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply { style = AndroidPaint.Style.STROKE }
    private val textPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG)
    private val rect = RectF()
    private val path = Path()
    private val matrix = Matrix()

    fun drawPage(
        canvas: Canvas,
        document: Document,
        pageIndex: Int = 0,
    ) {
        val page = document.pages.getOrNull(pageIndex) ?: return
        canvas.drawColor(page.background.argb.toInt())
        page.children.forEach { drawNode(canvas, document, it) }
    }

    /** Draws the first page scaled to fit a [width]×[height] area (home-screen thumbnails, DOC-01). */
    fun drawThumbnail(
        canvas: Canvas,
        document: Document,
        width: Float,
        height: Float,
        padding: Float,
    ) {
        val page = document.pages.firstOrNull() ?: return
        canvas.drawColor(page.background.argb.toInt())
        val bounds = page.children.mapNotNull(document::worldBounds).reduceOrNull(Rect::union) ?: return
        val viewport = Viewport.fit(bounds, width.toDouble(), height.toDouble(), padding.toDouble())
        val save = canvas.save()
        canvas.concat(viewport.transform.toMatrix(Matrix()))
        drawPage(canvas, document)
        canvas.restoreToCount(save)
    }

    private fun drawNode(
        canvas: Canvas,
        document: Document,
        id: NodeId,
    ) {
        val node = document.node(id) ?: return
        if (!node.visible) return
        val save = canvas.save()
        canvas.concat(node.transform.toMatrix(matrix))
        when (node) {
            is FrameNode -> drawFrame(canvas, document, node)
            is GroupNode -> drawChildren(canvas, document, node)
            is ShapeNode -> drawShape(canvas, node)
            is PathNode -> drawPath(canvas, node)
            is TextNode -> drawText(canvas, node)
        }
        canvas.restoreToCount(save)
    }

    private fun drawFrame(
        canvas: Canvas,
        document: Document,
        frame: FrameNode,
    ) {
        rect.set(0f, 0f, frame.width.toFloat(), frame.height.toFloat())
        frame.fills.forEach { fill -> if (fillPaint.setFrom(fill, frame)) canvas.drawRect(rect, fillPaint) }
        if (frame.clipContent) canvas.clipRect(rect)
        drawChildren(canvas, document, frame)
    }

    private fun drawChildren(
        canvas: Canvas,
        document: Document,
        container: ContainerNode,
    ) = container.children.forEach { drawNode(canvas, document, it) }

    private fun drawShape(
        canvas: Canvas,
        node: ShapeNode,
    ) {
        path.reset()
        when (val shape = node.shape) {
            is ShapeSpec.Rectangle -> {
                rect.set(0f, 0f, shape.width.toFloat(), shape.height.toFloat())
                val radii = shape.cornerRadii.flatMap { listOf(it.toFloat(), it.toFloat()) }.toFloatArray()
                path.addRoundRect(rect, radii, Path.Direction.CW)
            }

            is ShapeSpec.Ellipse -> {
                rect.set(0f, 0f, shape.width.toFloat(), shape.height.toFloat())
                path.addOval(rect, Path.Direction.CW)
            }
        }
        fillAndStroke(canvas, node, node.fills, node.stroke)
    }

    private fun drawPath(
        canvas: Canvas,
        node: PathNode,
    ) {
        // Fill closed regions, then stroke every segment (open ends and branches included).
        node.network.regionContours().forEach { region ->
            path.reset()
            path.fillType =
                if (region.fillRule == VectorNetwork.FillRule.EvenOdd) Path.FillType.EVEN_ODD else Path.FillType.WINDING
            region.contours.forEach(path::addContour)
            node.fills.forEach { fill -> if (fillPaint.setFrom(fill, node)) canvas.drawPath(path, fillPaint) }
        }
        path.reset()
        path.fillType = Path.FillType.WINDING
        path.addNetwork(node.network)
        fillAndStroke(canvas, node, emptyList(), node.stroke)
    }

    private fun drawText(
        canvas: Canvas,
        node: TextNode,
    ) {
        textPaint.textSize = node.fontSize.toFloat()
        if (!textPaint.setFrom(node.fill, node)) return
        canvas.drawText(node.text, 0f, -textPaint.ascent(), textPaint)
    }

    private fun fillAndStroke(
        canvas: Canvas,
        node: Node,
        fills: List<VfPaint>,
        stroke: com.littlemechalabs.vectorframes.core.model.Stroke?,
    ) {
        fills.forEach { fill -> if (fillPaint.setFrom(fill, node)) canvas.drawPath(path, fillPaint) }
        if (stroke != null && strokePaint.setFrom(stroke.paint, node)) {
            strokePaint.strokeWidth = stroke.width.toFloat()
            canvas.drawPath(path, strokePaint)
        }
    }
}

/** Sets color and alpha; returns false for paints not supported yet (gradients render in M1). */
private fun AndroidPaint.setFrom(
    paint: VfPaint,
    node: Node,
): Boolean =
    when (paint) {
        is VfPaint.Solid -> {
            color = paint.color.argb.toInt()
            alpha = (alpha * paint.opacity * node.opacity).toInt().coerceIn(0, MAX_ALPHA)
            true
        }

        is VfPaint.LinearGradient -> {
            false
        }
    }

private const val MAX_ALPHA = 255

internal fun Affine.toMatrix(target: Matrix): Matrix =
    target.apply {
        setValues(
            floatArrayOf(
                a.toFloat(),
                c.toFloat(),
                tx.toFloat(),
                b.toFloat(),
                d.toFloat(),
                ty.toFloat(),
                0f,
                0f,
                1f,
            ),
        )
    }

/** Adds a closed contour of chained curves. */
internal fun Path.addContour(curves: List<CubicBezier>) {
    val start = curves.firstOrNull()?.p0 ?: return
    moveTo(start.x.toFloat(), start.y.toFloat())
    curves.forEach { curve ->
        cubicTo(
            curve.p1.x.toFloat(),
            curve.p1.y.toFloat(),
            curve.p2.x.toFloat(),
            curve.p2.y.toFloat(),
            curve.p3.x.toFloat(),
            curve.p3.y.toFloat(),
        )
    }
    close()
}

/** Adds every segment of a vector network as a separate cubic; regions fill via the closed loops. */
internal fun Path.addNetwork(network: VectorNetwork) {
    network.segments.indices.forEach { index ->
        val curve = network.curveOf(index)
        moveTo(curve.p0.x.toFloat(), curve.p0.y.toFloat())
        cubicTo(
            curve.p1.x.toFloat(),
            curve.p1.y.toFloat(),
            curve.p2.x.toFloat(),
            curve.p2.y.toFloat(),
            curve.p3.x.toFloat(),
            curve.p3.y.toFloat(),
        )
    }
}
