package com.desarrollodroide.adventurelog.core.network.api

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
import kotlinx.serialization.json.JsonObject

/**
 * 国内扩展接口契约（统一挂载于 `/api/china/` 前缀，复用官方鉴权与 Ktor 客户端）。
 */
interface ChinaApi {
    suspend fun searchPoi(
        query: String,
        city: String? = null,
        page: Int = 1,
        size: Int = 20,
    ): ChinaPoiSearchResponseDTO

    suspend fun reverseGeocode(
        lat: Double,
        lon: Double,
    ): ChinaReverseGeocodeResponseDTO

    suspend fun getWeather(
        adcode: String? = null,
        city: String? = null,
    ): ChinaWeatherResponseDTO

    suspend fun getPackingTemplates(): ChinaPackingTemplatesResponseDTO

    suspend fun getHomeDashboard(): ChinaHomeDashboardDTO

    suspend fun getCollectionTripExtensions(collectionId: String): CollectionTripExtensionsDTO

    suspend fun getTripExt(
        kind: String,
        id: String,
    ): ChinaTripExtResponseDTO

    suspend fun patchTripExt(
        kind: String,
        id: String,
        payload: JsonObject,
    ): ChinaTripExtResponseDTO

    // ── F4 旅行预算 ──

    suspend fun getTripBudget(tripId: String): TripBudgetSummaryDTO

    suspend fun patchTripBudget(
        tripId: String,
        payload: TripBudgetUpdateRequestDTO,
    ): TripBudgetSummaryDTO

    suspend fun getTripExpenses(tripId: String): TripExpenseListResponseDTO

    suspend fun createTripExpense(
        tripId: String,
        payload: TripExpenseCreateRequestDTO,
    ): TripExpenseDTO

    suspend fun patchTripExpense(
        tripId: String,
        expenseId: String,
        payload: TripExpenseUpdateRequestDTO,
    ): TripExpenseDTO

    suspend fun deleteTripExpense(
        tripId: String,
        expenseId: String,
    )

    // ── F3 中国式足迹 ──

    suspend fun getFootprintSummary(): FootprintSummaryDTO

    suspend fun getScenicFootprints(
        level: String? = null,
        province: String? = null,
        checkedIn: Boolean? = null,
    ): ScenicSpotListResponseDTO

    suspend fun getTransportFootprints(kind: String): TransportLineListResponseDTO

    suspend fun createFootprintCheckIn(payload: FootprintCheckInRequestDTO): FootprintCheckInDTO

    suspend fun deleteFootprintCheckIn(checkInId: String)

    suspend fun getAnnualFootprintReport(year: Int? = null): AnnualFootprintReportDTO
}
