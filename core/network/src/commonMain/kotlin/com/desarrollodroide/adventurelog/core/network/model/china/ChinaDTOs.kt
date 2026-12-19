package com.desarrollodroide.adventurelog.core.network.model.china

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
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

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
)

@Serializable
data class ChinaHomeDashboardDTO(
    @SerialName("next_trip") val nextTrip: ChinaNextTripSummaryDTO? = null,
    @SerialName("upcoming_schedule") val upcomingSchedule: List<ChinaUpcomingScheduleItemDTO> = emptyList(),
    @SerialName("budget_summary") val budgetSummary: ChinaBudgetSummaryDTO? = null,
    @SerialName("footprint_summary") val footprintSummary: ChinaFootprintSummaryDTO? = null,
    @SerialName("generated_at") val generatedAt: String? = null,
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
    footprintSummary = footprintSummary?.let {
        ChinaFootprintSummary(
            visitedProvinces = it.visitedProvinces,
            visitedCities = it.visitedCities,
            visitedLocations = it.visitedLocations,
        )
    },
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

fun ChinaTripExtData.toJsonObject(): JsonObject = buildJsonObject {
    when (this@toJsonObject) {
        is ChinaTripExtData.Transportation -> {
            transportMode?.let { put("transport_mode", it) }
            terminalOrWaitingArea?.let { put("terminal_or_waiting_area", it) }
            gate?.let { put("gate", it) }
            seat?.let { put("seat", it) }
            boardingTime?.let { put("boarding_time", it) }
            highwayOrDistanceNote?.let { put("highway_or_distance_note", it) }
            bookingNote?.let { put("booking_note", it) }
        }
        is ChinaTripExtData.Lodging -> {
            roomType?.let { put("room_type", it) }
            phone?.let { put("phone", it) }
            nearbyTransit?.let { put("nearby_transit", it) }
            bookingChannelNote?.let { put("booking_channel_note", it) }
        }
        is ChinaTripExtData.Location -> {
            reservationRequired?.let { put("reservation_required", it) }
            reservationPlatform?.let { put("reservation_platform", it) }
            reservationTime?.let { put("reservation_time", it) }
            openingHours?.let { put("opening_hours", it) }
            ticketPriceNote?.let { put("ticket_price_note", it) }
        }
        is ChinaTripExtData.Raw -> {
            fields.forEach { (key, value) ->
                if (value == null) put(key, JsonNull) else put(key, value)
            }
        }
    }
}
