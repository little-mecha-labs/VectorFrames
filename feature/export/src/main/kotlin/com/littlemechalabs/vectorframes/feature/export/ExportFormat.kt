package com.littlemechalabs.vectorframes.feature.export

/** Export targets (IO-01..IO-04, IO-08). Pipelines are implemented in M3. */
enum class ExportFormat(
    val extension: String,
    val mimeType: String,
    val isVector: Boolean,
) {
    Png("png", "image/png", isVector = false),
    Jpg("jpg", "image/jpeg", isVector = false),
    WebP("webp", "image/webp", isVector = false),
    Svg("svg", "image/svg+xml", isVector = true),
    Pdf("pdf", "application/pdf", isVector = true),
    VectorDrawable("xml", "text/xml", isVector = true),
    Vframes("vframes", "application/vnd.vectorframes+zip", isVector = true),
    ;

    fun fileName(baseName: String): String = "${baseName.ifBlank { "Untitled" }}.$extension"
}
