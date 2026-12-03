package com.littlemechalabs.vectorframes.feature.export

import assertk.assertThat
import assertk.assertions.isEqualTo
import org.junit.Test

class ExportFormatTest {
    @Test
    fun file_names_use_the_extension_and_a_fallback_name() {
        assertThat(ExportFormat.Svg.fileName("Logo")).isEqualTo("Logo.svg")
        assertThat(ExportFormat.Png.fileName(" ")).isEqualTo("Untitled.png")
    }
}
