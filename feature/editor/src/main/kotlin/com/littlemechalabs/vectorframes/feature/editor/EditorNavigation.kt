package com.littlemechalabs.vectorframes.feature.editor

import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable

@Serializable
data class EditorRoute(
    val documentId: String,
)

fun NavGraphBuilder.editorScreen(onBack: () -> Unit) {
    composable<EditorRoute> {
        val viewModel: EditorViewModel = hiltViewModel()
        val state by viewModel.state.collectAsStateWithLifecycle()
        EditorScreen(
            state = state,
            actions =
                EditorActions(
                    onBack = onBack,
                    onUndo = viewModel::undo,
                    onRedo = viewModel::redo,
                    onSelectTool = viewModel::selectTool,
                    onInsert = viewModel::insert,
                    onPen = viewModel::onPen,
                    onHover = viewModel::onHover,
                    onViewportChanged = viewModel::onViewportChanged,
                    onToggleShift = viewModel::toggleStripShift,
                    onToggleAlt = viewModel::toggleStripAlt,
                    onDelete = viewModel::deleteSelection,
                    onSelectLayer = viewModel::select,
                    onToggleFingerDrawing = viewModel::toggleFingerDrawing,
                    onFlush = viewModel::flushPendingSave,
                ),
        )
    }
}
