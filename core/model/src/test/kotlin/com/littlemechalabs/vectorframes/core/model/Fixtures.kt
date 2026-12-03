package com.littlemechalabs.vectorframes.core.model

import com.littlemechalabs.vectorframes.core.geometry.Affine
import com.littlemechalabs.vectorframes.core.geometry.Vec2
import com.littlemechalabs.vectorframes.core.geometry.VectorNetwork

object Fixtures {
    val pageId = PageId("page-1")
    val frameId = NodeId("frame-1")
    val rectId = NodeId("rect-1")
    val pathId = NodeId("path-1")
    val textId = NodeId("text-1")

    val emptyDocument = Document(name = "Test", pages = listOf(Page(pageId, "Page 1")))

    val frame = FrameNode(frameId, "Home screen", width = 360.0, height = 800.0)
    val rect =
        ShapeNode(
            rectId,
            "Button",
            ShapeSpec.Rectangle(120.0, 48.0, listOf(8.0, 8.0, 8.0, 8.0)),
            fills = listOf(Paint.Solid(Color(0xFF3366FF))),
            transform = Affine.translate(20.0, 700.0),
        )
    val path =
        PathNode(
            pathId,
            "Arrow",
            VectorNetwork.polyline(listOf(Vec2.Zero, Vec2(10.0, 10.0), Vec2(20.0, 0.0))),
        )
    val text = TextNode(textId, "Title", "Welcome", fontSize = 24.0)

    /** Page → frame → (rect, path, text). */
    val populated: Document =
        listOf(
            AddNode(frame, Document.Parent.OfPage(pageId)),
            AddNode(rect, Document.Parent.OfNode(frameId)),
            AddNode(path, Document.Parent.OfNode(frameId)),
            AddNode(text, Document.Parent.OfNode(frameId)),
        ).fold(emptyDocument) { doc, command -> command.apply(doc) }
}
