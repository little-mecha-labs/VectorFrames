package com.littlemechalabs.vectorframes.core.io

import com.littlemechalabs.vectorframes.core.model.Document
import com.littlemechalabs.vectorframes.core.model.DocumentJson
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Reads and writes the native `.vframes` package (DESIGN §7.6): a zip containing
 * `manifest.json` and `document.json` (assets and thumbnails come later).
 */
object VframesFile {
    const val MANIFEST = "manifest.json"
    const val DOCUMENT = "document.json"
    const val MIME_TYPE = "application/vnd.vectorframes+zip"

    fun write(
        document: Document,
        output: OutputStream,
    ) {
        val manifest =
            buildJsonObject {
                put("formatVersion", document.formatVersion)
                put("generator", "VectorFrames")
            }
        ZipOutputStream(output).use { zip ->
            zip.putNextEntry(ZipEntry(MANIFEST))
            zip.write(manifest.toString().toByteArray())
            zip.closeEntry()
            zip.putNextEntry(ZipEntry(DOCUMENT))
            zip.write(DocumentJson.encodeToString(Document.serializer(), document).toByteArray())
            zip.closeEntry()
        }
    }

    /**
     * Reads a document, migrating older format versions to [Document.CURRENT_FORMAT_VERSION].
     * @throws UnsupportedFormatException for files written by a newer app or missing entries.
     */
    fun read(
        input: InputStream,
        migrations: Migrations = Migrations.Default,
    ): Document {
        val entries = mutableMapOf<String, ByteArray>()
        ZipInputStream(input).use { zip ->
            generateSequence { zip.nextEntry }.forEach { entry -> entries[entry.name] = zip.readBytes() }
        }
        val manifestBytes = entries[MANIFEST] ?: throw UnsupportedFormatException("Missing $MANIFEST")
        val documentBytes = entries[DOCUMENT] ?: throw UnsupportedFormatException("Missing $DOCUMENT")

        val manifest = DocumentJson.parseToJsonElement(manifestBytes.decodeToString()).jsonObject
        val version =
            manifest["formatVersion"]?.jsonPrimitive?.int ?: throw UnsupportedFormatException("No formatVersion")
        if (version > Document.CURRENT_FORMAT_VERSION) {
            throw UnsupportedFormatException(
                "File format $version is newer than supported ${Document.CURRENT_FORMAT_VERSION}; update the app",
                newerVersion = version,
            )
        }
        val raw = DocumentJson.parseToJsonElement(documentBytes.decodeToString()).jsonObject
        val migrated: JsonObject = migrations.migrate(raw, from = version, to = Document.CURRENT_FORMAT_VERSION)
        return DocumentJson.decodeFromJsonElement(Document.serializer(), migrated)
    }
}

class UnsupportedFormatException(
    message: String,
    /** Set when the file was written by a newer app version; UI opens such files read-only. */
    val newerVersion: Int? = null,
) : Exception(message)
