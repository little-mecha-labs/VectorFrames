package com.littlemechalabs.vectorframes.feature.home

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import assertk.assertThat
import assertk.assertions.isEqualTo
import com.github.takahirom.roborazzi.captureRoboImage
import com.littlemechalabs.vectorframes.core.data.DocumentSummary
import com.littlemechalabs.vectorframes.core.ui.VectorFramesTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Runs on the JVM with Robolectric at a landscape tablet size (DESIGN §3.2). */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w1280dp-h800dp-land-xhdpi")
class HomeScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val withContent =
        com.littlemechalabs.vectorframes.library.wireframe.WireframeItem.Button.let { item ->
            val blank =
                com.littlemechalabs.vectorframes.core.model.Document
                    .blank("Onboarding flow")
            val page =
                com.littlemechalabs.vectorframes.core.model.Document.Parent
                    .OfPage(blank.pages.first().id)
            item
                .insert(
                    page,
                    com.littlemechalabs.vectorframes.core.geometry
                        .Vec2(10.0, 10.0),
                ).apply(blank)
        }

    private val documents =
        listOf(
            DocumentSummary("a", "Onboarding flow", 0L, preview = withContent),
            DocumentSummary("b", "App icons", 0L),
        )

    @Test
    fun shows_documents_and_opens_the_tapped_one() {
        var opened: String? = null
        compose.setContent {
            VectorFramesTheme(darkTheme = false) {
                HomeScreen(HomeUiState(loading = false, documents = documents), onNewDocument = {}, onOpenDocument = {
                    opened =
                        it
                })
            }
        }
        compose.onNodeWithText("Onboarding flow").assertExists()
        compose.onNodeWithTag("document-b").performClick()
        assertThat(opened).isEqualTo("b")
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun empty_state_offers_new_document() {
        var created = false
        compose.setContent {
            VectorFramesTheme(darkTheme = false) {
                HomeScreen(HomeUiState(loading = false), onNewDocument = { created = true }, onOpenDocument = {})
            }
        }
        compose.onNodeWithText("No documents yet. Tap + New to start sketching.").assertExists()
        compose.onNodeWithTag("new-document").performClick()
        assertThat(created).isEqualTo(true)
    }
}
