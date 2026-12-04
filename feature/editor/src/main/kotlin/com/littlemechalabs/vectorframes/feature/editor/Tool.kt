package com.littlemechalabs.vectorframes.feature.editor

/** Tools on the rail (DESIGN §4). Glyphs are placeholders until the icon set lands. */
enum class Tool(
    val label: String,
    val glyph: String,
    val shortcut: Char,
    /** False for tools that are planned but not built yet: shown disabled on the rail. */
    val available: Boolean = true,
) {
    Select("Select", "⬚", 'V'),
    Node("Direct select", "◇", 'A'),
    Frame("Frame", "#", 'F'),
    Rectangle("Rectangle", "▭", 'R'),
    Ellipse("Ellipse", "◯", 'O'),
    Pen("Pen", "✒", 'P'),
    Pencil("Pencil", "✎", 'N'),
    Sketch("Sketch", "✍", 'K', available = false),
    Text("Text", "T", 'T', available = false),
    Eraser("Eraser", "⌫", 'E'),
}
