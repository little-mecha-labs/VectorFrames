package com.littlemechalabs.vectorframes.core.input

import android.os.Build
import android.view.MotionEvent
import android.view.View
import com.littlemechalabs.vectorframes.core.geometry.Vec2

/**
 * Feeds Android [MotionEvent]s into an [InputRouter] (INP-03): all historical samples are used,
 * pens get unbuffered dispatch, and contacts the system cancels (palm) are cancelled.
 */
class MotionEventAdapter(
    private val router: InputRouter,
    private val fingerDrawingEnabled: () -> Boolean = { false },
) {
    /** Call from [View.onTouchEvent]. Returns true when the event was consumed. */
    fun onTouchEvent(
        view: View,
        event: MotionEvent,
    ): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                val index = event.actionIndex
                if (isPen(event, index) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    // Deliver pen samples as soon as they arrive instead of once per frame.
                    view.requestUnbufferedDispatch(event)
                }
                router.down(sample(event, index))
            }

            MotionEvent.ACTION_MOVE -> {
                router.move(movedSamples(event))
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
                val cancelled = (event.flags and MotionEvent.FLAG_CANCELED) != 0
                router.up(sample(event, event.actionIndex), cancelled = cancelled)
            }

            MotionEvent.ACTION_CANCEL -> {
                for (index in 0 until event.pointerCount) router.up(sample(event, index), cancelled = true)
            }

            else -> {
                return false
            }
        }
        return true
    }

    /** Call from [View.onHoverEvent] / onGenericMotionEvent for pen hover. */
    fun onHoverEvent(event: MotionEvent): Boolean {
        if (!isPen(event, 0)) return false
        when (event.actionMasked) {
            MotionEvent.ACTION_HOVER_ENTER, MotionEvent.ACTION_HOVER_MOVE -> router.hover(sample(event, 0))
            MotionEvent.ACTION_HOVER_EXIT -> router.hover(null)
            else -> return false
        }
        return true
    }

    private fun isPen(
        event: MotionEvent,
        index: Int,
    ): Boolean {
        val type = event.getToolType(index)
        return type == MotionEvent.TOOL_TYPE_STYLUS || type == MotionEvent.TOOL_TYPE_ERASER
    }

    private fun movedSamples(event: MotionEvent): List<PointerSample> {
        val samples = ArrayList<PointerSample>((event.historySize + 1) * event.pointerCount)
        for (h in 0 until event.historySize) {
            for (p in 0 until event.pointerCount) {
                samples +=
                    PointerSample(
                        pointerId = event.getPointerId(p),
                        role = roleForToolType(event.getToolType(p), fingerDrawingEnabled()),
                        position = Vec2(event.getHistoricalX(p, h).toDouble(), event.getHistoricalY(p, h).toDouble()),
                        timeMillis = event.getHistoricalEventTime(h),
                        pressure = event.getHistoricalPressure(p, h),
                        tilt = event.getHistoricalAxisValue(MotionEvent.AXIS_TILT, p, h),
                        touchMajor = event.getHistoricalTouchMajor(p, h),
                    )
            }
        }
        for (p in 0 until event.pointerCount) samples += sample(event, p)
        return samples
    }

    private fun sample(
        event: MotionEvent,
        index: Int,
    ) = PointerSample(
        pointerId = event.getPointerId(index),
        role = roleForToolType(event.getToolType(index), fingerDrawingEnabled()),
        position = Vec2(event.getX(index).toDouble(), event.getY(index).toDouble()),
        timeMillis = event.eventTime,
        pressure = event.getPressure(index),
        tilt = event.getAxisValue(MotionEvent.AXIS_TILT, index),
        touchMajor = event.getTouchMajor(index),
    )
}
