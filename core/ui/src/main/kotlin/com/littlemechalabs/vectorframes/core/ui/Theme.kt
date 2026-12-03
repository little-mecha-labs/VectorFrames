package com.littlemechalabs.vectorframes.core.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors =
    lightColorScheme(
        primary = Color(0xFF2B2B2B),
        onPrimary = Color.White,
        secondary = VectorFramesColors.Selection,
        surface = Color(0xFFFAFAFA),
        surfaceVariant = Color(0xFFEDEDED),
        background = Color(0xFFF2F2F2),
    )

private val DarkColors =
    darkColorScheme(
        primary = Color(0xFFE6E6E6),
        onPrimary = Color(0xFF1A1A1A),
        secondary = VectorFramesColors.Selection,
        surface = Color(0xFF1E1E1E),
        surfaceVariant = Color(0xFF2A2A2A),
        background = Color(0xFF141414),
    )

@Composable
fun VectorFramesTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
