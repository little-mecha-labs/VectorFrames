package com.littlemechalabs.vectorframes.feature.editor

/** Tools on the rail (DESIGN §4). Glyphs are placeholders until the icon set lands. */
enum class Tool(
    val label: String,
    val glyph: String,
    val shortcut: Char,
) {
    Select("Select", "⬚", 'V'),
    Node("Direct select", "◇", 'A'),
    Frame("Frame", "#", 'F'),
    Rectangle("Rectangle", "▭", 'R'),
    Ellipse("Ellipse", "◯", 'O'),
    Pen("Pen", "✒", 'P'),
    Pencil("Pencil", "✎", 'N'),
    Sketch("Sketch", "✍", 'K'),
    Text("Text", "T", 'T'),
    Eraser("Eraser", "⌫", 'E'),
}
