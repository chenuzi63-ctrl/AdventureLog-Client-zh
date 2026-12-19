package com.adventurelog.china.contract

import kotlinx.serialization.Serializable

// ── 第 1 批（F2 行程条目中国化 / F5 目的地天气 / F6 首页下一趟行程） ──

@Serializable
enum class ChinaTransportMode(val label: String) {
    HIGH_SPEED_RAIL("高铁"),
    TRAIN("火车"),
    FLIGHT("飞机"),
    METRO("地铁"),
    BUS("公交"),
    SELF_DRIVE("自驾"),
    WALK("步行"),
    OTHER("其他"),
}

@Serializable
data class BoardingCardUiModel(
    val id: String,
    val mode: ChinaTransportMode,
    val code: String,
    val fromName: String,
    val toName: String,
    val departureTimeText: String,
    val arrivalTimeText: String,
    val dateText: String,
    val waitingArea: String? = null,
    val gate: String? = null,
    val seat: String? = null,
    val note: String? = null,
)

@Serializable
data class WeatherForecastItem(
    val date: String,
    val week: String,
    val dayWeather: String,
    val highC: Int,
    val lowC: Int,
)

@Serializable
data class WeatherCardUiModel(
    val city: String,
    val currentTempC: Int,
    val currentWeather: String,
    val humidityPct: Int? = null,
    val updatedText: String,
    val forecasts: List<WeatherForecastItem> = emptyList(),
    val outOfRangeTip: String? = null,
)

@Serializable
data class NextTripCardUiModel(
    val tripId: String,
    val title: String,
    val destination: String,
    val dateRangeText: String,
    val statusBadge: String,
    val checklistDone: Int = 0,
    val checklistTotal: Int = 0,
    val weatherSummary: String? = null,
)

// ── 第 2 批（F5 行前清单模板 / F6 & F3 中国足迹总览 / F4 行程预算总览） ──

@Serializable
data class PackingTemplateUiModel(
    val id: String,
    val name: String,
    val category: String = "",
    val items: List<String> = emptyList(),
)

@Serializable
data class FootprintSummaryUiModel(
    val provincesCount: Int = 0,
    val provincesTotal: Int = 34,
    val citiesCount: Int = 0,
    val districtsCount: Int = 0,
    val scenic5ACount: Int = 0,
)

@Serializable
data class BudgetCategorySlice(
    val categoryLabel: String,
    val spentCents: Long,
    val colorHex: Long,
)

@Serializable
data class TripBudgetSummaryUiModel(
    val totalBudgetCents: Long = 0L,
    val totalSpentCents: Long = 0L,
    val slices: List<BudgetCategorySlice> = emptyList(),
)

// ── 第 3 批（F1 国内 POI 搜索结果 / F4 行程费用明细 / F3 5A & 4A 景区打卡） ──

@Serializable
data class ChinaPoiSearchItemUiModel(
    val id: String,
    val name: String,
    val address: String,
    val categoryLabel: String,
    val providerLabel: String = "高德",
    val distanceText: String? = null,
)

@Serializable
data class TripExpenseItemUiModel(
    val id: String,
    val title: String,
    val categoryLabel: String,
    val categoryColorHex: Long,
    val amountCents: Long,
    val dateText: String,
    val note: String? = null,
)

@Serializable
data class ScenicSpotItemUiModel(
    val id: String,
    val name: String,
    val levelLabel: String,
    val regionText: String,
    val checkedIn: Boolean = false,
    val checkInDateText: String? = null,
)

// ── 第 4 批（F2 住宿 / 景区预约扩展详情 / F3 高铁线路 & 国道打卡 / F3 年度足迹分享长图） ──

@Serializable
data class LodgingScenicExtUiModel(
    val title: String,
    val isLodging: Boolean,
    val roomTypeOrHours: String? = null,
    val phoneOrPlatform: String? = null,
    val nearbyOrTicketNote: String? = null,
    val reservationRequired: Boolean = false,
    val reservationTimeText: String? = null,
    val extraNote: String? = null,
)

@Serializable
data class TransportLineItemUiModel(
    val code: String,
    val name: String,
    val isHighSpeedRail: Boolean,
    val subtitle: String,
    val checkedIn: Boolean = false,
    val checkInDateText: String? = null,
)

@Serializable
data class AnnualFootprintPosterUiModel(
    val year: Int,
    val newProvincesCount: Int = 0,
    val newCitiesCount: Int = 0,
    val newScenicCount: Int = 0,
    val newLinesCount: Int = 0,
    val travelDays: Int = 0,
    val topProvinces: List<String> = emptyList(),
)
