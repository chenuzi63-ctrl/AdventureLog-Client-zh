package com.desarrollodroide.adventurelog.core.network.ktor.api

import com.desarrollodroide.adventurelog.core.network.ktor.commonHeaders
import io.ktor.client.request.delete
import co.touchlab.kermit.Logger
import com.desarrollodroide.adventurelog.core.network.api.ContentApi
import com.desarrollodroide.adventurelog.core.network.ktor.HttpException
import com.desarrollodroide.adventurelog.core.network.ktor.defaultJson
import com.desarrollodroide.adventurelog.core.network.ktor.errorBodyForLog
import com.desarrollodroide.adventurelog.core.network.ktor.jsonParseError
import com.desarrollodroide.adventurelog.core.network.ktor.safeErrorDetail
import com.desarrollodroide.adventurelog.core.network.ktor.SessionInfo
import com.desarrollodroide.adventurelog.core.network.model.response.ContentImageDTO
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.headers
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException

class KtorContentApi(
    private val httpClient: HttpClient,
    private val sessionProvider: () -> SessionInfo
) : ContentApi {
    
    private val logger = Logger.withTag("KtorContentApi")
    
    override suspend fun uploadImage(
        contentType: String,
        objectId: String,
        imageBytes: ByteArray,
        fileName: String
    ): ContentImageDTO? {
        val sessionInfo = sessionProvider()
        val url = "${sessionInfo.baseUrl}/api/images/"
        logger.d { "Uploading image for $contentType: $objectId" }
        
        val response = httpClient.post(url) {
            headers {
                sessionInfo.sessionToken?.let { token ->
                    append("X-Session-Token", token)
                }
            }
            setBody(MultiPartFormDataContent(
                formData {
                    append("content_type", contentType)
                    append("object_id", objectId)
                    append("image", imageBytes, Headers.build {
                        append(HttpHeaders.ContentDisposition, "filename=\"$fileName\"")
                    })
                }
            ))
        }
        
        val responseText = response.body<String>()
        if (!response.status.isSuccess()) {
            logger.e { "Failed to upload image: ${response.status}; ${errorBodyForLog(responseText)}" }
            throw HttpException(
                response.status.value,
                "Failed to upload image with status: ${response.status}",
                detail = safeErrorDetail(responseText, defaultJson),
            )
        }
        return try {
            defaultJson.decodeFromString<ContentImageDTO>(responseText)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logger.jsonParseError("Uploaded image response parse error", responseText, e)
            throw HttpException(
                response.status.value,
                "The image was uploaded, but its response could not be decoded",
                isDecodeErrorAfterSuccess = true,
            )
        }
    }

    override suspend fun uploadAttachment(contentType: String, objectId: String, bytes: ByteArray, fileName: String) {
        val session = sessionProvider()
        val safeName = fileName.map { if (it < ' ' || it in "\"/\\") '_' else it }.joinToString("")
        val response = httpClient.post("${session.baseUrl}/api/attachments/") {
            headers {
                session.sessionToken?.let { append("X-Session-Token", it) }
            }
            setBody(MultiPartFormDataContent(formData {
                append("content_type", contentType)
                append("object_id", objectId)
                append("file", bytes, Headers.build {
                    append(HttpHeaders.ContentDisposition, "filename=\"$safeName\"")
                    append(HttpHeaders.ContentType, "application/octet-stream")
                })
            }))
        }
        if (!response.status.isSuccess()) {
            throw HttpException(response.status.value, "Attachment upload failed")
        }
    }

    override suspend fun deleteImage(imageId: String) {
        val sessionInfo = sessionProvider()
        val response = httpClient.delete("${sessionInfo.baseUrl}/api/images/$imageId/") {
            headers {
                commonHeaders(sessionInfo.sessionToken)
            }
        }
        if (!response.status.isSuccess()) {
            throw HttpException(response.status.value, "Failed to delete image with status: ${response.status}")
        }
    }

    override suspend fun setPrimaryImage(imageId: String) {
        val sessionInfo = sessionProvider()
        val response = httpClient.post("${sessionInfo.baseUrl}/api/images/$imageId/toggle_primary/") {
            headers {
                commonHeaders(sessionInfo.sessionToken)
            }
        }
        if (!response.status.isSuccess()) {
            throw HttpException(response.status.value, "Failed to set the primary image with status: ${response.status}")
        }
    }
}
