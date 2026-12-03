package com.littlemechalabs.vectorframes.core.model

import kotlinx.serialization.json.Json

/** JSON configuration used for the `.vframes` document body. */
val DocumentJson: Json =
    Json {
        classDiscriminator = "type"
        encodeDefaults = false
        ignoreUnknownKeys = false
        prettyPrint = false
    }
