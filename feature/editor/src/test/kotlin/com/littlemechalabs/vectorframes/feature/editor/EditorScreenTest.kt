package com.littlemechalabs.vectorframes.feature.editor

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isLessThan
import com.littlemechalabs.vectorframes.core.model.Document
import com.littlemechalabs.vectorframes.core.ui.Handedness
import com.littlemechalabs.vectorframes.core.ui.LocalHandedness
import com.littlemechalabs.vectorframes.core.ui.VectorFramesTheme
import com.littlemechalabs.vectorframes.library.wireframe.WireframeItem
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w1280dp-h800dp-land-xhdpi")
class EditorScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val state = EditorUiState(document = Document.blank("Login flow"))

    @Test
    fun tool_rail_and_kit_call_back() {
        var tool: Tool? = null
        var inserted: WireframeItem? = null
        compose.setContent {
            VectorFramesTheme(darkTheme = false) {
                EditorScreen(state, EditorActions(onSelectTool = { tool = it }, onInsert = { inserted = it }))
            }
        }
        compose.onNodeWithText("Login flow").assertExists()
        compose.onNodeWithContentDescription("Pen (P)").performClick()
        compose.onNodeWithText("Button").performClick()
        assertThat(tool).isEqualTo(Tool.Pen)
        assertThat(inserted).isEqualTo(WireframeItem.Button)
    }

    @Test
    fun left_handed_mode_mirrors_the_layout() {
        compose.setContent {
            CompositionLocalProvider(LocalHandedness provides Handedness.Left) {
                VectorFramesTheme(darkTheme = false) { EditorScreen(state, EditorActions()) }
            }
        }
        val rail =
            compose
                .onNodeWithTag("tool-rail")
                .fetchSemanticsNode()
                .boundsInRoot.left
        val strip =
            compose
                .onNodeWithTag("modifier-strip")
                .fetchSemanticsNode()
                .boundsInRoot.left
        // Left-handed: the tool rail (pen side) is left of the modifier strip.
        assertThat(rail).isLessThan(strip)
    }
}
