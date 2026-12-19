package com.desarrollodroide.adventurelog.core.domain.repository

import com.desarrollodroide.adventurelog.core.common.ApiResponse
import com.desarrollodroide.adventurelog.core.common.Either
import com.desarrollodroide.adventurelog.core.model.ChinaHomeDashboard
import com.desarrollodroide.adventurelog.core.model.ChinaPackingTemplate
import com.desarrollodroide.adventurelog.core.model.ChinaPoiSearchResult
import com.desarrollodroide.adventurelog.core.model.ChinaReverseGeocodeResult
import com.desarrollodroide.adventurelog.core.model.ChinaTripExt
import com.desarrollodroide.adventurelog.core.model.ChinaTripExtData
import com.desarrollodroide.adventurelog.core.model.ChinaTripExtKind
import com.desarrollodroide.adventurelog.core.model.ChinaWeather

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

    suspend fun getTripExt(
        kind: ChinaTripExtKind,
        id: String,
    ): Either<ApiResponse, ChinaTripExt>

    suspend fun patchTripExt(
        kind: ChinaTripExtKind,
        id: String,
        data: ChinaTripExtData,
    ): Either<ApiResponse, ChinaTripExt>
}
