package com.littlemechalabs.vectorframes.core.model

import assertk.assertFailure
import assertk.assertThat
import assertk.assertions.contains
import assertk.assertions.isEqualTo
import org.junit.jupiter.api.Test

class SerializationTest {
    @Test
    fun `document round-trips through JSON`() {
        val json = DocumentJson.encodeToString(Document.serializer(), Fixtures.populated)
        val decoded = DocumentJson.decodeFromString(Document.serializer(), json)
        assertThat(decoded).isEqualTo(Fixtures.populated)
    }

    @Test
    fun `node types are tagged in JSON`() {
        val json = DocumentJson.encodeToString(Document.serializer(), Fixtures.populated)
        assertThat(json).contains("\"type\":\"frame\"")
        assertThat(json).contains("\"type\":\"shape\"")
        assertThat(json).contains("\"type\":\"rectangle\"")
    }

    @Test
    fun `colors must be 32-bit`() {
        assertFailure { Color(0x1FFFFFFFFL) }
        assertThat(Color.Black.argb).isEqualTo(0xFF000000)
        assertThat(Color.Transparent.argb).isEqualTo(0L)
    }
}
