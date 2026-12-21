package com.desarrollodroide.adventurelog.core.network.ktor.api

import co.touchlab.kermit.Logger
import com.desarrollodroide.adventurelog.core.model.Note
import com.desarrollodroide.adventurelog.core.network.api.NoteApi
import com.desarrollodroide.adventurelog.core.network.ktor.HttpException
import com.desarrollodroide.adventurelog.core.network.ktor.SessionInfo
import com.desarrollodroide.adventurelog.core.network.ktor.commonHeaders
import com.desarrollodroide.adventurelog.core.network.ktor.defaultJson
import com.desarrollodroide.adventurelog.core.network.ktor.errorBodyForLog
import com.desarrollodroide.adventurelog.core.network.ktor.jsonParseError
import com.desarrollodroide.adventurelog.core.network.ktor.safeErrorDetail
import com.desarrollodroide.adventurelog.core.network.model.request.NoteRequest
import com.desarrollodroide.adventurelog.core.network.model.request.encodePatch
import com.desarrollodroide.adventurelog.core.network.model.request.patchString
import com.desarrollodroide.adventurelog.core.network.model.response.NoteDTO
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

class KtorNoteApi(
    private val httpClient: HttpClient,
    private val sessionProvider: () -> SessionInfo,
    private val json: Json = defaultJson,
) : NoteApi {

    private val logger = Logger.withTag("KtorNoteApi")

    override suspend fun createNote(
        name: String,
        content: String,
        date: String?,
        isPublic: Boolean,
        collectionId: String
    ): Note {
        val session = sessionProvider()
        val response = httpClient.post("${session.baseUrl}/api/notes/") {
            contentType(ContentType.Application.Json)
            headers { commonHeaders(session.sessionToken) }
            setBody(NoteRequest(name, content, date?.takeIf { it.isNotBlank() }, isPublic, collectionId))
        }
        return response.parseAs("create note")
    }

    override suspend fun updateNote(
        noteId: String,
        name: String,
        content: String,
        date: String?,
        isPublic: Boolean
    ): Note {
        val session = sessionProvider()
        val request = NoteRequest(name, content, date?.takeIf { it.isNotBlank() }, isPublic)
        val response = httpClient.patch("${session.baseUrl}/api/notes/$noteId/") {
            contentType(ContentType.Application.Json)
            headers { commonHeaders(session.sessionToken) }
            setBody(json.encodePatch(request, explicitFields = mapOf("date" to patchString(date))))
        }
        return response.parseAs("update note")
    }

    override suspend fun deleteNote(noteId: String) {
        val session = sessionProvider()
        val response = httpClient.delete("${session.baseUrl}/api/notes/$noteId/") {
            headers { commonHeaders(session.sessionToken) }
        }
        if (!response.status.isSuccess()) {
            val errorBody = response.body<String>()
            logger.e { "Failed to delete note: ${response.status}; ${errorBodyForLog(errorBody)}" }
            throw HttpException(
                response.status.value,
                "Failed to delete the note: ${response.status}",
                detail = safeErrorDetail(errorBody, json),
            )
        }
    }

    private suspend fun HttpResponse.parseAs(action: String): Note {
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
            json.decodeFromString<NoteDTO>(responseText).toDomainModel()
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
