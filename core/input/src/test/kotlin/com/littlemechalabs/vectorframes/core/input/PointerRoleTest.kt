package com.littlemechalabs.vectorframes.core.input

import android.view.MotionEvent
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isTrue
import com.littlemechalabs.vectorframes.core.geometry.Vec2
import org.junit.Test

class PointerRoleTest {
    @Test
    fun pen_draws_and_fingers_navigate_by_default() {
        assertThat(roleForToolType(MotionEvent.TOOL_TYPE_STYLUS)).isEqualTo(PointerRole.Pen)
        assertThat(roleForToolType(MotionEvent.TOOL_TYPE_ERASER)).isEqualTo(PointerRole.Eraser)
        assertThat(roleForToolType(MotionEvent.TOOL_TYPE_FINGER)).isEqualTo(PointerRole.Finger)
        assertThat(roleForToolType(MotionEvent.TOOL_TYPE_UNKNOWN)).isEqualTo(PointerRole.Rejected)
    }

    @Test
    fun finger_draws_only_in_fallback_mode() {
        assertThat(roleForToolType(MotionEvent.TOOL_TYPE_FINGER, fingerDrawingEnabled = true))
            .isEqualTo(PointerRole.Pen)
    }

    @Test
    fun held_fingers_map_to_modifiers() {
        assertThat(Modifiers.fromHeldFingers(0)).isEqualTo(Modifiers.None)
        assertThat(Modifiers.fromHeldFingers(1)).isEqualTo(Modifiers(shift = true))
        assertThat(Modifiers.fromHeldFingers(2)).isEqualTo(Modifiers(alt = true))
    }

    @Test
    fun palm_rejection_ignores_large_contacts_and_the_pen_hand_area() {
        val rules = PalmRejection(maxFingerSizePx = 60f, penExclusionRadiusPx = 80f)
        val pen = Vec2(500.0, 500.0)
        // Large contact anywhere.
        assertThat(rules.isPalm(120f, Vec2(0.0, 0.0), penPosition = null, rightHanded = true)).isTrue()
        // Below and right of the pen, right-handed: palm.
        assertThat(rules.isPalm(20f, Vec2(650.0, 700.0), pen, rightHanded = true)).isTrue()
        // Left of the pen (off hand), right-handed: a real finger.
        assertThat(rules.isPalm(20f, Vec2(100.0, 700.0), pen, rightHanded = true)).isFalse()
        // Same spot for a left-handed user is the pen-hand side.
        assertThat(rules.isPalm(20f, Vec2(100.0, 700.0), pen, rightHanded = false)).isTrue()
        // No pen nearby: fingers are fine.
        assertThat(rules.isPalm(20f, Vec2(650.0, 700.0), penPosition = null, rightHanded = true)).isFalse()
    }
}
