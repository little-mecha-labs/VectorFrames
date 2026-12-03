package com.littlemechalabs.vectorframes.core.data

import assertk.assertFailure
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class FileDocumentRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun create_save_load_list_and_delete() =
        runTest {
            val repo = FileDocumentRepository(folder.root, StandardTestDispatcher(testScheduler))
            assertThat(repo.list()).isEmpty()

            val id = repo.create("Login flow")
            val loaded = repo.load(id)
            assertThat(loaded.name).isEqualTo("Login flow")

            repo.save(id, loaded.copy(name = "Signup flow"))
            assertThat(repo.list().map { it.name }).containsExactly("Signup flow")

            repo.delete(id)
            assertThat(repo.list()).isEmpty()
        }

    @Test
    fun rejects_ids_that_could_escape_the_directory() =
        runTest {
            val repo = FileDocumentRepository(folder.root, StandardTestDispatcher(testScheduler))
            assertFailure { repo.load("../secrets") }
        }

    @Test
    fun unreadable_files_are_skipped_in_the_list() =
        runTest {
            folder.newFile("broken.vframes").writeText("not a zip")
            val repo = FileDocumentRepository(folder.root, StandardTestDispatcher(testScheduler))
            assertThat(repo.list()).isEmpty()
        }
}
