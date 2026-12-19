package com.desarrollodroide.adventurelog.core.model

/**
 * 国内版 `/api/china/map/search/` 返回的单条 POI 结果（全链路 WGS-84）。
 */
data class ChinaPoiItem(
    val id: String,
    val name: String,
    val displayName: String,
    val lat: Double,
    val lon: Double,
    val adcode: String? = null,
    val province: String? = null,
    val city: String? = null,
    val district: String? = null,
    val category: String = "other",
    val types: String = "",
    val provider: String = "amap",
)

/**
 * 国内 POI 分类编码到中文标签的映射（对齐 `ChinaPoiSearchResultItem` 语义徽章文案）。
 */
object ChinaPoiCategoryLabels {
    const val DEFAULT_DEGRADED_MESSAGE: String = "高德搜索暂不可用，已自动切换至备用数据源"

    fun labelFor(category: String?): String = when (category?.trim()?.lowercase()) {
        "scenic" -> "景区"
        "food" -> "美食"
        "lodging" -> "住宿"
        "parking" -> "停车"
        "ev_charge" -> "充电"
        "service_area" -> "服务区"
        "restroom" -> "卫生间"
        "station" -> "车站"
        "airport" -> "机场"
        "metro" -> "地铁"
        else -> "其他"
    }

    fun providerLabelFor(provider: String?): String = when (provider?.trim()?.lowercase()) {
        "osm" -> "OSM"
        "amap", null, "" -> "高德"
        else -> provider.trim()
    }
}

data class ChinaPoiSearchResult(
    val provider: String,
    val degraded: Boolean,
    val message: String? = null,
    val results: List<ChinaPoiItem> = emptyList(),
)

data class ChinaReverseGeocodeResult(
    val provider: String,
    val degraded: Boolean,
    val message: String? = null,
    val displayName: String? = null,
    val province: String? = null,
    val city: String? = null,
    val district: String? = null,
    val street: String? = null,
    val adcode: String? = null,
    val lat: Double,
    val lon: Double,
)

data class ChinaWeatherLive(
    val weather: String? = null,
    val temperatureC: Int? = null,
    val windDirection: String? = null,
    val windPower: String? = null,
    val humidityPct: Int? = null,
)

data class ChinaWeatherForecast(
    val date: String? = null,
    val week: String? = null,
    val dayWeather: String? = null,
    val nightWeather: String? = null,
    val highC: Int? = null,
    val lowC: Int? = null,
    val dayWind: String? = null,
)

data class ChinaWeather(
    val provider: String,
    val resolvedAdcode: String? = null,
    val city: String,
    val fallbackUsed: Boolean = false,
    val updatedAt: String? = null,
    val live: ChinaWeatherLive? = null,
    val forecasts: List<ChinaWeatherForecast> = emptyList(),
)

data class ChinaPackingTemplate(
    val id: String,
    val name: String,
    val category: String = "",
    val items: List<String> = emptyList(),
)

data class ChinaNextTripSummary(
    val tripId: String,
    val title: String,
    val destination: String? = null,
    val startDate: String? = null,
    val endDate: String? = null,
    val status: String = "upcoming",
    val daysOffset: Int = 0,
    val checklistDone: Int = 0,
    val checklistTotal: Int = 0,
)

data class ChinaUpcomingScheduleItem(
    val type: String,
    val id: String,
    val tripId: String,
    val title: String,
    val date: String? = null,
    val startAt: String? = null,
    val endAt: String? = null,
    val location: String? = null,
)

data class ChinaBudgetSummary(
    val tripId: String,
    val currency: String = "CNY",
    val totalBudgetCents: Long = 0L,
    val totalSpentCents: Long = 0L,
    val remainingCents: Long = 0L,
    val isOverBudget: Boolean = false,
)

data class ChinaFootprintSummary(
    val visitedProvinces: Int = 0,
    val visitedCities: Int = 0,
    val visitedLocations: Int = 0,
)

data class ChinaHomeDashboard(
    val nextTrip: ChinaNextTripSummary? = null,
    val upcomingSchedule: List<ChinaUpcomingScheduleItem> = emptyList(),
    val budgetSummary: ChinaBudgetSummary? = null,
    val footprintSummary: ChinaFootprintSummary? = null,
    val generatedAt: String? = null,
)

enum class ChinaTripExtKind(val pathSegment: String) {
    TRANSPORTATION("transportation"),
    LODGING("lodging"),
    LOCATION("location"),
}

sealed interface ChinaTripExtData {
    data class Transportation(
        val transportMode: String? = null,
        val terminalOrWaitingArea: String? = null,
        val gate: String? = null,
        val seat: String? = null,
        val boardingTime: String? = null,
        val highwayOrDistanceNote: String? = null,
        val bookingNote: String? = null,
    ) : ChinaTripExtData

    data class Lodging(
        val roomType: String? = null,
        val phone: String? = null,
        val nearbyTransit: String? = null,
        val bookingChannelNote: String? = null,
    ) : ChinaTripExtData

    data class Location(
        val reservationRequired: Boolean? = null,
        val reservationPlatform: String? = null,
        val reservationTime: String? = null,
        val openingHours: String? = null,
        val ticketPriceNote: String? = null,
    ) : ChinaTripExtData

    /** 兜底透传（字段值均以字符串/布尔/空表示，不含证件号等敏感字段）。 */
    data class Raw(val fields: Map<String, String?>) : ChinaTripExtData
}

data class ChinaTripExt(
    val id: String,
    val kind: ChinaTripExtKind,
    val data: ChinaTripExtData,
)
