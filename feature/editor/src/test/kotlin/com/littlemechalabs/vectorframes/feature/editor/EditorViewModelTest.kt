package com.littlemechalabs.vectorframes.feature.editor

import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import assertk.assertThat
import assertk.assertions.hasSize
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isTrue
import com.littlemechalabs.vectorframes.core.data.DocumentRepository
import com.littlemechalabs.vectorframes.core.data.DocumentSummary
import com.littlemechalabs.vectorframes.core.geometry.Vec2
import com.littlemechalabs.vectorframes.core.input.Modifiers
import com.littlemechalabs.vectorframes.core.input.PenEvent
import com.littlemechalabs.vectorframes.core.input.PenPoint
import com.littlemechalabs.vectorframes.core.model.Document
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class EditorViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    private class FakeRepository : DocumentRepository {
        var document = Document.blank("Doc")
        var saves = 0

        override suspend fun list() = listOf(DocumentSummary("doc1", document.name, 0L))

        override suspend fun create(name: String) = "doc1"

        override suspend fun load(id: String) = document

        override suspend fun save(
            id: String,
            document: Document,
        ) {
            this.document = document
            saves++
        }

        override suspend fun delete(id: String) = Unit
    }

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun pen(
        phase: PenEvent.Phase,
        x: Double,
        y: Double,
    ) = PenEvent(phase, listOf(PenPoint(Vec2(x, y), Vec2(x, y), 1f, 0f, 0L)), Modifiers.None, eraser = false)

    @Test
    fun drawing_previews_live_then_commits_one_undoable_step_and_autosaves() =
        runTest(dispatcher) {
            val repository = FakeRepository()
            val viewModel = EditorViewModel(SavedStateHandle(mapOf("documentId" to "doc1")), repository)
            advanceUntilIdle()

            viewModel.selectTool(Tool.Rectangle)
            viewModel.onPen(pen(PenEvent.Phase.Down, 0.0, 0.0))
            viewModel.onPen(pen(PenEvent.Phase.Move, 50.0, 50.0))
            // Live preview: shown, but not in undo history yet.
            assertThat(
                viewModel.state.value.document!!
                    .nodes,
            ).hasSize(1)
            assertThat(viewModel.state.value.canUndo).isFalse()

            viewModel.onPen(pen(PenEvent.Phase.Up, 100.0, 60.0))
            val state = viewModel.state.value
            assertThat(state.canUndo).isTrue()
            assertThat(state.selection).hasSize(1)
            assertThat(state.overlay.selection).hasSize(1)

            advanceTimeBy(1_500)
            assertThat(repository.saves).isEqualTo(1)
            assertThat(repository.document.nodes).hasSize(1)

            viewModel.undo()
            assertThat(
                viewModel.state.value.document!!
                    .nodes,
            ).isEmpty()
            assertThat(viewModel.state.value.selection).isEmpty()
            viewModel.redo()
            assertThat(
                viewModel.state.value.document!!
                    .nodes,
            ).hasSize(1)
        }

    @Test
    fun strip_modifiers_toggle() =
        runTest(dispatcher) {
            val viewModel = EditorViewModel(SavedStateHandle(mapOf("documentId" to "doc1")), FakeRepository())
            viewModel.toggleStripShift()
            viewModel.toggleStripAlt()
            assertThat(viewModel.state.value.stripModifiers).isEqualTo(Modifiers(shift = true, alt = true))
            viewModel.toggleStripShift()
            assertThat(viewModel.state.value.stripModifiers).isEqualTo(Modifiers(alt = true))
        }

    @Test
    fun switching_tools_commits_an_open_pen_path_as_one_step() =
        runTest(dispatcher) {
            val viewModel = EditorViewModel(SavedStateHandle(mapOf("documentId" to "doc1")), FakeRepository())
            advanceUntilIdle()
            viewModel.selectTool(Tool.Pen)
            listOf(0.0 to 0.0, 100.0 to 0.0, 100.0 to 100.0).forEach { (x, y) ->
                viewModel.onPen(pen(PenEvent.Phase.Down, x, y))
                viewModel.onPen(pen(PenEvent.Phase.Up, x, y))
            }
            // Still drawing: previewed, not committed.
            assertThat(viewModel.state.value.canUndo).isFalse()
            assertThat(
                viewModel.state.value.document!!
                    .nodes,
            ).hasSize(1)

            viewModel.selectTool(Tool.Node)
            assertThat(viewModel.state.value.canUndo).isTrue()
            assertThat(viewModel.state.value.overlay.points).hasSize(3)
            viewModel.undo()
            assertThat(
                viewModel.state.value.document!!
                    .nodes,
            ).isEmpty()
        }

    private fun loadedViewModel(repository: FakeRepository = FakeRepository()) =
        EditorViewModel(SavedStateHandle(mapOf("documentId" to "doc1")), repository)

    @Test
    fun delete_removes_the_selection_as_one_step() =
        runTest(dispatcher) {
            val viewModel = loadedViewModel()
            advanceUntilIdle()
            viewModel.selectTool(Tool.Rectangle)
            viewModel.onPen(pen(PenEvent.Phase.Down, 0.0, 0.0))
            viewModel.onPen(pen(PenEvent.Phase.Up, 50.0, 50.0))
            viewModel.deleteSelection()
            assertThat(
                viewModel.state.value.document!!
                    .nodes,
            ).isEmpty()
            assertThat(viewModel.state.value.selection).isEmpty()
            viewModel.undo()
            assertThat(
                viewModel.state.value.document!!
                    .nodes,
            ).hasSize(1)
        }

    @Test
    fun kit_items_go_to_the_visible_centre_inside_the_frame_there_and_are_selected() =
        runTest(dispatcher) {
            val viewModel = loadedViewModel()
            advanceUntilIdle()
            viewModel.selectTool(Tool.Frame)
            viewModel.onPen(pen(PenEvent.Phase.Down, 1000.0, 0.0))
            viewModel.onPen(pen(PenEvent.Phase.Up, 1360.0, 800.0))
            viewModel.onViewportChanged(zoom = 1.0, slopPx = 8.0, center = Vec2(1180.0, 400.0))

            viewModel.insert(com.littlemechalabs.vectorframes.library.wireframe.WireframeItem.Button)
            val state = viewModel.state.value
            val group = state.selection.single()
            val doc = state.document!!
            val frameId =
                doc.pages
                    .first()
                    .children
                    .single()
            assertThat(doc.parentOf(group)).isEqualTo(Document.Parent.OfNode(frameId))
            // Button is 120×48: centred at (180, 400) inside the frame.
            assertThat(doc.node(group)!!.transform.tx).isEqualTo(120.0)
            assertThat(doc.node(group)!!.transform.ty).isEqualTo(376.0)
        }

    @Test
    fun leaving_the_editor_saves_immediately_instead_of_waiting() =
        runTest(dispatcher) {
            val repository = FakeRepository()
            val viewModel = loadedViewModel(repository)
            advanceUntilIdle()
            viewModel.selectTool(Tool.Ellipse)
            viewModel.onPen(pen(PenEvent.Phase.Down, 0.0, 0.0))
            viewModel.onPen(pen(PenEvent.Phase.Up, 50.0, 50.0))
            viewModel.flushPendingSave()
            runCurrent()
            assertThat(repository.saves).isEqualTo(1)
            // The cancelled timer doesn't save a second time.
            advanceTimeBy(5_000)
            assertThat(repository.saves).isEqualTo(1)
        }

    @Test
    fun layers_select_and_unbuilt_tools_are_ignored() =
        runTest(dispatcher) {
            val viewModel = loadedViewModel()
            advanceUntilIdle()
            viewModel.selectTool(Tool.Rectangle)
            viewModel.onPen(pen(PenEvent.Phase.Down, 0.0, 0.0))
            viewModel.onPen(pen(PenEvent.Phase.Up, 50.0, 50.0))
            val id =
                viewModel.state.value.document!!
                    .nodes.keys
                    .single()
            viewModel.selectTool(Tool.Select)
            viewModel.onPen(pen(PenEvent.Phase.Down, 500.0, 500.0))
            viewModel.onPen(pen(PenEvent.Phase.Up, 500.0, 500.0))
            assertThat(viewModel.state.value.selection).isEmpty()
            viewModel.select(id)
            assertThat(viewModel.state.value.selection).isEqualTo(setOf(id))

            viewModel.selectTool(Tool.Text)
            assertThat(viewModel.state.value.tool).isEqualTo(Tool.Select)
            viewModel.toggleFingerDrawing()
            assertThat(viewModel.state.value.fingerDrawing).isTrue()
        }
}
