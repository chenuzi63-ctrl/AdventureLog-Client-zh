package com.desarrollodroide.adventurelog.core.testing

import com.desarrollodroide.adventurelog.core.common.ApiResponse
import com.desarrollodroide.adventurelog.core.common.Either
import com.desarrollodroide.adventurelog.core.domain.repository.CollectionTripExtensions
import com.desarrollodroide.adventurelog.core.domain.repository.ChinaRepository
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

open class ChinaRepositoryStub : ChinaRepository {
    override suspend fun searchPoi(
        query: String,
        city: String?,
        page: Int,
        size: Int,
    ): Either<ApiResponse, ChinaPoiSearchResult> = unused()

    override suspend fun reverseGeocode(
        lat: Double,
        lon: Double,
    ): Either<ApiResponse, ChinaReverseGeocodeResult> = unused()

    override suspend fun getWeather(
        adcode: String?,
        city: String?,
    ): Either<ApiResponse, ChinaWeather> = unused()

    override suspend fun getPackingTemplates(): Either<ApiResponse, List<ChinaPackingTemplate>> = unused()

    override suspend fun getHomeDashboard(): Either<ApiResponse, ChinaHomeDashboard> = unused()

    override suspend fun getCollectionTripExtensions(
        collectionId: String,
    ): Either<ApiResponse, CollectionTripExtensions> = unused()

    override suspend fun getTripExt(
        kind: ChinaTripExtKind,
        id: String,
    ): Either<ApiResponse, ChinaTripExt> = unused()

    override suspend fun patchTripExt(
        kind: ChinaTripExtKind,
        id: String,
        data: ChinaTripExtData,
    ): Either<ApiResponse, ChinaTripExt> = unused()

    override suspend fun getTripBudget(tripId: String): Either<ApiResponse, TripBudgetSummary> = unused()

    override suspend fun patchTripBudget(
        tripId: String,
        request: TripBudgetUpdateRequest,
    ): Either<ApiResponse, TripBudgetSummary> = unused()

    override suspend fun getTripExpenses(tripId: String): Either<ApiResponse, List<TripExpense>> = unused()

    override suspend fun createTripExpense(
        tripId: String,
        request: TripExpenseCreateRequest,
    ): Either<ApiResponse, TripExpense> = unused()

    override suspend fun patchTripExpense(
        tripId: String,
        expenseId: String,
        request: TripExpenseUpdateRequest,
    ): Either<ApiResponse, TripExpense> = unused()

    override suspend fun deleteTripExpense(
        tripId: String,
        expenseId: String,
    ): Either<ApiResponse, Unit> = unused()

    override suspend fun getFootprintSummary(): Either<ApiResponse, FootprintSummary> = unused()

    override suspend fun getScenicFootprints(
        level: String?,
        province: String?,
        checkedIn: Boolean?,
    ): Either<ApiResponse, List<ScenicSpotRecord>> = unused()

    override suspend fun getTransportFootprints(kind: String): Either<ApiResponse, List<TransportLineRecord>> =
        unused()

    override suspend fun createFootprintCheckIn(
        request: FootprintCheckInRequest,
    ): Either<ApiResponse, FootprintCheckInRecord> = unused()

    override suspend fun deleteFootprintCheckIn(checkInId: String): Either<ApiResponse, Unit> = unused()

    override suspend fun getAnnualFootprintReport(year: Int?): Either<ApiResponse, AnnualFootprintReport> = unused()
}
