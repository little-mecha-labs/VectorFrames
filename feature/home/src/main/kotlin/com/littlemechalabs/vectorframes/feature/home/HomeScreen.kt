package com.littlemechalabs.vectorframes.feature.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.littlemechalabs.vectorframes.core.data.DocumentSummary
import com.littlemechalabs.vectorframes.core.model.Document
import com.littlemechalabs.vectorframes.core.render.DocumentRenderer
import com.littlemechalabs.vectorframes.core.ui.VectorFramesTheme
import java.text.DateFormat
import java.util.Date

/** Home: document browser (DESIGN §3.1). Large cards, 3–5 columns depending on tablet width. */
@Composable
fun HomeScreen(
    state: HomeUiState,
    onNewDocument: () -> Unit,
    onOpenDocument: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.padding(horizontal = 32.dp, vertical = 24.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("VectorFrames", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
                Button(onClick = onNewDocument, modifier = Modifier.testTag("new-document")) {
                    Text("+ New")
                }
            }
            Spacer(Modifier.height(24.dp))
            when {
                state.loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                }

                state.documents.isEmpty() -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            "No documents yet. Tap + New to start sketching.",
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }

                else -> {
                    DocumentGrid(state.documents, onOpenDocument)
                }
            }
        }
    }
}

@Composable
private fun DocumentGrid(
    documents: List<DocumentSummary>,
    onOpenDocument: (String) -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 220.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        items(documents, key = { it.id }) { doc ->
            Card(Modifier.clickable { onOpenDocument(doc.id) }.testTag("document-${doc.id}")) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(4f / 3f)
                        .padding(12.dp),
                ) {
                    val preview = doc.preview
                    if (preview != null) {
                        DocumentThumbnail(preview, Modifier.fillMaxSize())
                    } else {
                        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surfaceVariant) {}
                    }
                }
                Column(Modifier.padding(12.dp)) {
                    Text(doc.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        DateFormat
                            .getDateTimeInstance(
                                DateFormat.MEDIUM,
                                DateFormat.SHORT,
                            ).format(Date(doc.modifiedAtMillis)),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}

/** The first page, scaled to fit the card (DOC-01). */
@Composable
private fun DocumentThumbnail(
    document: Document,
    modifier: Modifier,
) {
    val renderer = remember { DocumentRenderer() }
    val padding = with(LocalDensity.current) { 8.dp.toPx() }
    Canvas(modifier.clipToBounds()) {
        drawIntoCanvas { canvas ->
            renderer.drawThumbnail(canvas.nativeCanvas, document, size.width, size.height, padding)
        }
    }
}

@Preview(widthDp = 1280, heightDp = 800)
@Composable
private fun HomeScreenPreview() {
    VectorFramesTheme(darkTheme = false) {
        HomeScreen(
            state =
                HomeUiState(
                    loading = false,
                    documents =
                        listOf(
                            DocumentSummary("1", "Onboarding flow", 0L),
                            DocumentSummary("2", "App icons", 0L),
                        ),
                ),
            onNewDocument = {},
            onOpenDocument = {},
        )
    }
}
