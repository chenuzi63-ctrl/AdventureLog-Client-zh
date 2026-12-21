package com.desarrollodroide.adventurelog.core.network.ktor

import co.touchlab.kermit.Logger
import io.ktor.client.call.body
import io.ktor.client.statement.HttpResponse
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json

/** Network-module counterpart of core.common.runSuspendCatching (the modules are independent). */
internal inline fun <T> runNetworkCatching(block: () -> T): Result<T> = try {
    Result.success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: Throwable) {
    Result.failure(e)
}

/** Decode a successful response without ever misreporting a persisted write as a safe retry. */
internal suspend inline fun <reified T> HttpResponse.decodeJsonOrThrow(
    json: Json,
    operation: String,
    logger: Logger,
): T {
    val responseText = body<String>()
    if (!status.isSuccess()) {
        logger.e { "Failed to $operation: $status; ${errorBodyForLog(responseText)}" }
        throw HttpException(
            code = status.value,
            message = "Failed to $operation with status: $status",
            detail = safeErrorDetail(responseText, json),
        )
    }
    return try {
        json.decodeFromString<T>(responseText)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        logger.jsonParseError("Failed to parse $operation response", responseText, e)
        throw HttpException(
            code = status.value,
            message = "The $operation request succeeded, but its response could not be decoded",
            isDecodeErrorAfterSuccess = true,
        )
    }
}

class HttpException(
    val code: Int,
    override val message: String,
    val detail: String? = null,
    /** The request reached a 2xx response, but its success payload could not be decoded. */
    val isDecodeErrorAfterSuccess: Boolean = false,
) : Exception(message)
