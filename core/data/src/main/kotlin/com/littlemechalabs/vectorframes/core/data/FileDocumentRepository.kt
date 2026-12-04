package com.littlemechalabs.vectorframes.core.data

import com.littlemechalabs.vectorframes.core.io.VframesFile
import com.littlemechalabs.vectorframes.core.model.Document
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/**
 * Saves each document as `<id>.vframes` in [directory]. Writes go to a temp file that is then
 * renamed, so a crash mid-save never corrupts the previous version (DESIGN §7.7).
 */
class FileDocumentRepository(
    private val directory: File,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : DocumentRepository {
    override suspend fun list(): List<DocumentSummary> =
        withContext(ioDispatcher) {
            directory
                .listFiles { file -> file.extension == EXTENSION }
                .orEmpty()
                .mapNotNull { file ->
                    runCatching {
                        val doc = file.inputStream().use { VframesFile.read(it) }
                        DocumentSummary(file.nameWithoutExtension, doc.name, file.lastModified(), preview = doc)
                    }.getOrNull()
                }.sortedByDescending { it.modifiedAtMillis }
        }

    override suspend fun create(name: String): String {
        val id = UUID.randomUUID().toString()
        save(id, Document.blank(name))
        return id
    }

    override suspend fun load(id: String): Document =
        withContext(ioDispatcher) {
            fileFor(id).inputStream().use { VframesFile.read(it) }
        }

    override suspend fun save(
        id: String,
        document: Document,
    ) = withContext(ioDispatcher) {
        directory.mkdirs()
        val target = fileFor(id)
        val temp = File(directory, "$id.$EXTENSION.tmp")
        temp.outputStream().use { VframesFile.write(document, it) }
        check(temp.renameTo(target)) { "Could not save $target" }
    }

    override suspend fun delete(id: String) {
        withContext(ioDispatcher) { fileFor(id).delete() }
    }

    private fun fileFor(id: String): File {
        require(id.matches(SAFE_ID)) { "Invalid document id: $id" }
        return File(directory, "$id.$EXTENSION")
    }

    private companion object {
        const val EXTENSION = "vframes"
        val SAFE_ID = Regex("[A-Za-z0-9-]+")
    }
}
