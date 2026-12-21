package com.desarrollodroide.adventurelog.core.network.model.request

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject

/** JSON null clears a field; a Kotlin null property in the base request remains omitted. */
internal fun patchString(value: String?): JsonElement =
    value?.takeIf { it.isNotBlank() }?.let(::JsonPrimitive) ?: JsonNull

internal fun patchDouble(value: Double?): JsonElement = value?.let(::JsonPrimitive) ?: JsonNull

/**
 * Adds explicit values (including [JsonNull]) to a serialized PATCH body. This keeps POST DTOs
 * source-compatible while allowing edit requests to distinguish omission from clearing.
 */
internal inline fun <reified T> Json.encodePatch(
    request: T,
    explicitFields: Map<String, JsonElement>,
): JsonObject {
    // PATCH base DTOs follow POST sparsity even when the caller's Json has explicitNulls=true.
    // Non-null JsonElement properties containing JsonNull still encode, so explicit clears survive.
    val fields = Json(from = this) { explicitNulls = false }
        .encodeToJsonElement(request)
        .jsonObject
        .toMutableMap()
    fields.putAll(explicitFields)
    return JsonObject(fields)
}
