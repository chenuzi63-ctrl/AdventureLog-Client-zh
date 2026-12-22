package com.desarrollodroide.adventurelog.core.network.ktor.api

import co.touchlab.kermit.Logger
import com.desarrollodroide.adventurelog.core.network.api.ChinaApi
import com.desarrollodroide.adventurelog.core.network.ktor.HttpException
import com.desarrollodroide.adventurelog.core.network.ktor.SessionInfo
import com.desarrollodroide.adventurelog.core.network.ktor.commonHeaders
import com.desarrollodroide.adventurelog.core.network.ktor.defaultJson
import com.desarrollodroide.adventurelog.core.network.ktor.errorBodyForLog
import com.desarrollodroide.adventurelog.core.network.ktor.jsonParseError
import com.desarrollodroide.adventurelog.core.network.ktor.safeErrorDetail
import com.desarrollodroide.adventurelog.core.network.model.china.AnnualFootprintReportDTO
import com.desarrollodroide.adventurelog.core.network.model.china.ChinaHomeDashboardDTO
import com.desarrollodroide.adventurelog.core.network.model.china.ChinaPackingTemplatesResponseDTO
import com.desarrollodroide.adventurelog.core.network.model.china.ChinaPoiSearchResponseDTO
import com.desarrollodroide.adventurelog.core.network.model.china.ChinaReverseGeocodeResponseDTO
import com.desarrollodroide.adventurelog.core.network.model.china.CollectionTripExtensionsDTO
import com.desarrollodroide.adventurelog.core.network.model.china.ChinaTripExtResponseDTO
import com.desarrollodroide.adventurelog.core.network.model.china.ChinaWeatherResponseDTO
import com.desarrollodroide.adventurelog.core.network.model.china.FootprintCheckInDTO
import com.desarrollodroide.adventurelog.core.network.model.china.FootprintCheckInRequestDTO
import com.desarrollodroide.adventurelog.core.network.model.china.FootprintSummaryDTO
import com.desarrollodroide.adventurelog.core.network.model.china.ScenicSpotListResponseDTO
import com.desarrollodroide.adventurelog.core.network.model.china.TransportLineListResponseDTO
import com.desarrollodroide.adventurelog.core.network.model.china.TripBudgetSummaryDTO
import com.desarrollodroide.adventurelog.core.network.model.china.TripBudgetUpdateRequestDTO
import com.desarrollodroide.adventurelog.core.network.model.china.TripExpenseCreateRequestDTO
import com.desarrollodroide.adventurelog.core.network.model.china.TripExpenseDTO
import com.desarrollodroide.adventurelog.core.network.model.china.TripExpenseListResponseDTO
import com.desarrollodroide.adventurelog.core.network.model.china.TripExpenseUpdateRequestDTO
import com.desarrollodroide.adventurelog.core.network.model.china.toJsonObject
import io.ktor.client.HttpClient
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.headers
import io.ktor.client.request.parameter
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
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

    override suspend fun getCollectionTripExtensions(collectionId: String): CollectionTripExtensionsDTO {
        val session = requireSession()
        val url = "${session.baseUrl}/api/china/collections/${collectionId.trim()}/trip-ext/"
        val response = httpClient.get(url) {
            headers { commonHeaders(session.sessionToken) }
        }
        return decodeOrThrow(response, "getCollectionTripExtensions")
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

    // ── F4 旅行预算 ──

    override suspend fun getTripBudget(tripId: String): TripBudgetSummaryDTO {
        val session = requireSession()
        val url = "${session.baseUrl}/api/china/budgets/${tripId.trim()}/"
        val response = httpClient.get(url) {
            headers { commonHeaders(session.sessionToken) }
        }
        return decodeOrThrow(response, "getTripBudget")
    }

    override suspend fun patchTripBudget(
        tripId: String,
        payload: TripBudgetUpdateRequestDTO,
    ): TripBudgetSummaryDTO {
        val session = requireSession()
        val url = "${session.baseUrl}/api/china/budgets/${tripId.trim()}/"
        val response = httpClient.patch(url) {
            headers { commonHeaders(session.sessionToken) }
            contentType(ContentType.Application.Json)
            setBody(payload.toJsonObject())
        }
        return decodeOrThrow(response, "patchTripBudget")
    }

    override suspend fun getTripExpenses(tripId: String): TripExpenseListResponseDTO {
        val session = requireSession()
        val url = "${session.baseUrl}/api/china/budgets/${tripId.trim()}/expenses/"
        val response = httpClient.get(url) {
            headers { commonHeaders(session.sessionToken) }
        }
        return decodeOrThrow(response, "getTripExpenses")
    }

    override suspend fun createTripExpense(
        tripId: String,
        payload: TripExpenseCreateRequestDTO,
    ): TripExpenseDTO {
        val session = requireSession()
        val url = "${session.baseUrl}/api/china/budgets/${tripId.trim()}/expenses/"
        val response = httpClient.post(url) {
            headers { commonHeaders(session.sessionToken) }
            contentType(ContentType.Application.Json)
            setBody(payload.toJsonObject())
        }
        return decodeOrThrow(response, "createTripExpense")
    }

    override suspend fun patchTripExpense(
        tripId: String,
        expenseId: String,
        payload: TripExpenseUpdateRequestDTO,
    ): TripExpenseDTO {
        val session = requireSession()
        val url = "${session.baseUrl}/api/china/budgets/${tripId.trim()}/expenses/${expenseId.trim()}/"
        val response = httpClient.patch(url) {
            headers { commonHeaders(session.sessionToken) }
            contentType(ContentType.Application.Json)
            setBody(payload.toJsonObject())
        }
        return decodeOrThrow(response, "patchTripExpense")
    }

    override suspend fun deleteTripExpense(
        tripId: String,
        expenseId: String,
    ) {
        val session = requireSession()
        val url = "${session.baseUrl}/api/china/budgets/${tripId.trim()}/expenses/${expenseId.trim()}/"
        val response = httpClient.delete(url) {
            headers { commonHeaders(session.sessionToken) }
        }
        ensureSuccess(response, "deleteTripExpense")
    }

    // ── F3 中国式足迹 ──

    override suspend fun getFootprintSummary(): FootprintSummaryDTO {
        val session = requireSession()
        val url = "${session.baseUrl}/api/china/footprints/summary/"
        val response = httpClient.get(url) {
            headers { commonHeaders(session.sessionToken) }
        }
        return decodeOrThrow(response, "getFootprintSummary")
    }

    override suspend fun getScenicFootprints(
        level: String?,
        province: String?,
        checkedIn: Boolean?,
    ): ScenicSpotListResponseDTO {
        val session = requireSession()
        val url = "${session.baseUrl}/api/china/footprints/scenic/"
        val response = httpClient.get(url) {
            headers { commonHeaders(session.sessionToken) }
            level?.trim()?.takeIf { it.isNotEmpty() }?.let { parameter("level", it) }
            province?.trim()?.takeIf { it.isNotEmpty() }?.let { parameter("province", it) }
            checkedIn?.let { parameter("checked_in", if (it) "true" else "false") }
        }
        return decodeOrThrow(response, "getScenicFootprints")
    }

    override suspend fun getTransportFootprints(kind: String): TransportLineListResponseDTO {
        val session = requireSession()
        val url = "${session.baseUrl}/api/china/footprints/transport/"
        val response = httpClient.get(url) {
            headers { commonHeaders(session.sessionToken) }
            parameter("kind", kind.trim())
        }
        return decodeOrThrow(response, "getTransportFootprints")
    }

    override suspend fun createFootprintCheckIn(
        payload: FootprintCheckInRequestDTO,
    ): FootprintCheckInDTO {
        val session = requireSession()
        val url = "${session.baseUrl}/api/china/footprints/check-in/"
        val response = httpClient.post(url) {
            headers { commonHeaders(session.sessionToken) }
            contentType(ContentType.Application.Json)
            setBody(payload.toJsonObject())
        }
        return decodeOrThrow(response, "createFootprintCheckIn")
    }

    override suspend fun deleteFootprintCheckIn(checkInId: String) {
        val session = requireSession()
        val url = "${session.baseUrl}/api/china/footprints/check-in/${checkInId.trim()}/"
        val response = httpClient.delete(url) {
            headers { commonHeaders(session.sessionToken) }
        }
        ensureSuccess(response, "deleteFootprintCheckIn")
    }

    override suspend fun getAnnualFootprintReport(year: Int?): AnnualFootprintReportDTO {
        val session = requireSession()
        val url = "${session.baseUrl}/api/china/footprints/annual-report/"
        val response = httpClient.get(url) {
            headers { commonHeaders(session.sessionToken) }
            year?.let { parameter("year", it.toString().padStart(4, '0')) }
        }
        return decodeOrThrow(response, "getAnnualFootprintReport")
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
        ensureSuccess(response, operation)
        val bodyText = response.bodyAsText()
        return try {
            json.decodeFromString(bodyText)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logger.jsonParseError("ChinaApi $operation response parse error", bodyText, e)
            throw HttpException(
                code = response.status.value,
                message = "ChinaApi $operation succeeded, but its response could not be decoded",
                isDecodeErrorAfterSuccess = true,
            )
        }
    }

    private suspend fun ensureSuccess(
        response: HttpResponse,
        operation: String,
    ) {
        if (!response.status.isSuccess()) {
            val errorBody = response.bodyAsText()
            logger.e {
                "ChinaApi $operation failed with status ${response.status}; ${errorBodyForLog(errorBody)}"
            }
            throw HttpException(
                code = response.status.value,
                message = "ChinaApi $operation failed with status: ${response.status}",
                detail = safeErrorDetail(errorBody, json),
            )
        }
    }
}
