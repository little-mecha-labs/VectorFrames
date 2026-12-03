package com.littlemechalabs.vectorframes.feature.editor.tools

import com.littlemechalabs.vectorframes.core.geometry.Vec2
import com.littlemechalabs.vectorframes.core.input.Modifiers
import com.littlemechalabs.vectorframes.core.input.PenEvent
import com.littlemechalabs.vectorframes.core.input.PenPoint

internal fun pen(
    phase: PenEvent.Phase,
    x: Double,
    y: Double,
    modifiers: Modifiers = Modifiers.None,
) = PenEvent(phase, listOf(PenPoint(Vec2(x, y), Vec2(x, y), 1f, 0f, 0L)), modifiers, eraser = false)
