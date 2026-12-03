package com.littlemechalabs.vectorframes.core.model

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Holds the current [Document] and its undo/redo history.
 *
 * Because documents are immutable, undo history is a list of previous snapshots. History is
 * unlimited within a session (OBJ-09); persistence of at least 100 steps is handled by core:data.
 */
class DocumentStore(
    initial: Document,
) {
    private val state = MutableStateFlow(initial)
    private val undoStack = ArrayDeque<Entry>()
    private val redoStack = ArrayDeque<Entry>()

    val document: StateFlow<Document> = state.asStateFlow()

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()
    val undoLabel: String? get() = undoStack.lastOrNull()?.label
    val redoLabel: String? get() = redoStack.lastOrNull()?.label

    fun execute(command: Command) {
        val before = state.value
        val after = command.apply(before)
        if (after == before) return
        undoStack.addLast(Entry(command.label, before))
        redoStack.clear()
        state.value = after
    }

    fun undo(): Boolean {
        val entry = undoStack.removeLastOrNull() ?: return false
        redoStack.addLast(Entry(entry.label, state.value))
        state.value = entry.snapshot
        return true
    }

    fun redo(): Boolean {
        val entry = redoStack.removeLastOrNull() ?: return false
        undoStack.addLast(Entry(entry.label, state.value))
        state.value = entry.snapshot
        return true
    }

    private data class Entry(
        val label: String,
        val snapshot: Document,
    )
}
