package com.desarrollodroide.adventurelog.core.network.ktor.api

import co.touchlab.kermit.Logger
import com.desarrollodroide.adventurelog.core.model.VisitFormData
import com.desarrollodroide.adventurelog.core.network.api.VisitApi
import com.desarrollodroide.adventurelog.core.network.ktor.HttpException
import com.desarrollodroide.adventurelog.core.network.ktor.SessionInfo
import com.desarrollodroide.adventurelog.core.network.ktor.commonHeaders
import com.desarrollodroide.adventurelog.core.network.ktor.errorBodyForLog
import com.desarrollodroide.adventurelog.core.network.ktor.jsonParseError
import com.desarrollodroide.adventurelog.core.network.ktor.safeErrorDetail
import com.desarrollodroide.adventurelog.core.network.model.mappers.toVisitRequest
import com.desarrollodroide.adventurelog.core.network.model.request.CreateVisitRequest
import com.desarrollodroide.adventurelog.core.network.model.request.encodePatch
import com.desarrollodroide.adventurelog.core.network.model.request.patchString
import com.desarrollodroide.adventurelog.core.network.model.response.VisitDTO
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

class KtorVisitApi(
    private val httpClient: HttpClient,
    private val sessionProvider: () -> SessionInfo,
    private val json: Json
) : VisitApi {

    private val logger = Logger.withTag("KtorVisitApi")

    override suspend fun createVisit(locationId: String, visit: VisitFormData): VisitDTO {
        val session = sessionProvider()
        val response = httpClient.post("${session.baseUrl}/api/visits/") {
            contentType(ContentType.Application.Json)
            headers { commonHeaders(session.sessionToken) }
            setBody(CreateVisitRequest.from(locationId, visit.toVisitRequest()))
        }
        return response.parseAs("create visit")
    }

    override suspend fun updateVisit(
        visitId: String,
        locationId: String,
        visit: VisitFormData
    ): VisitDTO {
        val session = sessionProvider()
        val request = visit.toVisitRequest()
        val response = httpClient.patch("${session.baseUrl}/api/visits/$visitId/") {
            contentType(ContentType.Application.Json)
            headers { commonHeaders(session.sessionToken) }
            // The location cannot change; every clearable visit value is explicit on an edit.
            setBody(json.encodePatch(
                CreateVisitRequest.from(locationId, request),
                explicitFields = mapOf(
                    "start_date" to patchString(request.startDate),
                    "end_date" to patchString(request.endDate),
                    "timezone" to patchString(request.timezone),
                    "notes" to patchString(request.notes),
                ),
            ))
        }
        return response.parseAs("update visit")
    }

    override suspend fun deleteVisit(visitId: String) {
        val session = sessionProvider()
        val response = httpClient.delete("${session.baseUrl}/api/visits/$visitId/") {
            headers { commonHeaders(session.sessionToken) }
        }
        if (!response.status.isSuccess()) {
            val errorBody = response.body<String>()
            logger.e { "Failed to delete visit: ${response.status}; ${errorBodyForLog(errorBody)}" }
            throw HttpException(
                response.status.value,
                "Failed to delete visit: ${response.status}",
                detail = safeErrorDetail(errorBody, json),
            )
        }
    }

    private suspend fun HttpResponse.parseAs(action: String): VisitDTO {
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
            json.decodeFromString<VisitDTO>(responseText)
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
