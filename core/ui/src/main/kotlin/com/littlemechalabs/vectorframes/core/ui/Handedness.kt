package com.littlemechalabs.vectorframes.core.ui

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Which hand holds the pen (INP-07). Layouts put the tool rail on the pen side and the
 * modifier strip on the other side, and mirror for left-handed users.
 */
enum class Handedness {
    Right,
    Left,
}

val LocalHandedness = staticCompositionLocalOf { Handedness.Right }
