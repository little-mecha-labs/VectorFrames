package com.littlemechalabs.vectorframes.core.render

import android.content.Context
import android.graphics.Canvas
import android.util.AttributeSet
import android.view.View
import com.littlemechalabs.vectorframes.core.model.Document

/**
 * The editor canvas. Renders on demand only (NFR-09): it redraws when the document or the
 * viewport changes, never in a loop. Pen input routing and low-latency ink attach here in M1.
 */
class DocumentCanvasView
    @JvmOverloads
    constructor(
        context: Context,
        attrs: AttributeSet? = null,
    ) : View(context, attrs) {
        private val renderer = DocumentRenderer()

        var document: Document? = null
            set(value) {
                if (field != value) {
                    field = value
                    invalidate()
                }
            }

        /** Zoom factor (1 = 100%) and pan offset in screen pixels. */
        var zoom: Float = 1f
            set(value) {
                field = value.coerceIn(MIN_ZOOM, MAX_ZOOM)
                invalidate()
            }
        var panX: Float = 0f
        var panY: Float = 0f

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val doc = document ?: return
            val save = canvas.save()
            canvas.translate(panX, panY)
            canvas.scale(zoom, zoom)
            renderer.drawPage(canvas, doc)
            canvas.restoreToCount(save)
        }

        private companion object {
            const val MIN_ZOOM = 0.01f
            const val MAX_ZOOM = 64f
        }
    }
