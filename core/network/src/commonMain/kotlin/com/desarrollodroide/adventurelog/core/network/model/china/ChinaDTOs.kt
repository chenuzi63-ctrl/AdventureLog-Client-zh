package com.desarrollodroide.adventurelog.core.network.model.china

import com.desarrollodroide.adventurelog.core.model.AnnualFootprintReport
import com.desarrollodroide.adventurelog.core.model.ChinaBudgetSummary
import com.desarrollodroide.adventurelog.core.model.ChinaFootprintSummary
import com.desarrollodroide.adventurelog.core.model.ChinaHomeDashboard
import com.desarrollodroide.adventurelog.core.model.ChinaNextTripSummary
import com.desarrollodroide.adventurelog.core.model.ChinaPackingTemplate
import com.desarrollodroide.adventurelog.core.model.ChinaPoiItem
import com.desarrollodroide.adventurelog.core.model.ChinaPoiSearchResult
import com.desarrollodroide.adventurelog.core.model.ChinaReverseGeocodeResult
import com.desarrollodroide.adventurelog.core.model.ChinaTripExt
import com.desarrollodroide.adventurelog.core.model.ChinaTripExtData
import com.desarrollodroide.adventurelog.core.model.ChinaTripExtKind
import com.desarrollodroide.adventurelog.core.model.ChinaUpcomingScheduleItem
import com.desarrollodroide.adventurelog.core.model.ChinaWeather
import com.desarrollodroide.adventurelog.core.model.ChinaWeatherForecast
import com.desarrollodroide.adventurelog.core.model.ChinaWeatherLive
import com.desarrollodroide.adventurelog.core.model.FootprintCheckInRecord
import com.desarrollodroide.adventurelog.core.model.FootprintCheckInRequest
import com.desarrollodroide.adventurelog.core.model.FootprintSummary
import com.desarrollodroide.adventurelog.core.model.FootprintTopProvince
import com.desarrollodroide.adventurelog.core.model.ScenicSpotRecord
import com.desarrollodroide.adventurelog.core.model.TransportLineRecord
import com.desarrollodroide.adventurelog.core.model.TripBudgetCategoryStat
import com.desarrollodroide.adventurelog.core.model.TripBudgetSummary
import com.desarrollodroide.adventurelog.core.model.TripBudgetUpdateRequest
import com.desarrollodroide.adventurelog.core.model.TripExpense
import com.desarrollodroide.adventurelog.core.model.TripExpenseCreateRequest
import com.desarrollodroide.adventurelog.core.model.TripExpenseUpdateRequest
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject

@Serializable
data class ChinaPoiItemDTO(
    val id: String = "",
    val name: String = "",
    @SerialName("display_name") val displayName: String? = null,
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

@Serializable
data class ChinaPoiSearchResponseDTO(
    val provider: String = "amap",
    val degraded: Boolean = false,
    val message: String? = null,
    val results: List<ChinaPoiItemDTO> = emptyList(),
)

@Serializable
data class ChinaReverseGeocodeResponseDTO(
    val provider: String = "amap",
    val degraded: Boolean = false,
    val message: String? = null,
    @SerialName("display_name") val displayName: String? = null,
    val province: String? = null,
    val city: String? = null,
    val district: String? = null,
    val street: String? = null,
    val adcode: String? = null,
    val lat: Double,
    val lon: Double,
)

@Serializable
data class ChinaWeatherLiveDTO(
    val weather: String? = null,
    @SerialName("temperature_c") val temperatureC: Int? = null,
    @SerialName("wind_direction") val windDirection: String? = null,
    @SerialName("wind_power") val windPower: String? = null,
    @SerialName("humidity_pct") val humidityPct: Int? = null,
)

@Serializable
data class ChinaWeatherForecastDTO(
    val date: String? = null,
    val week: String? = null,
    @SerialName("day_weather") val dayWeather: String? = null,
    @SerialName("night_weather") val nightWeather: String? = null,
    @SerialName("high_c") val highC: Int? = null,
    @SerialName("low_c") val lowC: Int? = null,
    @SerialName("day_wind") val dayWind: String? = null,
)

@Serializable
data class ChinaWeatherResponseDTO(
    val provider: String = "amap",
    @SerialName("resolved_adcode") val resolvedAdcode: String? = null,
    val city: String = "",
    @SerialName("fallback_used") val fallbackUsed: Boolean = false,
    @SerialName("updated_at") val updatedAt: String? = null,
    val live: ChinaWeatherLiveDTO? = null,
    val forecasts: List<ChinaWeatherForecastDTO> = emptyList(),
)

@Serializable
data class ChinaPackingTemplateDTO(
    val id: String,
    val name: String,
    val category: String = "",
    val items: List<String> = emptyList(),
)

@Serializable
data class ChinaPackingTemplatesResponseDTO(
    val templates: List<ChinaPackingTemplateDTO> = emptyList(),
)

@Serializable
data class ChinaNextTripSummaryDTO(
    @SerialName("trip_id") val tripId: String,
    val title: String,
    val destination: String? = null,
    @SerialName("start_date") val startDate: String? = null,
    @SerialName("end_date") val endDate: String? = null,
    val status: String = "upcoming",
    @SerialName("days_offset") val daysOffset: Int = 0,
    @SerialName("checklist_done") val checklistDone: Int = 0,
    @SerialName("checklist_total") val checklistTotal: Int = 0,
)

@Serializable
data class ChinaUpcomingScheduleItemDTO(
    val type: String,
    val id: String,
    @SerialName("trip_id") val tripId: String,
    val title: String,
    val date: String? = null,
    @SerialName("start_at") val startAt: String? = null,
    @SerialName("end_at") val endAt: String? = null,
    val location: String? = null,
)

@Serializable
data class ChinaBudgetSummaryDTO(
    @SerialName("trip_id") val tripId: String,
    val currency: String = "CNY",
    @SerialName("total_budget_cents") val totalBudgetCents: Long = 0L,
    @SerialName("total_spent_cents") val totalSpentCents: Long = 0L,
    @SerialName("remaining_cents") val remainingCents: Long = 0L,
    @SerialName("is_over_budget") val isOverBudget: Boolean = false,
)

@Serializable
data class ChinaFootprintSummaryDTO(
    @SerialName("visited_provinces") val visitedProvinces: Int = 0,
    @SerialName("visited_cities") val visitedCities: Int = 0,
    @SerialName("visited_locations") val visitedLocations: Int = 0,
    @SerialName("districts_count") val districtsCount: Int = 0,
    // 兼容首页聚合接口不同版本的地点总数命名；visited_locations 仅是已访问数。
    @SerialName("total_locations") val totalLocations: Int? = null,
    @SerialName("location_count") val locationCount: Int? = null,
    @SerialName("locations_count") val locationsCount: Int? = null,
)

@Serializable
data class ChinaHomeDashboardDTO(
    @SerialName("next_trip") val nextTrip: ChinaNextTripSummaryDTO? = null,
    @SerialName("upcoming_schedule") val upcomingSchedule: List<ChinaUpcomingScheduleItemDTO> = emptyList(),
    @SerialName("budget_summary") val budgetSummary: ChinaBudgetSummaryDTO? = null,
    @SerialName("footprint_summary") val footprintSummary: FootprintSummaryDTO? = null,
    @SerialName("generated_at") val generatedAt: String? = null,
)

@Serializable
data class CollectionTripExtensionsDTO(
    val transportation: Map<String, ChinaTripExtResponseDTO> = emptyMap(),
    val lodging: Map<String, ChinaTripExtResponseDTO> = emptyMap(),
    val location: Map<String, ChinaTripExtResponseDTO> = emptyMap(),
)

@Serializable
data class ChinaTripExtResponseDTO(
    val id: String,
    @SerialName("china_ext") val chinaExt: JsonObject = JsonObject(emptyMap()),
)

fun ChinaPoiItemDTO.toDomain(): ChinaPoiItem = ChinaPoiItem(
    id = id,
    name = name,
    displayName = displayName?.takeIf { it.isNotBlank() } ?: name,
    lat = lat,
    lon = lon,
    adcode = adcode,
    province = province,
    city = city,
    district = district,
    category = category,
    types = types,
    provider = provider,
)

fun ChinaPoiSearchResponseDTO.toDomain(): ChinaPoiSearchResult = ChinaPoiSearchResult(
    provider = provider,
    degraded = degraded,
    message = message,
    results = results.map { it.toDomain() },
)

fun ChinaReverseGeocodeResponseDTO.toDomain(): ChinaReverseGeocodeResult = ChinaReverseGeocodeResult(
    provider = provider,
    degraded = degraded,
    message = message,
    displayName = displayName,
    province = province,
    city = city,
    district = district,
    street = street,
    adcode = adcode,
    lat = lat,
    lon = lon,
)

fun ChinaWeatherResponseDTO.toDomain(): ChinaWeather = ChinaWeather(
    provider = provider,
    resolvedAdcode = resolvedAdcode,
    city = city,
    fallbackUsed = fallbackUsed,
    updatedAt = updatedAt,
    live = live?.let {
        ChinaWeatherLive(
            weather = it.weather,
            temperatureC = it.temperatureC,
            windDirection = it.windDirection,
            windPower = it.windPower,
            humidityPct = it.humidityPct,
        )
    },
    forecasts = forecasts.map {
        ChinaWeatherForecast(
            date = it.date,
            week = it.week,
            dayWeather = it.dayWeather,
            nightWeather = it.nightWeather,
            highC = it.highC,
            lowC = it.lowC,
            dayWind = it.dayWind,
        )
    },
)

fun ChinaPackingTemplateDTO.toDomain(): ChinaPackingTemplate = ChinaPackingTemplate(
    id = id,
    name = name,
    category = category,
    items = items,
)

fun ChinaFootprintSummaryDTO.toDomain(): ChinaFootprintSummary = ChinaFootprintSummary(
    visitedProvinces = visitedProvinces,
    visitedCities = visitedCities,
    visitedLocations = visitedLocations,
    totalLocations = totalLocations ?: locationCount ?: locationsCount,
    districtsCount = districtsCount,
)

fun FootprintSummaryDTO.toHomeFootprintSummary(): ChinaFootprintSummary = ChinaFootprintSummary(
    visitedProvinces = provincesCount,
    visitedCities = citiesCount,
    visitedLocations = 0,
    totalLocations = null,
    districtsCount = districtsCount,
    provincesTotal = provincesTotal,
    scenic5aCount = scenic5aCount,
    scenic4aCount = scenic4aCount,
    railLinesCount = railLinesCount,
    nationalRoadsCount = nationalRoadsCount,
    provinceAdcodes = provinceAdcodes,
)

fun ChinaHomeDashboardDTO.toDomain(): ChinaHomeDashboard = ChinaHomeDashboard(
    nextTrip = nextTrip?.let {
        ChinaNextTripSummary(
            tripId = it.tripId,
            title = it.title,
            destination = it.destination,
            startDate = it.startDate,
            endDate = it.endDate,
            status = it.status,
            daysOffset = it.daysOffset,
            checklistDone = it.checklistDone,
            checklistTotal = it.checklistTotal,
        )
    },
    upcomingSchedule = upcomingSchedule.map {
        ChinaUpcomingScheduleItem(
            type = it.type,
            id = it.id,
            tripId = it.tripId,
            title = it.title,
            date = it.date,
            startAt = it.startAt,
            endAt = it.endAt,
            location = it.location,
        )
    },
    budgetSummary = budgetSummary?.let {
        ChinaBudgetSummary(
            tripId = it.tripId,
            currency = it.currency,
            totalBudgetCents = it.totalBudgetCents,
            totalSpentCents = it.totalSpentCents,
            remainingCents = it.remainingCents,
            isOverBudget = it.isOverBudget,
        )
    },
    footprintSummary = footprintSummary?.toHomeFootprintSummary(),
    generatedAt = generatedAt,
)

private fun JsonObject.stringOrNull(key: String): String? =
    this[key]?.takeUnless { it is JsonNull }?.jsonPrimitive?.contentOrNull

private fun JsonObject.booleanOrNull(key: String): Boolean? =
    this[key]?.takeUnless { it is JsonNull }?.jsonPrimitive?.booleanOrNull

fun ChinaTripExtResponseDTO.toDomain(kind: ChinaTripExtKind): ChinaTripExt {
    val ext = chinaExt
    val data: ChinaTripExtData = when (kind) {
        ChinaTripExtKind.TRANSPORTATION -> ChinaTripExtData.Transportation(
            transportMode = ext.stringOrNull("transport_mode"),
            terminalOrWaitingArea = ext.stringOrNull("terminal_or_waiting_area"),
            gate = ext.stringOrNull("gate"),
            seat = ext.stringOrNull("seat"),
            boardingTime = ext.stringOrNull("boarding_time"),
            highwayOrDistanceNote = ext.stringOrNull("highway_or_distance_note"),
            bookingNote = ext.stringOrNull("booking_note"),
        )
        ChinaTripExtKind.LODGING -> ChinaTripExtData.Lodging(
            roomType = ext.stringOrNull("room_type"),
            phone = ext.stringOrNull("phone"),
            nearbyTransit = ext.stringOrNull("nearby_transit"),
            bookingChannelNote = ext.stringOrNull("booking_channel_note"),
        )
        ChinaTripExtKind.LOCATION -> ChinaTripExtData.Location(
            reservationRequired = ext.booleanOrNull("reservation_required"),
            reservationPlatform = ext.stringOrNull("reservation_platform"),
            reservationTime = ext.stringOrNull("reservation_time"),
            openingHours = ext.stringOrNull("opening_hours"),
            ticketPriceNote = ext.stringOrNull("ticket_price_note"),
        )
    }
    return ChinaTripExt(id = id, kind = kind, data = data)
}

fun ChinaTripExtData.toJsonObject(includeNulls: Boolean = false): JsonObject = buildJsonObject {
    fun putNullable(key: String, value: String?) {
        if (includeNulls || value != null) put(key, value)
    }
    fun putNullable(key: String, value: Boolean?) {
        if (includeNulls || value != null) put(key, value)
    }
    when (this@toJsonObject) {
        is ChinaTripExtData.Transportation -> {
            putNullable("transport_mode", transportMode)
            putNullable("terminal_or_waiting_area", terminalOrWaitingArea)
            putNullable("gate", gate)
            putNullable("seat", seat)
            putNullable("boarding_time", boardingTime)
            putNullable("highway_or_distance_note", highwayOrDistanceNote)
            putNullable("booking_note", bookingNote)
        }
        is ChinaTripExtData.Lodging -> {
            putNullable("room_type", roomType)
            putNullable("phone", phone)
            putNullable("nearby_transit", nearbyTransit)
            putNullable("booking_channel_note", bookingChannelNote)
        }
        is ChinaTripExtData.Location -> {
            putNullable("reservation_required", reservationRequired)
            putNullable("reservation_platform", reservationPlatform)
            putNullable("reservation_time", reservationTime)
            putNullable("opening_hours", openingHours)
            putNullable("ticket_price_note", ticketPriceNote)
        }
        is ChinaTripExtData.Raw -> {
            fields.forEach { (key, value) ->
                if (includeNulls || value != null) put(key, value)
            }
        }
    }
}

// ── F4 旅行预算 DTO ──

@Serializable
data class TripBudgetCategoryStatDTO(
    val category: String = "other",
    @SerialName("total_spent_cents") val totalSpentCents: Long = 0L,
    @SerialName("limit_cents") val limitCents: Long? = null,
    @SerialName("remaining_cents") val remainingCents: Long? = null,
    @SerialName("is_over_limit") val isOverLimit: Boolean = false,
)

@Serializable
data class TripBudgetSummaryDTO(
    @SerialName("trip_id") val tripId: String = "",
    val currency: String = "CNY",
    @SerialName("total_budget_cents") val totalBudgetCents: Long = 0L,
    @SerialName("total_spent_cents") val totalSpentCents: Long = 0L,
    @SerialName("remaining_cents") val remainingCents: Long = 0L,
    @SerialName("is_over_budget") val isOverBudget: Boolean = false,
    @SerialName("by_category") val byCategory: List<TripBudgetCategoryStatDTO> = emptyList(),
    @SerialName("category_limits_json") val categoryLimitsJson: Map<String, Long> = emptyMap(),
    val note: String = "",
    @SerialName("updated_at") val updatedAt: String? = null,
)

@Serializable
data class TripExpenseDTO(
    val id: Long = 0L,
    @SerialName("trip_id") val tripId: String = "",
    val title: String = "",
    @SerialName("amount_cents") val amountCents: Long = 0L,
    val category: String = "other",
    @SerialName("spent_date") val spentDate: String = "",
    val note: String = "",
    @SerialName("location_id") val locationId: String? = null,
)

@Serializable
data class TripExpenseListResponseDTO(
    @SerialName("trip_id") val tripId: String = "",
    val count: Int = 0,
    val results: List<TripExpenseDTO> = emptyList(),
)

@Serializable
data class TripBudgetUpdateRequestDTO(
    @SerialName("total_budget_cents") val totalBudgetCents: Long? = null,
    @SerialName("category_limits_json") val categoryLimitsJson: Map<String, Long>? = null,
    val note: String? = null,
)

@Serializable
data class TripExpenseCreateRequestDTO(
    val title: String,
    @SerialName("amount_cents") val amountCents: Long,
    val category: String,
    @SerialName("spent_date") val spentDate: String,
    val note: String? = null,
    @SerialName("location_id") val locationId: String? = null,
)

@Serializable
data class TripExpenseUpdateRequestDTO(
    val title: String? = null,
    @SerialName("amount_cents") val amountCents: Long? = null,
    val category: String? = null,
    @SerialName("spent_date") val spentDate: String? = null,
    val note: String? = null,
    @SerialName("location_id") val locationId: String? = null,
    @Transient val clearLocation: Boolean = false,
)

// ── F3 中国式足迹 DTO ──

@Serializable
data class FootprintSummaryDTO(
    @SerialName("provinces_count") val provincesCount: Int = 0,
    @SerialName("provinces_total") val provincesTotal: Int = 34,
    @SerialName("cities_count") val citiesCount: Int = 0,
    @SerialName("districts_count") val districtsCount: Int = 0,
    @SerialName("scenic_5a_count") val scenic5aCount: Int = 0,
    @SerialName("scenic_4a_count") val scenic4aCount: Int = 0,
    @SerialName("rail_lines_count") val railLinesCount: Int = 0,
    @SerialName("national_roads_count") val nationalRoadsCount: Int = 0,
    @SerialName("province_adcodes") val provinceAdcodes: List<String> = emptyList(),
)

@Serializable
data class ScenicSpotRecordDTO(
    val code: String = "",
    val name: String = "",
    val level: String = "",
    @SerialName("province_adcode") val provinceAdcode: String = "",
    @SerialName("city_adcode") val cityAdcode: String? = null,
    @SerialName("region_text") val regionText: String = "",
    val longitude: Double? = null,
    val latitude: Double? = null,
    @SerialName("checked_in") val checkedIn: Boolean = false,
    @SerialName("visit_count") val visitCount: Int = 0,
    @SerialName("last_visited_date") val lastVisitedDate: String? = null,
    @SerialName("check_in_id") val checkInId: Long? = null,
)

@Serializable
data class ScenicSpotListResponseDTO(
    val count: Int = 0,
    val results: List<ScenicSpotRecordDTO> = emptyList(),
)

@Serializable
data class TransportLineRecordDTO(
    val code: String = "",
    val name: String = "",
    val kind: String = "",
    @SerialName("start_city") val startCity: String? = null,
    @SerialName("end_city") val endCity: String? = null,
    @SerialName("region_hint") val regionHint: String? = null,
    @SerialName("checked_in") val checkedIn: Boolean = false,
    @SerialName("visit_count") val visitCount: Int = 0,
    @SerialName("last_visited_date") val lastVisitedDate: String? = null,
    @SerialName("check_in_id") val checkInId: Long? = null,
)

@Serializable
data class TransportLineListResponseDTO(
    val kind: String = "",
    val count: Int = 0,
    val results: List<TransportLineRecordDTO> = emptyList(),
)

@Serializable
data class FootprintTopProvinceDTO(
    val adcode: String = "",
    val name: String = "",
    @SerialName("visit_days") val visitDays: Int = 0,
    @SerialName("visit_count") val visitCount: Int = 0,
)

@Serializable
data class AnnualFootprintReportDTO(
    val year: Int = 0,
    @SerialName("new_provinces_count") val newProvincesCount: Int = 0,
    @SerialName("new_cities_count") val newCitiesCount: Int = 0,
    @SerialName("new_districts_count") val newDistrictsCount: Int = 0,
    @SerialName("new_scenic_count") val newScenicCount: Int = 0,
    @SerialName("new_rail_lines_count") val newRailLinesCount: Int = 0,
    @SerialName("new_national_roads_count") val newNationalRoadsCount: Int = 0,
    @SerialName("top_provinces") val topProvinces: List<FootprintTopProvinceDTO> = emptyList(),
    @SerialName("travel_days") val travelDays: Int = 0,
)

@Serializable
data class FootprintCheckInRequestDTO(
    val kind: String,
    @SerialName("target_code") val targetCode: String,
    @SerialName("visited_date") val visitedDate: String? = null,
    val note: String? = null,
    @SerialName("location_id") val locationId: String? = null,
)

@Serializable
data class FootprintCheckInDTO(
    val id: Long = 0L,
    val kind: String = "",
    @SerialName("target_code") val targetCode: String = "",
    val source: String = "manual",
    @SerialName("visited_date") val visitedDate: String = "",
    @SerialName("location_id") val locationId: String? = null,
    val note: String = "",
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
)

fun TripBudgetUpdateRequest.toDto(): TripBudgetUpdateRequestDTO = TripBudgetUpdateRequestDTO(
    totalBudgetCents = totalBudgetCents,
    categoryLimitsJson = categoryLimitsJson,
    note = note,
)

fun TripExpenseCreateRequest.toDto(): TripExpenseCreateRequestDTO = TripExpenseCreateRequestDTO(
    title = title,
    amountCents = amountCents,
    category = category,
    spentDate = spentDate,
    note = note,
    locationId = locationId,
)

fun TripExpenseUpdateRequest.toDto(): TripExpenseUpdateRequestDTO = TripExpenseUpdateRequestDTO(
    title = title,
    amountCents = amountCents,
    category = category,
    spentDate = spentDate,
    note = note,
    locationId = locationId,
    clearLocation = clearLocation,
)

fun FootprintCheckInRequest.toDto(): FootprintCheckInRequestDTO = FootprintCheckInRequestDTO(
    kind = kind,
    targetCode = targetCode,
    visitedDate = visitedDate,
    note = note,
    locationId = locationId,
)

fun TripBudgetUpdateRequestDTO.toJsonObject(): JsonObject = buildJsonObject {
    totalBudgetCents?.let { put("total_budget_cents", it) }
    categoryLimitsJson?.let { limits ->
        putJsonObject("category_limits_json") {
            limits.forEach { (category, limit) -> put(category, limit) }
        }
    }
    note?.let { put("note", it) }
}

fun TripExpenseCreateRequestDTO.toJsonObject(): JsonObject = buildJsonObject {
    put("title", title)
    put("amount_cents", amountCents)
    put("category", category)
    put("spent_date", spentDate)
    note?.let { put("note", it) }
    locationId?.let { put("location_id", it) }
}

fun TripExpenseUpdateRequestDTO.toJsonObject(): JsonObject = buildJsonObject {
    title?.let { put("title", it) }
    amountCents?.let { put("amount_cents", it) }
    category?.let { put("category", it) }
    spentDate?.let { put("spent_date", it) }
    note?.let { put("note", it) }
    when {
        clearLocation -> put("location_id", JsonNull)
        locationId != null -> put("location_id", locationId)
    }
}

fun FootprintCheckInRequestDTO.toJsonObject(): JsonObject = buildJsonObject {
    put("kind", kind)
    put("target_code", targetCode)
    visitedDate?.let { put("visited_date", it) }
    note?.let { put("note", it) }
    locationId?.let { put("location_id", it) }
}

fun TripBudgetCategoryStatDTO.toDomain(): TripBudgetCategoryStat = TripBudgetCategoryStat(
    category = category,
    spentCents = totalSpentCents,
    limitCents = limitCents,
    remainingCents = remainingCents,
    isOverLimit = isOverLimit,
)

fun TripBudgetSummaryDTO.toDomain(): TripBudgetSummary = TripBudgetSummary(
    totalBudgetCents = totalBudgetCents,
    totalSpentCents = totalSpentCents,
    remainingCents = remainingCents,
    isOverBudget = isOverBudget,
    byCategory = byCategory.map { it.toDomain() },
    categoryLimitsJson = categoryLimitsJson,
    note = note,
    updatedAt = updatedAt,
)

fun TripExpenseDTO.toDomain(): TripExpense = TripExpense(
    id = id.toString(),
    title = title,
    amountCents = amountCents,
    category = category,
    spentDate = spentDate,
    note = note,
    locationId = locationId,
)

fun TripExpenseListResponseDTO.toDomain(): List<TripExpense> = results.map { it.toDomain() }

fun FootprintSummaryDTO.toDomain(): FootprintSummary = FootprintSummary(
    provincesCount = provincesCount,
    provincesTotal = provincesTotal,
    citiesCount = citiesCount,
    districtsCount = districtsCount,
    scenic5aCount = scenic5aCount,
    scenic4aCount = scenic4aCount,
    railLinesCount = railLinesCount,
    nationalRoadsCount = nationalRoadsCount,
    litProvinceAdcodes = provinceAdcodes,
)

fun ScenicSpotRecordDTO.toDomain(): ScenicSpotRecord = ScenicSpotRecord(
    id = code,
    name = name,
    level = level,
    provinceAdcode = provinceAdcode,
    cityAdcode = cityAdcode,
    regionText = regionText,
    checkedIn = checkedIn,
    checkInId = checkInId?.toString(),
    checkInDate = lastVisitedDate,
)

fun ScenicSpotListResponseDTO.toDomain(): List<ScenicSpotRecord> = results.map { it.toDomain() }

fun TransportLineRecordDTO.toDomain(): TransportLineRecord = TransportLineRecord(
    code = code,
    name = name,
    kind = kind,
    startCity = startCity,
    endCity = endCity,
    regionHint = regionHint,
    checkedIn = checkedIn,
    checkInId = checkInId?.toString(),
    checkInDate = lastVisitedDate,
)

fun TransportLineListResponseDTO.toDomain(): List<TransportLineRecord> = results.map { it.toDomain() }

fun FootprintTopProvinceDTO.toDomain(): FootprintTopProvince = FootprintTopProvince(
    adcode = adcode,
    name = name,
    visitDays = visitDays,
    visitCount = visitCount,
)

fun AnnualFootprintReportDTO.toDomain(): AnnualFootprintReport = AnnualFootprintReport(
    year = year,
    newProvincesCount = newProvincesCount,
    newCitiesCount = newCitiesCount,
    newDistrictsCount = newDistrictsCount,
    newScenicCount = newScenicCount,
    newLinesCount = newRailLinesCount + newNationalRoadsCount,
    travelDays = travelDays,
    topProvinces = topProvinces.map { it.toDomain() },
)

fun FootprintCheckInDTO.toDomain(): FootprintCheckInRecord = FootprintCheckInRecord(
    id = id.toString(),
    kind = kind,
    targetCode = targetCode,
    visitedDate = visitedDate,
    source = source,
    locationId = locationId,
    note = note,
    createdAt = createdAt,
    updatedAt = updatedAt,
)
