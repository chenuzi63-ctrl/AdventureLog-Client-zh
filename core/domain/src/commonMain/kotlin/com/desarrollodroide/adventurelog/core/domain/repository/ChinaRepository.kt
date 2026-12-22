package com.desarrollodroide.adventurelog.core.domain.repository

import com.desarrollodroide.adventurelog.core.common.ApiResponse
import com.desarrollodroide.adventurelog.core.common.Either
import com.desarrollodroide.adventurelog.core.model.AnnualFootprintReport
import com.desarrollodroide.adventurelog.core.model.ChinaHomeDashboard
import com.desarrollodroide.adventurelog.core.model.ChinaPackingTemplate
import com.desarrollodroide.adventurelog.core.model.ChinaPoiSearchResult
import com.desarrollodroide.adventurelog.core.model.ChinaReverseGeocodeResult
import com.desarrollodroide.adventurelog.core.model.ChinaTripExt
import com.desarrollodroide.adventurelog.core.model.ChinaTripExtData
import com.desarrollodroide.adventurelog.core.model.ChinaTripExtKind
import com.desarrollodroide.adventurelog.core.model.ChinaWeather
import com.desarrollodroide.adventurelog.core.model.FootprintCheckInRecord
import com.desarrollodroide.adventurelog.core.model.FootprintCheckInRequest
import com.desarrollodroide.adventurelog.core.model.FootprintSummary
import com.desarrollodroide.adventurelog.core.model.ScenicSpotRecord
import com.desarrollodroide.adventurelog.core.model.TransportLineRecord
import com.desarrollodroide.adventurelog.core.model.TripBudgetSummary
import com.desarrollodroide.adventurelog.core.model.TripBudgetUpdateRequest
import com.desarrollodroide.adventurelog.core.model.TripExpense
import com.desarrollodroide.adventurelog.core.model.TripExpenseCreateRequest
import com.desarrollodroide.adventurelog.core.model.TripExpenseUpdateRequest

data class CollectionTripExtensions(
    val transportation: Map<String, ChinaTripExtData.Transportation> = emptyMap(),
    val lodging: Map<String, ChinaTripExtData.Lodging> = emptyMap(),
    val location: Map<String, ChinaTripExtData.Location> = emptyMap(),
)

interface ChinaRepository {
    suspend fun searchPoi(
        query: String,
        city: String? = null,
        page: Int = 1,
        size: Int = 20,
    ): Either<ApiResponse, ChinaPoiSearchResult>

    suspend fun reverseGeocode(
        lat: Double,
        lon: Double,
    ): Either<ApiResponse, ChinaReverseGeocodeResult>

    suspend fun getWeather(
        adcode: String? = null,
        city: String? = null,
    ): Either<ApiResponse, ChinaWeather>

    suspend fun getPackingTemplates(): Either<ApiResponse, List<ChinaPackingTemplate>>

    suspend fun getHomeDashboard(): Either<ApiResponse, ChinaHomeDashboard>

    suspend fun getCollectionTripExtensions(
        collectionId: String,
    ): Either<ApiResponse, CollectionTripExtensions>

    suspend fun getTripExt(
        kind: ChinaTripExtKind,
        id: String,
    ): Either<ApiResponse, ChinaTripExt>

    suspend fun patchTripExt(
        kind: ChinaTripExtKind,
        id: String,
        data: ChinaTripExtData,
    ): Either<ApiResponse, ChinaTripExt>

    // ── F4 旅行预算 ──

    suspend fun getTripBudget(tripId: String): Either<ApiResponse, TripBudgetSummary>

    suspend fun patchTripBudget(
        tripId: String,
        request: TripBudgetUpdateRequest,
    ): Either<ApiResponse, TripBudgetSummary>

    suspend fun getTripExpenses(tripId: String): Either<ApiResponse, List<TripExpense>>

    suspend fun createTripExpense(
        tripId: String,
        request: TripExpenseCreateRequest,
    ): Either<ApiResponse, TripExpense>

    suspend fun patchTripExpense(
        tripId: String,
        expenseId: String,
        request: TripExpenseUpdateRequest,
    ): Either<ApiResponse, TripExpense>

    suspend fun deleteTripExpense(
        tripId: String,
        expenseId: String,
    ): Either<ApiResponse, Unit>

    // ── F3 中国式足迹 ──

    suspend fun getFootprintSummary(): Either<ApiResponse, FootprintSummary>

    suspend fun getScenicFootprints(
        level: String? = null,
        province: String? = null,
        checkedIn: Boolean? = null,
    ): Either<ApiResponse, List<ScenicSpotRecord>>

    suspend fun getTransportFootprints(kind: String): Either<ApiResponse, List<TransportLineRecord>>

    suspend fun createFootprintCheckIn(
        request: FootprintCheckInRequest,
    ): Either<ApiResponse, FootprintCheckInRecord>

    suspend fun deleteFootprintCheckIn(checkInId: String): Either<ApiResponse, Unit>

    suspend fun getAnnualFootprintReport(year: Int? = null): Either<ApiResponse, AnnualFootprintReport>
}
