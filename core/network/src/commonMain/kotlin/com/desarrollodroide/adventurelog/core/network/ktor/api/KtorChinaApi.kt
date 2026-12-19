package com.desarrollodroide.adventurelog.core.network.ktor.api

import co.touchlab.kermit.Logger
import com.desarrollodroide.adventurelog.core.network.api.ChinaApi
import com.desarrollodroide.adventurelog.core.network.ktor.HttpException
import com.desarrollodroide.adventurelog.core.network.ktor.SessionInfo
import com.desarrollodroide.adventurelog.core.network.ktor.commonHeaders
import com.desarrollodroide.adventurelog.core.network.ktor.defaultJson
import com.desarrollodroide.adventurelog.core.network.model.china.ChinaHomeDashboardDTO
import com.desarrollodroide.adventurelog.core.network.model.china.ChinaPackingTemplatesResponseDTO
import com.desarrollodroide.adventurelog.core.network.model.china.ChinaPoiSearchResponseDTO
import com.desarrollodroide.adventurelog.core.network.model.china.ChinaReverseGeocodeResponseDTO
import com.desarrollodroide.adventurelog.core.network.model.china.ChinaTripExtResponseDTO
import com.desarrollodroide.adventurelog.core.network.model.china.ChinaWeatherResponseDTO
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.headers
import io.ktor.client.request.parameter
import io.ktor.client.request.patch
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class KtorChinaApi(
    private val httpClient: HttpClient,
    private val sessionProvider: () -> SessionInfo,
    private val json: Json = defaultJson,
) : ChinaApi {

    private val logger = Logger.withTag("KtorChinaApi")

    override suspend fun searchPoi(
        query: String,
        city: String?,
        page: Int,
        size: Int,
    ): ChinaPoiSearchResponseDTO {
        val session = requireSession()
        val url = "${session.baseUrl}/api/china/map/search/"
        val response = httpClient.get(url) {
            headers { commonHeaders(session.sessionToken) }
            parameter("q", query.trim())
            city?.trim()?.takeIf { it.isNotEmpty() }?.let { parameter("city", it) }
            parameter("page", page.coerceIn(1, 100))
            parameter("size", size.coerceIn(1, 25))
        }
        return decodeOrThrow(response, "searchPoi")
    }

    override suspend fun reverseGeocode(
        lat: Double,
        lon: Double,
    ): ChinaReverseGeocodeResponseDTO {
        val session = requireSession()
        val url = "${session.baseUrl}/api/china/map/reverse/"
        val response = httpClient.get(url) {
            headers { commonHeaders(session.sessionToken) }
            parameter("lat", lat.toString())
            parameter("lon", lon.toString())
        }
        return decodeOrThrow(response, "reverseGeocode")
    }

    override suspend fun getWeather(
        adcode: String?,
        city: String?,
    ): ChinaWeatherResponseDTO {
        val session = requireSession()
        val url = "${session.baseUrl}/api/china/weather/"
        val response = httpClient.get(url) {
            headers { commonHeaders(session.sessionToken) }
            adcode?.trim()?.takeIf { it.isNotEmpty() }?.let { parameter("adcode", it) }
            city?.trim()?.takeIf { it.isNotEmpty() }?.let { parameter("city", it) }
        }
        return decodeOrThrow(response, "getWeather")
    }

    override suspend fun getPackingTemplates(): ChinaPackingTemplatesResponseDTO {
        val session = requireSession()
        val url = "${session.baseUrl}/api/china/packing-templates/"
        val response = httpClient.get(url) {
            headers { commonHeaders(session.sessionToken) }
        }
        return decodeOrThrow(response, "getPackingTemplates")
    }

    override suspend fun getHomeDashboard(): ChinaHomeDashboardDTO {
        val session = requireSession()
        val url = "${session.baseUrl}/api/china/home-dashboard/"
        val response = httpClient.get(url) {
            headers { commonHeaders(session.sessionToken) }
        }
        return decodeOrThrow(response, "getHomeDashboard")
    }

    override suspend fun getTripExt(
        kind: String,
        id: String,
    ): ChinaTripExtResponseDTO {
        val session = requireSession()
        val url = "${session.baseUrl}/api/china/trip-ext/${kind.trim()}/${id.trim()}/"
        val response = httpClient.get(url) {
            headers { commonHeaders(session.sessionToken) }
        }
        return decodeOrThrow(response, "getTripExt")
    }

    override suspend fun patchTripExt(
        kind: String,
        id: String,
        payload: JsonObject,
    ): ChinaTripExtResponseDTO {
        val session = requireSession()
        val url = "${session.baseUrl}/api/china/trip-ext/${kind.trim()}/${id.trim()}/"
        val body = buildJsonObject { put("china_ext", payload) }
        val response = httpClient.patch(url) {
            headers { commonHeaders(session.sessionToken) }
            contentType(ContentType.Application.Json)
            setBody(body)
        }
        return decodeOrThrow(response, "patchTripExt")
    }

    private fun requireSession(): SessionInfo {
        val info = sessionProvider()
        val base = info.baseUrl.trimEnd('/')
        if (base.isEmpty()) {
            throw IllegalStateException("Base URL is not initialized, login must be called first")
        }
        return info.copy(baseUrl = base)
    }

    private suspend inline fun <reified T> decodeOrThrow(
        response: HttpResponse,
        operation: String,
    ): T {
        if (!response.status.isSuccess()) {
            logger.e { "ChinaApi $operation failed with status ${response.status}" }
            throw HttpException(
                code = response.status.value,
                message = "ChinaApi $operation failed with status: ${response.status}",
            )
        }
        val bodyText = response.bodyAsText()
        return json.decodeFromString(bodyText)
    }
}
