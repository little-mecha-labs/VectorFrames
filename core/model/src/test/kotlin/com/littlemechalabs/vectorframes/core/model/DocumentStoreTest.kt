package com.littlemechalabs.vectorframes.core.model

import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNull
import assertk.assertions.isTrue
import com.littlemechalabs.vectorframes.core.model.Fixtures.rectId
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class DocumentStoreTest {
    @Test
    fun `undo then redo restores each state`() {
        val store = DocumentStore(Fixtures.populated)
        store.execute(Rename(rectId, "Primary"))
        assertThat(store.undoLabel).isEqualTo("Rename")
        assertThat(
            store.document.value
                .node(rectId)!!
                .name,
        ).isEqualTo("Primary")

        assertThat(store.undo()).isTrue()
        assertThat(store.document.value).isEqualTo(Fixtures.populated)
        assertThat(store.redoLabel).isEqualTo("Rename")

        assertThat(store.redo()).isTrue()
        assertThat(
            store.document.value
                .node(rectId)!!
                .name,
        ).isEqualTo("Primary")
    }

    @Test
    fun `new edit clears redo history`() {
        val store = DocumentStore(Fixtures.populated)
        store.execute(Rename(rectId, "A"))
        store.undo()
        store.execute(Rename(rectId, "B"))
        assertThat(store.canRedo).isFalse()
        assertThat(store.redo()).isFalse()
    }

    @Test
    fun `no-op commands are not recorded`() {
        val store = DocumentStore(Fixtures.populated)
        store.execute(RemoveNode(NodeId("missing")))
        assertThat(store.canUndo).isFalse()
        assertThat(store.undo()).isFalse()
        assertThat(store.undoLabel).isNull()
    }

    @Test
    fun `document flow emits every change`() =
        runTest {
            val store = DocumentStore(Fixtures.populated)
            store.document.test {
                assertThat(awaitItem()).isEqualTo(Fixtures.populated)
                store.execute(Rename(rectId, "Primary"))
                assertThat(awaitItem().node(rectId)!!.name).isEqualTo("Primary")
                store.undo()
                assertThat(awaitItem()).isEqualTo(Fixtures.populated)
            }
        }
}
