package com.desarrollodroide.adventurelog.core.testing

import com.desarrollodroide.adventurelog.core.common.ApiResponse
import com.desarrollodroide.adventurelog.core.common.Either
import com.desarrollodroide.adventurelog.core.domain.repository.ChinaRepository
import com.desarrollodroide.adventurelog.core.model.ChinaHomeDashboard
import com.desarrollodroide.adventurelog.core.model.ChinaPackingTemplate
import com.desarrollodroide.adventurelog.core.model.ChinaPoiSearchResult
import com.desarrollodroide.adventurelog.core.model.ChinaReverseGeocodeResult
import com.desarrollodroide.adventurelog.core.model.ChinaTripExt
import com.desarrollodroide.adventurelog.core.model.ChinaTripExtData
import com.desarrollodroide.adventurelog.core.model.ChinaTripExtKind
import com.desarrollodroide.adventurelog.core.model.ChinaWeather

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

    override suspend fun getTripExt(
        kind: ChinaTripExtKind,
        id: String,
    ): Either<ApiResponse, ChinaTripExt> = unused()

    override suspend fun patchTripExt(
        kind: ChinaTripExtKind,
        id: String,
        data: ChinaTripExtData,
    ): Either<ApiResponse, ChinaTripExt> = unused()
}
