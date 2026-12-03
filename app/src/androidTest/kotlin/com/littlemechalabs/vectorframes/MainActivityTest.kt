package com.littlemechalabs.vectorframes

import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Smoke test on a tablet emulator (Gradle Managed Device pixelTabletApi34). */
@RunWith(AndroidJUnit4::class)
class MainActivityTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun creating_a_document_opens_the_editor() {
        compose.onNodeWithText("VectorFrames").assertExists()
        compose.onNodeWithTag("new-document").performClick()
        compose.waitUntil(timeoutMillis = 5_000) {
            compose.onAllNodes(hasTestTag("tool-rail")).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Untitled").assertExists()
    }
}
