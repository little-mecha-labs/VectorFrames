package com.littlemechalabs.vectorframes.core.io

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** Upgrades a document body by one format version (vN → vN+1). */
fun interface Migration {
    fun migrate(document: JsonObject): JsonObject
}

/**
 * Chain of migrations keyed by the version they upgrade *from* (DEVELOPMENT.md §3.2).
 * Every bump of Document.CURRENT_FORMAT_VERSION must add an entry here and a sample file
 * to the test corpus.
 */
class Migrations(
    private val steps: Map<Int, Migration>,
) {
    fun migrate(
        document: JsonObject,
        from: Int,
        to: Int,
    ): JsonObject {
        var current = document
        for (version in from until to) {
            val step = steps[version] ?: throw UnsupportedFormatException("No migration from format $version")
            current = step.migrate(current)
            current = JsonObject(current + ("formatVersion" to JsonPrimitive(version + 1)))
        }
        return current
    }

    companion object {
        /** Format 1 is the first version, so there are no migrations yet. */
        val Default = Migrations(emptyMap())
    }
}
