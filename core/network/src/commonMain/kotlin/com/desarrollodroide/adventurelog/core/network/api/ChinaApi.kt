package com.desarrollodroide.adventurelog.core.network.api

import com.desarrollodroide.adventurelog.core.network.model.china.ChinaHomeDashboardDTO
import com.desarrollodroide.adventurelog.core.network.model.china.ChinaPackingTemplatesResponseDTO
import com.desarrollodroide.adventurelog.core.network.model.china.ChinaPoiSearchResponseDTO
import com.desarrollodroide.adventurelog.core.network.model.china.ChinaReverseGeocodeResponseDTO
import com.desarrollodroide.adventurelog.core.network.model.china.ChinaTripExtResponseDTO
import com.desarrollodroide.adventurelog.core.network.model.china.ChinaWeatherResponseDTO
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

    suspend fun getTripExt(
        kind: String,
        id: String,
    ): ChinaTripExtResponseDTO

    suspend fun patchTripExt(
        kind: String,
        id: String,
        payload: JsonObject,
    ): ChinaTripExtResponseDTO
}
