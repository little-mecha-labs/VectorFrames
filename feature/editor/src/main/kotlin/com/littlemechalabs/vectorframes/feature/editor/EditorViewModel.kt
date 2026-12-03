package com.littlemechalabs.vectorframes.feature.editor

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.littlemechalabs.vectorframes.core.data.DocumentRepository
import com.littlemechalabs.vectorframes.core.geometry.Vec2
import com.littlemechalabs.vectorframes.core.model.Command
import com.littlemechalabs.vectorframes.core.model.Document
import com.littlemechalabs.vectorframes.core.model.DocumentStore
import com.littlemechalabs.vectorframes.library.wireframe.WireframeItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class EditorUiState(
    val document: Document? = null,
    val tool: Tool = Tool.Select,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class EditorViewModel
    @Inject
    constructor(
        savedStateHandle: SavedStateHandle,
        private val repository: DocumentRepository,
    ) : ViewModel() {
        private val documentId = savedStateHandle.toRoute<EditorRoute>().documentId
        private val mutableState = MutableStateFlow(EditorUiState())
        val state: StateFlow<EditorUiState> = mutableState.asStateFlow()

        private var store: DocumentStore? = null
        private var pendingSave: Job? = null

        init {
            viewModelScope.launch {
                runCatching { repository.load(documentId) }
                    .onSuccess { doc ->
                        store = DocumentStore(doc)
                        publish()
                    }.onFailure { error -> mutableState.update { it.copy(error = error.message) } }
            }
        }

        fun selectTool(tool: Tool) = mutableState.update { it.copy(tool = tool) }

        fun execute(command: Command) {
            store?.execute(command) ?: return
            publish()
            scheduleSave()
        }

        fun undo() {
            if (store?.undo() == true) {
                publish()
                scheduleSave()
            }
        }

        fun redo() {
            if (store?.redo() == true) {
                publish()
                scheduleSave()
            }
        }

        /** Inserts a wireframe kit item on the current page (placement follows the pen in M2). */
        fun insert(item: WireframeItem) {
            val doc = store?.document?.value ?: return
            val page = Document.Parent.OfPage(doc.pages.first().id)
            execute(item.insert(page, Vec2(INSERT_OFFSET, INSERT_OFFSET)))
        }

        private fun publish() {
            val current = store ?: return
            mutableState.update {
                it.copy(document = current.document.value, canUndo = current.canUndo, canRedo = current.canRedo)
            }
        }

        /** Autosave about one second after the last change (DESIGN §7.7). */
        private fun scheduleSave() {
            pendingSave?.cancel()
            pendingSave =
                viewModelScope.launch {
                    delay(AUTOSAVE_DELAY_MS)
                    store?.document?.value?.let { repository.save(documentId, it) }
                }
        }

        private companion object {
            const val AUTOSAVE_DELAY_MS = 1_000L
            const val INSERT_OFFSET = 80.0
        }
    }
