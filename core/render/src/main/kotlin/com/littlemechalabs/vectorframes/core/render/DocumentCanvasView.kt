package com.littlemechalabs.vectorframes.core.render

import android.content.Context
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import com.littlemechalabs.vectorframes.core.geometry.Rect
import com.littlemechalabs.vectorframes.core.geometry.Vec2
import com.littlemechalabs.vectorframes.core.geometry.Viewport
import com.littlemechalabs.vectorframes.core.input.InputListener
import com.littlemechalabs.vectorframes.core.input.InputRouter
import com.littlemechalabs.vectorframes.core.input.Modifiers
import com.littlemechalabs.vectorframes.core.input.MotionEventAdapter
import com.littlemechalabs.vectorframes.core.input.PalmRejection
import com.littlemechalabs.vectorframes.core.input.PenEvent
import com.littlemechalabs.vectorframes.core.model.Document
import com.littlemechalabs.vectorframes.core.model.worldBounds

/** Selection and hover outlines, in page coordinates; drawn in screen space at constant width. */
data class CanvasOverlay(
    val selection: List<List<Vec2>> = emptyList(),
    val hover: List<Vec2>? = null,
)

/**
 * The editor canvas (DESIGN §7.5): renders the document through the [Viewport], routes pen and
 * touch through [InputRouter], and draws overlays. Renders on demand only (NFR-09).
 */
class DocumentCanvasView
    @JvmOverloads
    constructor(
        context: Context,
        attrs: AttributeSet? = null,
    ) : View(context, attrs) {
        /** Receives pen strokes, hover, viewport changes and undo/redo gestures. */
        var listener: InputListener? = null

        private val density = resources.displayMetrics.density
        private val router =
            InputRouter(
                listener = Forwarder(),
                palmRejection =
                    PalmRejection(
                        maxFingerSizePx = PALM_SIZE_DP * density,
                        penExclusionRadiusPx =
                            PEN_EXCLUSION_DP * density,
                    ),
            )
        private val adapter = MotionEventAdapter(router)
        private val renderer = DocumentRenderer()
        private val matrix = Matrix()
        private val outline = Path()
        private val selectionPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = SELECTION_STROKE_DP * density
                color = SELECTION_COLOR
            }
        private val hoverPaint = Paint(selectionPaint).apply { strokeWidth = HOVER_STROKE_DP * density }
        private var fitted = false

        var document: Document? = null
            set(value) {
                if (field != value) {
                    field = value
                    invalidate()
                }
            }

        var overlay: CanvasOverlay = CanvasOverlay()
            set(value) {
                if (field != value) {
                    field = value
                    invalidate()
                }
            }

        var rightHanded: Boolean
            get() = router.rightHanded
            set(value) {
                router.rightHanded = value
            }

        var stripModifiers: Modifiers
            get() = router.stripModifiers
            set(value) {
                router.stripModifiers = value
            }

        val viewport: Viewport get() = router.viewport

        /** Zooms to show all content on the first page (CAN-02). */
        fun zoomToFit() {
            val doc = document ?: return
            if (width == 0 || height == 0) return
            val bounds =
                doc.pages
                    .firstOrNull()
                    ?.children
                    ?.mapNotNull(doc::worldBounds)
                    ?.reduceOrNull(Rect::union)
                    ?: Rect(0.0, 0.0, width.toDouble(), height.toDouble())
            setViewport(
                Viewport.fit(
                    bounds,
                    width.toDouble(),
                    height.toDouble(),
                    padding =
                        FIT_PADDING_DP * density.toDouble(),
                ),
            )
        }

        override fun onSizeChanged(
            w: Int,
            h: Int,
            oldw: Int,
            oldh: Int,
        ) {
            super.onSizeChanged(w, h, oldw, oldh)
            if (!fitted && document != null) {
                fitted = true
                zoomToFit()
            }
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val doc = document ?: return
            if (!fitted && width > 0) {
                fitted = true
                zoomToFit()
            }
            val save = canvas.save()
            canvas.concat(viewport.transform.toMatrix(matrix))
            renderer.drawPage(canvas, doc)
            canvas.restoreToCount(save)
            overlay.hover?.let { drawQuad(canvas, it, hoverPaint) }
            overlay.selection.forEach { drawQuad(canvas, it, selectionPaint) }
        }

        override fun onTouchEvent(event: MotionEvent): Boolean =
            adapter.onTouchEvent(this, event) || super.onTouchEvent(event)

        override fun onHoverEvent(event: MotionEvent): Boolean =
            adapter.onHoverEvent(event) || super.onHoverEvent(event)

        private fun setViewport(viewport: Viewport) {
            router.viewport = viewport
            listener?.onViewportChanged(viewport)
            invalidate()
        }

        private fun drawQuad(
            canvas: Canvas,
            quad: List<Vec2>,
            paint: Paint,
        ) {
            if (quad.isEmpty()) return
            outline.reset()
            quad.forEachIndexed { index, point ->
                val screen = viewport.toScreen(point)
                if (index ==
                    0
                ) {
                    outline.moveTo(screen.x.toFloat(), screen.y.toFloat())
                } else {
                    outline.lineTo(screen.x.toFloat(), screen.y.toFloat())
                }
            }
            outline.close()
            canvas.drawPath(outline, paint)
        }

        private inner class Forwarder : InputListener {
            override fun onPen(event: PenEvent) {
                listener?.onPen(event)
            }

            override fun onHover(document: Vec2?) {
                listener?.onHover(document)
            }

            override fun onViewportChanged(viewport: Viewport) {
                listener?.onViewportChanged(viewport)
                invalidate()
            }

            override fun onModifiersChanged(modifiers: Modifiers) {
                listener?.onModifiersChanged(modifiers)
            }

            override fun onUndoGesture() {
                listener?.onUndoGesture()
            }

            override fun onRedoGesture() {
                listener?.onRedoGesture()
            }
        }

        private companion object {
            const val PALM_SIZE_DP = 40f
            const val PEN_EXCLUSION_DP = 96f
            const val FIT_PADDING_DP = 48f
            const val SELECTION_STROKE_DP = 1.5f
            const val HOVER_STROKE_DP = 1f
            const val SELECTION_COLOR = 0xFF1E6BFF.toInt()
        }
    }
