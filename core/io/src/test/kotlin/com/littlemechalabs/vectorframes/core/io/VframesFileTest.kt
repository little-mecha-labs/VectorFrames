package com.littlemechalabs.vectorframes.core.io

import assertk.assertFailure
import assertk.assertThat
import assertk.assertions.hasMessage
import assertk.assertions.isEqualTo
import assertk.assertions.isInstanceOf
import assertk.assertions.prop
import com.littlemechalabs.vectorframes.core.model.AddNode
import com.littlemechalabs.vectorframes.core.model.Document
import com.littlemechalabs.vectorframes.core.model.FrameNode
import com.littlemechalabs.vectorframes.core.model.NodeId
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonPrimitive
import org.junit.jupiter.api.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class VframesFileTest {
    private val document =
        Document.blank("Login flow").let { doc ->
            AddNode(
                FrameNode(NodeId("f1"), "Login", 360.0, 800.0),
                Document.Parent.OfPage(doc.pages.first().id),
            ).apply(doc)
        }

    @Test
    fun `round-trips a document`() {
        val bytes = ByteArrayOutputStream().also { VframesFile.write(document, it) }.toByteArray()
        assertThat(VframesFile.read(ByteArrayInputStream(bytes))).isEqualTo(document)
    }

    @Test
    fun `rejects files from a newer app`() {
        val bytes = zip(VframesFile.MANIFEST to """{"formatVersion":99}""", VframesFile.DOCUMENT to "{}")
        assertFailure { VframesFile.read(ByteArrayInputStream(bytes)) }
            .isInstanceOf(UnsupportedFormatException::class)
            .prop(UnsupportedFormatException::newerVersion)
            .isEqualTo(99)
    }

    @Test
    fun `rejects packages with missing entries`() {
        assertFailure { VframesFile.read(ByteArrayInputStream(zip(VframesFile.DOCUMENT to "{}"))) }
            .hasMessage("Missing manifest.json")
        assertFailure { VframesFile.read(ByteArrayInputStream(zip(VframesFile.MANIFEST to """{"formatVersion":1}"""))) }
            .hasMessage("Missing document.json")
        assertFailure {
            VframesFile.read(
                ByteArrayInputStream(
                    zip(
                        VframesFile.MANIFEST to "{}",
                        VframesFile.DOCUMENT to "{}",
                    ),
                ),
            )
        }.hasMessage("No formatVersion")
    }

    @Test
    fun `migrations run in order and stamp the version`() {
        val migrations =
            Migrations(
                mapOf(
                    1 to Migration { JsonObject(it + ("step1" to JsonPrimitive(true))) },
                    2 to Migration { JsonObject(it + ("step2" to JsonPrimitive(true))) },
                ),
            )
        val result = migrations.migrate(JsonObject(emptyMap()), from = 1, to = 3)
        assertThat(result["formatVersion"]!!.jsonPrimitive.content).isEqualTo("3")
        assertThat(result.keys).isEqualTo(setOf("step1", "formatVersion", "step2"))
        assertFailure { migrations.migrate(JsonObject(emptyMap()), from = 3, to = 4) }
            .hasMessage("No migration from format 3")
    }

    private fun zip(vararg entries: Pair<String, String>): ByteArray =
        ByteArrayOutputStream()
            .also { out ->
                ZipOutputStream(out).use { zip ->
                    entries.forEach { (name, content) ->
                        zip.putNextEntry(ZipEntry(name))
                        zip.write(content.toByteArray())
                        zip.closeEntry()
                    }
                }
            }.toByteArray()
}
