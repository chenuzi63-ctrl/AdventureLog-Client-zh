package com.desarrollodroide.adventurelog.feature.ui.navigation

import kotlinx.serialization.json.Json

/** Shared immutable serializer for navigation route payloads. */
val NavigationJson: Json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    isLenient = true
}
