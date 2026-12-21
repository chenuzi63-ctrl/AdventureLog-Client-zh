package com.desarrollodroide.adventurelog.core.network.ktor.api

import co.touchlab.kermit.Logger
import com.desarrollodroide.adventurelog.core.model.Lodging
import com.desarrollodroide.adventurelog.core.network.api.LodgingApi
import com.desarrollodroide.adventurelog.core.network.ktor.HttpException
import com.desarrollodroide.adventurelog.core.network.ktor.SessionInfo
import com.desarrollodroide.adventurelog.core.network.ktor.commonHeaders
import com.desarrollodroide.adventurelog.core.network.ktor.defaultJson
import com.desarrollodroide.adventurelog.core.network.ktor.errorBodyForLog
import com.desarrollodroide.adventurelog.core.network.ktor.jsonParseError
import com.desarrollodroide.adventurelog.core.network.ktor.safeErrorDetail
import com.desarrollodroide.adventurelog.core.network.model.request.LodgingRequest
import com.desarrollodroide.adventurelog.core.network.model.request.encodePatch
import com.desarrollodroide.adventurelog.core.network.model.request.patchString
import com.desarrollodroide.adventurelog.core.network.model.response.LodgingDTO
import com.desarrollodroide.adventurelog.core.network.model.response.toDomainModel
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.headers
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json

class KtorLodgingApi(
    private val httpClient: HttpClient,
    private val sessionProvider: () -> SessionInfo,
    private val json: Json = defaultJson,
) : LodgingApi {

    private val logger = Logger.withTag("KtorLodgingApi")

    private fun body(
        name: String,
        type: String,
        description: String,
        checkIn: String?,
        checkOut: String?,
        timezone: String?,
        reservationNumber: String,
        price: String?,
        priceCurrency: String?,
        link: String,
        location: String,
        isPublic: Boolean,
        collectionId: String?
    ) = LodgingRequest(
        name = name,
        type = type,
        description = description,
        checkIn = checkIn?.takeIf { it.isNotBlank() },
        checkOut = checkOut?.takeIf { it.isNotBlank() },
        timezone = timezone?.takeIf { it.isNotBlank() },
        reservationNumber = reservationNumber,
        price = price?.takeIf { it.isNotBlank() },
        priceCurrency = priceCurrency?.takeIf { it.isNotBlank() },
        link = link,
        location = location,
        isPublic = isPublic,
        collection = collectionId
    )

    override suspend fun createLodging(
        name: String,
        type: String,
        description: String,
        checkIn: String?,
        checkOut: String?,
        timezone: String?,
        reservationNumber: String,
        price: String?,
        priceCurrency: String?,
        link: String,
        location: String,
        isPublic: Boolean,
        collectionId: String
    ): Lodging {
        val session = sessionProvider()
        val response = httpClient.post("${session.baseUrl}/api/lodging/") {
            contentType(ContentType.Application.Json)
            headers { commonHeaders(session.sessionToken) }
            setBody(body(name, type, description, checkIn, checkOut, timezone, reservationNumber,
                price, priceCurrency, link, location, isPublic, collectionId))
        }
        return response.parseAs("create lodging")
    }

    override suspend fun updateLodging(
        lodgingId: String,
        name: String,
        type: String,
        description: String,
        checkIn: String?,
        checkOut: String?,
        timezone: String?,
        reservationNumber: String,
        price: String?,
        priceCurrency: String?,
        link: String,
        location: String,
        isPublic: Boolean
    ): Lodging {
        val session = sessionProvider()
        val request = body(name, type, description, checkIn, checkOut, timezone, reservationNumber,
            price, priceCurrency, link, location, isPublic, null)
        val response = httpClient.patch("${session.baseUrl}/api/lodging/$lodgingId/") {
            contentType(ContentType.Application.Json)
            headers { commonHeaders(session.sessionToken) }
            setBody(json.encodePatch(request, explicitFields = mapOf(
                "check_in" to patchString(checkIn),
                "check_out" to patchString(checkOut),
                "timezone" to patchString(timezone),
                "price" to patchString(price),
                "price_currency" to patchString(priceCurrency),
            )))
        }
        return response.parseAs("update lodging")
    }

    override suspend fun deleteLodging(lodgingId: String) {
        val session = sessionProvider()
        val response = httpClient.delete("${session.baseUrl}/api/lodging/$lodgingId/") {
            headers { commonHeaders(session.sessionToken) }
        }
        if (!response.status.isSuccess()) {
            val errorBody = response.body<String>()
            logger.e { "Failed to delete lodging: ${response.status}; ${errorBodyForLog(errorBody)}" }
            throw HttpException(
                response.status.value,
                "Failed to delete the lodging: ${response.status}",
                detail = safeErrorDetail(errorBody, json),
            )
        }
    }

    private suspend fun HttpResponse.parseAs(action: String): Lodging {
        val responseText = body<String>()
        if (!status.isSuccess()) {
            logger.e { "Failed to $action: $status; ${errorBodyForLog(responseText)}" }
            throw HttpException(
                status.value,
                "Failed to $action with status: $status",
                detail = safeErrorDetail(responseText, json),
            )
        }
        return try {
            json.decodeFromString<LodgingDTO>(responseText).toDomainModel()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logger.jsonParseError("Failed to parse $action response", responseText, e)
            throw HttpException(
                status.value,
                "The $action request succeeded, but its response could not be decoded",
                isDecodeErrorAfterSuccess = true,
            )
        }
    }
}
