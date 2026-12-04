package com.littlemechalabs.vectorframes.feature.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.littlemechalabs.vectorframes.core.geometry.Vec2
import com.littlemechalabs.vectorframes.core.geometry.Viewport
import com.littlemechalabs.vectorframes.core.input.InputListener
import com.littlemechalabs.vectorframes.core.input.Modifiers
import com.littlemechalabs.vectorframes.core.input.PenEvent
import com.littlemechalabs.vectorframes.core.model.NodeId
import com.littlemechalabs.vectorframes.core.render.DocumentCanvasView
import com.littlemechalabs.vectorframes.core.ui.Handedness
import com.littlemechalabs.vectorframes.core.ui.LocalHandedness
import com.littlemechalabs.vectorframes.core.ui.VectorFramesColors
import com.littlemechalabs.vectorframes.feature.editor.tools.layerRows
import com.littlemechalabs.vectorframes.library.wireframe.WireframeItem

data class EditorActions(
    val onBack: () -> Unit = {},
    val onUndo: () -> Unit = {},
    val onRedo: () -> Unit = {},
    val onSelectTool: (Tool) -> Unit = {},
    val onInsert: (WireframeItem) -> Unit = {},
    val onPen: (PenEvent) -> Unit = {},
    val onHover: (Vec2?) -> Unit = {},
    /** Zoom, the hit slop in screen pixels and the page point at the canvas centre. */
    val onViewportChanged: (zoom: Double, slopPx: Double, center: Vec2) -> Unit = { _, _, _ -> },
    val onToggleShift: () -> Unit = {},
    val onToggleAlt: () -> Unit = {},
    val onDelete: () -> Unit = {},
    val onSelectLayer: (NodeId) -> Unit = {},
    val onToggleFingerDrawing: () -> Unit = {},
    /** Save any pending autosave right away (leaving the editor, app going to background). */
    val onFlush: () -> Unit = {},
)

/**
 * Tablet editor layout (DESIGN §3.2), shown right-handed:
 * modifier strip (off hand) | canvas | tool rail (pen hand) | side panel.
 * Left-handed mode mirrors the order (INP-07).
 */
@Composable
fun EditorScreen(
    state: EditorUiState,
    actions: EditorActions,
    modifier: Modifier = Modifier,
) {
    val rightHanded = LocalHandedness.current == Handedness.Right
    val currentActions by rememberUpdatedState(actions)
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { currentActions.onFlush() }
    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        TopBar(state, actions)
        HorizontalDivider()
        Row(Modifier.fillMaxSize()) {
            val panes: List<@Composable RowScope.() -> Unit> =
                listOf(
                    { ModifierStrip(state.stripModifiers, actions) },
                    { DocumentCanvas(state, actions, rightHanded, Modifier.weight(1f)) },
                    { ToolRail(state.tool, actions.onSelectTool) },
                    { SidePanel(state, actions) },
                )
            (if (rightHanded) panes else panes.reversed()).forEach { pane -> pane(this) }
        }
    }
}

@Composable
private fun TopBar(
    state: EditorUiState,
    actions: EditorActions,
) {
    Row(
        Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextButton(
            onClick = {
                actions.onFlush()
                actions.onBack()
            },
        ) { Text("←") }
        Text(
            state.document?.name ?: state.error ?: "Loading…",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f),
        )
        TextButton(
            onClick = actions.onToggleFingerDrawing,
            modifier = Modifier.semantics { selected = state.fingerDrawing },
        ) {
            Text(
                if (state.fingerDrawing) "✋ Finger draws: on" else "✋ Finger draws: off",
                color = if (state.fingerDrawing) VectorFramesColors.Selection else MaterialTheme.colorScheme.onSurface,
            )
        }
        TextButton(onClick = actions.onDelete, enabled = state.selection.isNotEmpty()) { Text("Delete") }
        TextButton(onClick = actions.onUndo, enabled = state.canUndo) { Text("Undo") }
        TextButton(onClick = actions.onRedo, enabled = state.canRedo) { Text("Redo") }
    }
}

/** Thumb-reachable modifiers on the off-hand edge (INP-06). Shift and Alt latch until tapped again. */
@Composable
private fun ModifierStrip(
    modifiers: Modifiers,
    actions: EditorActions,
) {
    Column(
        Modifier.width(64.dp).fillMaxHeight().testTag("modifier-strip"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.weight(1f))
        StripButton("⇧", "Shift", modifiers.shift, actions.onToggleShift)
        StripButton("⌥", "Alt", modifiers.alt, actions.onToggleAlt)
        StripButton("↶", "Undo", false, actions.onUndo)
        StripButton("↷", "Redo", false, actions.onRedo)
        Spacer(Modifier.weight(1f))
    }
}

@Composable
private fun StripButton(
    glyph: String,
    description: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    TextButton(
        onClick = onClick,
        modifier =
            Modifier.size(56.dp).semantics {
                contentDescription = description
                selected = active
            },
    ) {
        Text(
            glyph,
            style = MaterialTheme.typography.titleLarge,
            color = if (active) VectorFramesColors.Selection else MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun DocumentCanvas(
    state: EditorUiState,
    actions: EditorActions,
    rightHanded: Boolean,
    modifier: Modifier,
) {
    val currentActions by rememberUpdatedState(actions)
    val slopPx = with(LocalDensity.current) { HIT_SLOP.toPx().toDouble() }
    Box(modifier.fillMaxHeight().testTag("canvas")) {
        AndroidView(
            factory = { context ->
                DocumentCanvasView(context).also { view ->
                    view.listener =
                        object : InputListener {
                            override fun onPen(event: PenEvent) = currentActions.onPen(event)

                            override fun onHover(document: Vec2?) = currentActions.onHover(document)

                            override fun onViewportChanged(viewport: Viewport) {
                                val center = viewport.toDocument(Vec2(view.width / 2.0, view.height / 2.0))
                                currentActions.onViewportChanged(viewport.zoom, slopPx, center)
                            }

                            override fun onUndoGesture() = currentActions.onUndo()

                            override fun onRedoGesture() = currentActions.onRedo()
                        }
                }
            },
            update = { view ->
                view.document = state.document
                view.overlay = state.overlay
                view.stripModifiers = state.stripModifiers
                view.rightHanded = rightHanded
                view.fingerDrawing = state.fingerDrawing
            },
            modifier = Modifier.fillMaxSize(),
        )
    }
}

/** Pen hit slop on screen, whatever the zoom. */
private val HIT_SLOP = 8.dp

@Composable
private fun ToolRail(
    selected: Tool,
    onSelect: (Tool) -> Unit,
) {
    Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.width(56.dp).fillMaxHeight()) {
        Column(Modifier.testTag("tool-rail"), horizontalAlignment = Alignment.CenterHorizontally) {
            Tool.entries.forEach { tool ->
                val isSelected = tool == selected
                TextButton(
                    onClick = { onSelect(tool) },
                    enabled = tool.available,
                    modifier =
                        Modifier.size(56.dp).semantics {
                            val hint = if (tool.available) tool.shortcut.toString() else "coming soon"
                            contentDescription = "${tool.label} ($hint)"
                            this.selected = isSelected
                        },
                ) {
                    Text(
                        tool.glyph,
                        color =
                            when {
                                isSelected -> VectorFramesColors.Selection
                                tool.available -> MaterialTheme.colorScheme.onSurface
                                else -> MaterialTheme.colorScheme.onSurface.copy(alpha = DISABLED_ALPHA)
                            },
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
            }
        }
    }
}

@Composable
private fun SidePanel(
    state: EditorUiState,
    actions: EditorActions,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.width(280.dp).fillMaxHeight().testTag("side-panel"),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text("Wireframe kit", style = MaterialTheme.typography.titleSmall)
            WireframeItem.entries.forEach { item ->
                OutlinedButton(
                    onClick = { actions.onInsert(item) },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                ) {
                    Text(item.displayName)
                }
            }
            Spacer(Modifier.height(24.dp))
            Text("Layers", style = MaterialTheme.typography.titleSmall)
            val rows = state.document?.layerRows().orEmpty()
            LazyColumn(Modifier.testTag("layers")) {
                items(rows, key = { it.id.value }) { row ->
                    val selected = row.id in state.selection
                    Text(
                        row.name,
                        color = if (selected) VectorFramesColors.Selection else MaterialTheme.colorScheme.onSurface,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clickable { actions.onSelectLayer(row.id) }
                                .padding(start = (LAYER_INDENT * row.depth).dp, top = 6.dp, bottom = 6.dp),
                    )
                }
            }
        }
    }
}

private const val LAYER_INDENT = 16
private const val DISABLED_ALPHA = 0.38f
