package com.littlemechalabs.vectorframes.core.model

import kotlinx.serialization.Serializable
import java.util.UUID

@JvmInline
@Serializable
value class NodeId(
    val value: String,
) {
    override fun toString() = value

    companion object {
        fun random() = NodeId(UUID.randomUUID().toString())
    }
}

@JvmInline
@Serializable
value class PageId(
    val value: String,
) {
    override fun toString() = value

    companion object {
        fun random() = PageId(UUID.randomUUID().toString())
    }
}
