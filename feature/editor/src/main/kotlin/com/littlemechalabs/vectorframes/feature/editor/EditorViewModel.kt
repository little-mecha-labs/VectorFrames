package com.littlemechalabs.vectorframes.feature.editor

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.littlemechalabs.vectorframes.core.data.DocumentRepository
import com.littlemechalabs.vectorframes.core.geometry.Vec2
import com.littlemechalabs.vectorframes.core.input.Modifiers
import com.littlemechalabs.vectorframes.core.input.PenEvent
import com.littlemechalabs.vectorframes.core.model.Batch
import com.littlemechalabs.vectorframes.core.model.Command
import com.littlemechalabs.vectorframes.core.model.Document
import com.littlemechalabs.vectorframes.core.model.DocumentStore
import com.littlemechalabs.vectorframes.core.model.FrameNode
import com.littlemechalabs.vectorframes.core.model.NodeId
import com.littlemechalabs.vectorframes.core.model.RemoveNode
import com.littlemechalabs.vectorframes.core.model.frameAt
import com.littlemechalabs.vectorframes.core.model.hitTest
import com.littlemechalabs.vectorframes.core.model.worldCorners
import com.littlemechalabs.vectorframes.core.model.worldTransform
import com.littlemechalabs.vectorframes.core.render.CanvasOverlay
import com.littlemechalabs.vectorframes.feature.editor.tools.DirectSelectTool
import com.littlemechalabs.vectorframes.feature.editor.tools.EraserTool
import com.littlemechalabs.vectorframes.feature.editor.tools.NoOpTool
import com.littlemechalabs.vectorframes.feature.editor.tools.PenTool
import com.littlemechalabs.vectorframes.feature.editor.tools.PencilTool
import com.littlemechalabs.vectorframes.feature.editor.tools.SelectTool
import com.littlemechalabs.vectorframes.feature.editor.tools.ShapeTool
import com.littlemechalabs.vectorframes.feature.editor.tools.ToolContext
import com.littlemechalabs.vectorframes.feature.editor.tools.ToolController
import com.littlemechalabs.vectorframes.feature.editor.tools.pathPoints
import com.littlemechalabs.vectorframes.library.wireframe.WireframeItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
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
    /** Finger-only fallback (INP-14): one finger draws like the pen. */
    val fingerDrawing: Boolean = false,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val error: String? = null,
)

// The editor's single entry point for the UI: one small function per user action.
@Suppress("TooManyFunctions")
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
        private var visibleCenter: Vec2? = null

        /** Saves started when leaving the editor must outlive this ViewModel (DOC-04). */
        private val saveScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

        private val eraser = EraserTool()
        private val controllers: Map<Tool, ToolController> =
            mapOf(
                Tool.Select to SelectTool(),
                Tool.Node to DirectSelectTool(),
                Tool.Frame to ShapeTool(ShapeTool.Kind.Frame),
                Tool.Rectangle to ShapeTool(ShapeTool.Kind.Rectangle),
                Tool.Ellipse to ShapeTool(ShapeTool.Kind.Ellipse),
                Tool.Pen to PenTool(),
                Tool.Pencil to PencilTool(),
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
            if (!tool.available) return
            // Finish multi-stroke work (an open pen path) before switching.
            val finished = context()?.let { controllers[state.value.tool]?.finish(it) }
            finished?.selection?.let { selection -> mutableState.update { it.copy(selection = selection) } }
            finished?.commit?.let { store?.execute(it) }
            if (finished?.commit != null) scheduleSave()
            controllers.values.forEach(ToolController::reset)
            pending = null
            hover = null
            mutableState.update { it.copy(tool = tool) }
            publish()
        }

        /** Pen strokes from the canvas, in page coordinates. */
        fun onPen(event: PenEvent) {
            val context = context() ?: return
            val controller = if (event.eraser) eraser else controllers[state.value.tool] ?: NoOpTool
            val update = controller.onPen(event, context)
            update.selection?.let { selection -> mutableState.update { it.copy(selection = selection) } }
            pending = update.pending
            update.commit?.let(::execute) ?: publish()
        }

        /** Pen hover: highlight what a tap would select (INP-04). */
        fun onHover(point: Vec2?) {
            val context = context() ?: return
            if (state.value.tool == Tool.Node) return
            controllers[state.value.tool]?.onHover(point, context)?.let { update ->
                pending = update.pending
                publish()
                return
            }
            val doc = context.document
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

        /**
         * Keeps the pen hit slop constant on screen ([slopPx] screen pixels at [zoom]) and remembers
         * the page point at the centre of the canvas, where kit items are inserted.
         */
        fun onViewportChanged(
            zoom: Double,
            slopPx: Double,
            center: Vec2? = null,
        ) {
            tolerance = slopPx / zoom
            if (center != null) visibleCenter = center
        }

        fun toggleFingerDrawing() = mutableState.update { it.copy(fingerDrawing = !it.fingerDrawing) }

        /** Selects a layer from the layers panel (OBJ-05). */
        fun select(id: NodeId) {
            if (store?.document?.value?.node(id) == null) return
            mutableState.update { it.copy(selection = setOf(id)) }
            publish()
        }

        /** Deletes the selection as one undo step. */
        fun deleteSelection() {
            val selection = state.value.selection
            if (selection.isEmpty()) return
            execute(Batch("Delete", selection.map(::RemoveNode)))
        }

        /** Saves now if an autosave is waiting; call when the editor is left or the app is backgrounded. */
        fun flushPendingSave() {
            val job = pendingSave ?: return
            if (!job.isActive) return
            job.cancel()
            val document = store?.document?.value ?: return
            saveScope.launch { repository.save(documentId, document) }
        }

        override fun onCleared() {
            flushPendingSave()
            super.onCleared()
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

        /**
         * Inserts a wireframe kit item centred in the visible canvas, inside the frame there if any,
         * and selects it. (Placing with the pen comes in M2.)
         */
        fun insert(item: WireframeItem) {
            val doc = store?.document?.value ?: return
            val pageId = doc.pages.first().id
            val center = visibleCenter ?: Vec2(INSERT_OFFSET, INSERT_OFFSET)
            val topLeft = center - Vec2(item.width / 2, item.height / 2)
            val frame = doc.frameAt(pageId, center)
            val parent = frame?.let { Document.Parent.OfNode(it) } ?: Document.Parent.OfPage(pageId)
            val position = frame?.let { doc.worldTransform(it).inverse()?.apply(topLeft) } ?: topLeft
            // The group is the last id the kit asks for.
            var groupId: NodeId? = null
            execute(item.insert(parent, position) { NodeId.random().also { groupId = it } })
            groupId?.let(::select)
        }

        private fun context(): ToolContext? {
            val document = store?.document?.value ?: return null
            return ToolContext(document, document.pages.first().id, state.value.selection, tolerance)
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
                    overlay = overlayFor(displayed, selection, state.tool),
                    canUndo = current.canUndo,
                    canRedo = current.canRedo,
                )
            }
        }

        private fun overlayFor(
            document: Document,
            selection: Set<NodeId>,
            tool: Tool,
        ): CanvasOverlay {
            val hovered = hover?.takeIf { document.node(it) != null && it !in selection }
            // Point editing shows the selected path's points and handles (VEC-03).
            val editing = selection.singleOrNull()?.takeIf { tool == Tool.Node }
            val (points, handles) = editing?.let(document::pathPoints) ?: (emptyList<Vec2>() to emptyList())
            val frames =
                document.pages
                    .first()
                    .children
                    .filter { document.node(it) is FrameNode }
            return CanvasOverlay(
                selection = selection.map(document::worldCorners),
                hover = hovered?.let(document::worldCorners),
                points = points,
                handles = handles.map { it.anchor to it.position },
                labels =
                    frames.mapNotNull { id ->
                        document.worldCorners(id).firstOrNull()?.let {
                            it to
                                document.node(id)!!.name
                        }
                    },
            )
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
