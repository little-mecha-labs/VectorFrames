package com.littlemechalabs.vectorframes.feature.editor

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.littlemechalabs.vectorframes.core.data.DocumentRepository
import com.littlemechalabs.vectorframes.core.geometry.Vec2
import com.littlemechalabs.vectorframes.core.input.Modifiers
import com.littlemechalabs.vectorframes.core.input.PenEvent
import com.littlemechalabs.vectorframes.core.model.Command
import com.littlemechalabs.vectorframes.core.model.Document
import com.littlemechalabs.vectorframes.core.model.DocumentStore
import com.littlemechalabs.vectorframes.core.model.NodeId
import com.littlemechalabs.vectorframes.core.model.hitTest
import com.littlemechalabs.vectorframes.core.model.worldCorners
import com.littlemechalabs.vectorframes.core.render.CanvasOverlay
import com.littlemechalabs.vectorframes.feature.editor.tools.EraserTool
import com.littlemechalabs.vectorframes.feature.editor.tools.NoOpTool
import com.littlemechalabs.vectorframes.feature.editor.tools.SelectTool
import com.littlemechalabs.vectorframes.feature.editor.tools.ShapeTool
import com.littlemechalabs.vectorframes.feature.editor.tools.ToolContext
import com.littlemechalabs.vectorframes.feature.editor.tools.ToolController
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
    /** The document as displayed, including the live preview of an in-progress pen gesture. */
    val document: Document? = null,
    val tool: Tool = Tool.Select,
    val selection: Set<NodeId> = emptySet(),
    val overlay: CanvasOverlay = CanvasOverlay(),
    val stripModifiers: Modifiers = Modifiers.None,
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
        private var pending: Command? = null
        private var hover: NodeId? = null
        private var tolerance = DEFAULT_TOLERANCE

        private val eraser = EraserTool()
        private val controllers: Map<Tool, ToolController> =
            mapOf(
                Tool.Select to SelectTool(),
                Tool.Frame to ShapeTool(ShapeTool.Kind.Frame),
                Tool.Rectangle to ShapeTool(ShapeTool.Kind.Rectangle),
                Tool.Ellipse to ShapeTool(ShapeTool.Kind.Ellipse),
                Tool.Eraser to eraser,
            )

        init {
            viewModelScope.launch {
                runCatching { repository.load(documentId) }
                    .onSuccess { doc ->
                        store = DocumentStore(doc)
                        publish()
                    }.onFailure { error -> mutableState.update { it.copy(error = error.message) } }
            }
        }

        fun selectTool(tool: Tool) {
            controllers.values.forEach(ToolController::reset)
            pending = null
            hover = null
            mutableState.update { it.copy(tool = tool) }
            publish()
        }

        /** Pen strokes from the canvas, in page coordinates. */
        fun onPen(event: PenEvent) {
            val current = store ?: return
            val document = current.document.value
            val controller = if (event.eraser) eraser else controllers[state.value.tool] ?: NoOpTool
            val context = ToolContext(document, document.pages.first().id, state.value.selection, tolerance)
            val update = controller.onPen(event, context)
            update.selection?.let { selection -> mutableState.update { it.copy(selection = selection) } }
            pending = update.pending
            update.commit?.let(::execute) ?: publish()
        }

        /** Pen hover: highlight what a tap would select (INP-04). */
        fun onHover(point: Vec2?) {
            val doc = store?.document?.value ?: return
            val next =
                if (point != null &&
                    state.value.tool == Tool.Select
                ) {
                    doc.hitTest(doc.pages.first().id, point, tolerance)
                } else {
                    null
                }
            if (next != hover) {
                hover = next
                publish()
            }
        }

        /** Keeps the pen hit slop constant on screen: [slopPx] screen pixels at the current [zoom]. */
        fun onViewportChanged(
            zoom: Double,
            slopPx: Double,
        ) {
            tolerance = slopPx / zoom
        }

        fun toggleStripShift() =
            mutableState.update {
                it.copy(stripModifiers = it.stripModifiers.copy(shift = !it.stripModifiers.shift))
            }

        fun toggleStripAlt() =
            mutableState.update {
                it.copy(stripModifiers = it.stripModifiers.copy(alt = !it.stripModifiers.alt))
            }

        fun execute(command: Command) {
            val current = store ?: return
            pending = null
            current.execute(command)
            publish()
            scheduleSave()
        }

        fun undo() {
            if (store?.undo() == true) afterHistoryChange()
        }

        fun redo() {
            if (store?.redo() == true) afterHistoryChange()
        }

        /** Inserts a wireframe kit item on the current page (placement follows the pen in M2). */
        fun insert(item: WireframeItem) {
            val doc = store?.document?.value ?: return
            val page = Document.Parent.OfPage(doc.pages.first().id)
            execute(item.insert(page, Vec2(INSERT_OFFSET, INSERT_OFFSET)))
        }

        private fun afterHistoryChange() {
            pending = null
            publish()
            scheduleSave()
        }

        private fun publish() {
            val current = store ?: return
            val committed = current.document.value
            val displayed = pending?.let { runCatching { it.apply(committed) }.getOrNull() } ?: committed
            mutableState.update { state ->
                val selection = state.selection.filterTo(linkedSetOf()) { displayed.node(it) != null }
                state.copy(
                    document = displayed,
                    selection = selection,
                    overlay =
                        CanvasOverlay(
                            selection = selection.map(displayed::worldCorners),
                            hover =
                                hover
                                    ?.takeIf {
                                        displayed.node(
                                            it,
                                        ) != null && it !in selection
                                    }?.let(displayed::worldCorners),
                        ),
                    canUndo = current.canUndo,
                    canRedo = current.canRedo,
                )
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
            const val DEFAULT_TOLERANCE = 6.0
        }
    }
