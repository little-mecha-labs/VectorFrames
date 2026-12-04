package com.littlemechalabs.vectorframes.core.data

import com.littlemechalabs.vectorframes.core.model.Document

/** Summary shown on the home screen (DOC-01). */
data class DocumentSummary(
    val id: String,
    val name: String,
    val modifiedAtMillis: Long,
    /** The document itself, for drawing the thumbnail; null when not loaded. */
    val preview: Document? = null,
)

/**
 * Stores documents on the device. The first implementation keeps one `.vframes` file per
 * document; the Room index, thumbnails, trash and autosave journal (DOC-04/05) follow in M3.
 */
interface DocumentRepository {
    suspend fun list(): List<DocumentSummary>

    suspend fun create(name: String): String

    suspend fun load(id: String): Document

    suspend fun save(
        id: String,
        document: Document,
    )

    suspend fun delete(id: String)
}
