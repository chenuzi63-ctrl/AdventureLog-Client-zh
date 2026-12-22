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
    /** 用户实际地点总数；聚合接口未提供且全量地点尚未加载时必须保持未知。 */
    val totalLocations: Int? = null,
    val districtsCount: Int = 0,
    val provincesTotal: Int = 34,
    val scenic5aCount: Int = 0,
    val scenic4aCount: Int = 0,
    val railLinesCount: Int = 0,
    val nationalRoadsCount: Int = 0,
    val provinceAdcodes: List<String> = emptyList(),
)

/** 仅接受有限且位于地球有效范围内的经纬度，供天气逆地理兜底共用。 */
fun Location.weatherCoordinatesOrNull(): Pair<Double, Double>? {
    val lat = latitude?.trim()?.toDoubleOrNull()?.takeIf { it.isFinite() && it in -90.0..90.0 }
        ?: return null
    val lon = longitude?.trim()?.toDoubleOrNull()?.takeIf { it.isFinite() && it in -180.0..180.0 }
        ?: return null
    return lat to lon
}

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

/**
 * F2 国内 8 种交通方式枚举（与服务端 `transport_mode` 及 UI 契约 `ChinaTransportMode` 一一对齐）。
 *
 * 按所选交通方式提供渐进式展开字段定义与地道中文标签。
 */
enum class ChinaTransportModeOption(
    val wireValue: String,
    val label: String,
    val officialType: String,
    val showsCode: Boolean,
    val codeLabel: String,
    val showsWaitingArea: Boolean,
    val waitingAreaLabel: String,
    val showsGate: Boolean,
    val gateLabel: String,
    val showsSeat: Boolean,
    val seatLabel: String,
    val showsBoardingTime: Boolean,
    val boardingTimeLabel: String,
    val showsHighwayDistanceNote: Boolean,
    val highwayNoteLabel: String,
    val bookingNoteLabel: String,
) {
    HIGH_SPEED_RAIL(
        wireValue = "high_speed_rail",
        label = "高铁",
        officialType = "train",
        showsCode = true,
        codeLabel = "车次（如 G79 / C2001）",
        showsWaitingArea = true,
        waitingAreaLabel = "候车区 / 站台（如 二楼候车厅）",
        showsGate = true,
        gateLabel = "检票口（如 12A）",
        showsSeat = true,
        seatLabel = "车厢 / 座位号（如 05车 12F）",
        showsBoardingTime = true,
        boardingTimeLabel = "检票时间（24 小时制）",
        showsHighwayDistanceNote = false,
        highwayNoteLabel = "",
        bookingNoteLabel = "购票 / 进站备注（请勿填写证件号）",
    ),
    TRAIN(
        wireValue = "train",
        label = "火车",
        officialType = "train",
        showsCode = true,
        codeLabel = "车次（如 Z21 / D3101）",
        showsWaitingArea = true,
        waitingAreaLabel = "候车室 / 站台",
        showsGate = true,
        gateLabel = "检票口",
        showsSeat = true,
        seatLabel = "车厢 / 铺位或座位号",
        showsBoardingTime = true,
        boardingTimeLabel = "检票时间（24 小时制）",
        showsHighwayDistanceNote = false,
        highwayNoteLabel = "",
        bookingNoteLabel = "购票 / 乘车备注（请勿填写证件号）",
    ),
    FLIGHT(
        wireValue = "flight",
        label = "飞机",
        officialType = "plane",
        showsCode = true,
        codeLabel = "航班号（如 MU5701 / CA1301）",
        showsWaitingArea = true,
        waitingAreaLabel = "航站楼 / 值机柜台（如 T2）",
        showsGate = true,
        gateLabel = "登机口（如 B23）",
        showsSeat = true,
        seatLabel = "座位号（如 32A）",
        showsBoardingTime = true,
        boardingTimeLabel = "登机时间（24 小时制）",
        showsHighwayDistanceNote = false,
        highwayNoteLabel = "",
        bookingNoteLabel = "行李额 / 航司备注（请勿填写证件号）",
    ),
    METRO(
        wireValue = "metro",
        label = "地铁",
        officialType = "train",
        showsCode = true,
        codeLabel = "地铁线路（如 地铁2号线）",
        showsWaitingArea = true,
        waitingAreaLabel = "站厅 / 进出站口（如 A口）",
        showsGate = false,
        gateLabel = "",
        showsSeat = false,
        seatLabel = "",
        showsBoardingTime = false,
        boardingTimeLabel = "",
        showsHighwayDistanceNote = false,
        highwayNoteLabel = "",
        bookingNoteLabel = "换乘与乘车备注",
    ),
    BUS(
        wireValue = "bus",
        label = "公交",
        officialType = "bus",
        showsCode = true,
        codeLabel = "公交线路 / 大巴班次",
        showsWaitingArea = true,
        waitingAreaLabel = "乘车站点 / 站台",
        showsGate = true,
        gateLabel = "检票口 / 发车位（长途大巴可选）",
        showsSeat = true,
        seatLabel = "座位号（长途大巴可选）",
        showsBoardingTime = true,
        boardingTimeLabel = "发车 / 检票时间（24 小时制）",
        showsHighwayDistanceNote = false,
        highwayNoteLabel = "",
        bookingNoteLabel = "乘车备注",
    ),
    SELF_DRIVE(
        wireValue = "self_drive",
        label = "自驾",
        officialType = "car",
        showsCode = false,
        codeLabel = "",
        showsWaitingArea = true,
        waitingAreaLabel = "出发 / 集合点（可选）",
        showsGate = false,
        gateLabel = "",
        showsSeat = false,
        seatLabel = "",
        showsBoardingTime = false,
        boardingTimeLabel = "",
        showsHighwayDistanceNote = true,
        highwayNoteLabel = "里程与高速备注（如 约320km · 京沪高速）",
        bookingNoteLabel = "服务区 / 充电加油 / 停车备注",
    ),
    WALK(
        wireValue = "walk",
        label = "步行",
        officialType = "walking",
        showsCode = false,
        codeLabel = "",
        showsWaitingArea = true,
        waitingAreaLabel = "起点 / 集合点（可选）",
        showsGate = false,
        gateLabel = "",
        showsSeat = false,
        seatLabel = "",
        showsBoardingTime = false,
        boardingTimeLabel = "",
        showsHighwayDistanceNote = true,
        highwayNoteLabel = "徒步里程与路线备注（如 约8km）",
        bookingNoteLabel = "出行备注",
    ),
    OTHER(
        wireValue = "other",
        label = "其他",
        officialType = "other",
        showsCode = true,
        codeLabel = "班次 / 编号（可选）",
        showsWaitingArea = true,
        waitingAreaLabel = "候车区 / 码头 / 集合点（可选）",
        showsGate = true,
        gateLabel = "检票口（可选）",
        showsSeat = true,
        seatLabel = "座位 / 舱位号（可选）",
        showsBoardingTime = false,
        boardingTimeLabel = "",
        showsHighwayDistanceNote = true,
        highwayNoteLabel = "里程与路线备注（可选）",
        bookingNoteLabel = "出行备注（请勿填写证件号）",
    );

    companion object {
        fun fromWireOrNull(wire: String?): ChinaTransportModeOption? {
            val normalized = wire?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return null
            return entries.firstOrNull { it.wireValue == normalized }
        }

        /**
         * Maps either an explicit `china_ext.transport_mode` or a legacy official `Transportation.type`
         * into one of the 8 domestic transport modes.
         */
        fun fromWireOrOfficial(
            wireMode: String?,
            officialType: String?,
            codeOrName: String? = null,
        ): ChinaTransportModeOption {
            fromWireOrNull(wireMode)?.let { return it }
            val hint = codeOrName?.trim().orEmpty()
            return when (officialType?.trim()?.lowercase()) {
                "plane", "flight", "airplane" -> FLIGHT
                "train" -> {
                    val upper = hint.uppercase()
                    if (upper.startsWith("G") || upper.startsWith("C") || "高铁" in hint) {
                        HIGH_SPEED_RAIL
                    } else {
                        TRAIN
                    }
                }
                "subway", "metro" -> METRO
                "bus" -> BUS
                "car", "automobile" -> SELF_DRIVE
                "walking", "walk" -> WALK
                else -> OTHER
            }
        }
    }
}

/**
 * 国内版住宿类型的简体中文标签映射。
 */
object ChinaLodgingTypeLabels {
    fun labelFor(type: String?): String = when (type?.trim()?.lowercase()) {
        "hotel" -> "酒店"
        "hostel" -> "青旅"
        "resort" -> "度假村"
        "bnb" -> "民宿"
        "campground" -> "露营地"
        "cabin" -> "木屋"
        "apartment" -> "公寓"
        "house" -> "独栋"
        "villa" -> "别墅"
        "motel" -> "汽车旅馆"
        "other", null, "" -> "其他"
        else -> "住宿"
    }
}

fun ChinaTripExtData.Transportation.hasDisplayableFields(): Boolean =
    !transportMode.isNullOrBlank() ||
        !terminalOrWaitingArea.isNullOrBlank() ||
        !gate.isNullOrBlank() ||
        !seat.isNullOrBlank() ||
        !boardingTime.isNullOrBlank() ||
        !highwayOrDistanceNote.isNullOrBlank() ||
        !bookingNote.isNullOrBlank()

fun ChinaTripExtData.Lodging.hasDisplayableFields(): Boolean =
    !roomType.isNullOrBlank() ||
        !phone.isNullOrBlank() ||
        !nearbyTransit.isNullOrBlank() ||
        !bookingChannelNote.isNullOrBlank()

fun ChinaTripExtData.Location.hasDisplayableFields(): Boolean =
    reservationRequired == true ||
        !reservationPlatform.isNullOrBlank() ||
        !reservationTime.isNullOrBlank() ||
        !openingHours.isNullOrBlank() ||
        !ticketPriceNote.isNullOrBlank()

/**
 * F4 旅行预算费用分类（与后端 `TripExpense.Category` 枚举完全对齐）。
 */
enum class ChinaExpenseCategory(
    val wireValue: String,
    val label: String,
    val colorHex: Long,
) {
    TRANSPORT("transport", "交通", 0xFF3482FF),
    LODGING("lodging", "住宿", 0xFF7A5CFF),
    TICKET("ticket", "门票", 0xFF129C8E),
    FOOD("food", "餐饮", 0xFFFF8A1F),
    SHOPPING("shopping", "购物", 0xFFE84C88),
    OTHER("other", "其他", 0xFF6B7B8C);

    companion object {
        fun fromWire(wire: String?): ChinaExpenseCategory {
            val normalized = wire?.trim()?.lowercase().orEmpty()
            return entries.firstOrNull { it.wireValue == normalized } ?: OTHER
        }
    }
}

/**
 * F4 整数分（`Long`，CNY）纯整数解析与格式化工具，严禁浮点金额计算。
 */
object ChinaBudgetMoney {
    private const val MAX_YUAN: Long = 9_999_999_999L

    /**
     * 将用户输入的元字符串（如 `"1280"`, `"1280.5"`, `"1280.50"`, `"¥99.05"`）用纯整数运算解析为分（`Long`）。
     * 非法格式、负数或超过两位小数时返回 `null`。
     */
    fun parseYuanToCentsOrNull(raw: String): Long? {
        val cleaned = raw.trim()
            .removePrefix("¥")
            .removePrefix("￥")
            .replace(",", "")
            .trim()
        if (cleaned.isEmpty() || cleaned.startsWith('-') || cleaned.startsWith('+')) return null
        val parts = cleaned.split('.')
        if (parts.size > 2) return null
        val yuanStr = parts[0].ifEmpty { "0" }
        if (!yuanStr.all(Char::isDigit)) return null
        val yuan = yuanStr.toLongOrNull() ?: return null
        if (yuan < 0L || yuan > MAX_YUAN) return null
        val fen = if (parts.size == 2) {
            val fenStr = parts[1]
            if (!fenStr.all(Char::isDigit)) return null
            when (fenStr.length) {
                0 -> 0L
                1 -> (fenStr[0] - '0') * 10L
                2 -> fenStr.toLong()
                else -> return null
            }
        } else {
            0L
        }
        return yuan * 100L + fen
    }

    /**
     * 将整数分格式化为编辑框回填的元文本（如 `100000` -> `"1000"`, `6650` -> `"66.50"`）。
     */
    fun formatCentsToInputYuan(cents: Long): String {
        val safe = cents.coerceAtLeast(0L)
        val yuan = safe / 100L
        val fen = safe % 100L
        return if (fen == 0L) {
            yuan.toString()
        } else {
            "$yuan.${fen.toString().padStart(2, '0')}"
        }
    }
}

// ── F4 旅行预算（币种固定 CNY，金额一律使用整数分 Long） ──

data class TripBudgetCategoryStat(
    val category: String,
    val spentCents: Long,
    val limitCents: Long? = null,
    val remainingCents: Long? = null,
    val isOverLimit: Boolean = false,
)

data class TripBudgetSummary(
    val totalBudgetCents: Long = 0L,
    val totalSpentCents: Long = 0L,
    val remainingCents: Long = 0L,
    val isOverBudget: Boolean = false,
    val byCategory: List<TripBudgetCategoryStat> = emptyList(),
    val categoryLimitsJson: Map<String, Long> = emptyMap(),
    val note: String = "",
    val updatedAt: String? = null,
)

data class TripExpense(
    val id: String,
    val title: String,
    val amountCents: Long,
    val category: String,
    val spentDate: String,
    val note: String = "",
    val locationId: String? = null,
)

data class TripBudgetUpdateRequest(
    val totalBudgetCents: Long? = null,
    val categoryLimitsJson: Map<String, Long>? = null,
    val note: String? = null,
)

data class TripExpenseCreateRequest(
    val title: String,
    val amountCents: Long,
    val category: String,
    val spentDate: String,
    val note: String? = null,
    val locationId: String? = null,
)

data class TripExpenseUpdateRequest(
    val title: String? = null,
    val amountCents: Long? = null,
    val category: String? = null,
    val spentDate: String? = null,
    val note: String? = null,
    val locationId: String? = null,
    /** 为 true 时在 PATCH 请求体中显式发送 `"location_id": null`，用于解除地点关联。 */
    val clearLocation: Boolean = false,
)

// ── F3 中国式足迹 ──

data class FootprintSummary(
    val provincesCount: Int = 0,
    val provincesTotal: Int = 34,
    val citiesCount: Int = 0,
    val districtsCount: Int = 0,
    val scenic5aCount: Int = 0,
    val scenic4aCount: Int = 0,
    val railLinesCount: Int = 0,
    val nationalRoadsCount: Int = 0,
    val litProvinceAdcodes: List<String> = emptyList(),
)

data class ScenicSpotRecord(
    val id: String,
    val name: String,
    val level: String,
    val provinceAdcode: String,
    val cityAdcode: String? = null,
    val regionText: String = "",
    val checkedIn: Boolean = false,
    val checkInId: String? = null,
    val checkInDate: String? = null,
) {
    /** 景区目录编码，与服务端 `code` 一致。 */
    val code: String get() = id
}

data class TransportLineRecord(
    val code: String,
    val name: String,
    val kind: String,
    val startCity: String? = null,
    val endCity: String? = null,
    val regionHint: String? = null,
    val checkedIn: Boolean = false,
    val checkInId: String? = null,
    val checkInDate: String? = null,
)

data class FootprintTopProvince(
    val adcode: String,
    val name: String,
    val visitDays: Int = 0,
    val visitCount: Int = 0,
)

data class AnnualFootprintReport(
    val year: Int,
    val newProvincesCount: Int = 0,
    val newCitiesCount: Int = 0,
    val newDistrictsCount: Int = 0,
    val newScenicCount: Int = 0,
    val newLinesCount: Int = 0,
    val travelDays: Int = 0,
    val topProvinces: List<FootprintTopProvince> = emptyList(),
)

data class FootprintCheckInRequest(
    val kind: String,
    val targetCode: String,
    val visitedDate: String? = null,
    val note: String? = null,
    val locationId: String? = null,
)

data class FootprintCheckInRecord(
    val id: String,
    val kind: String,
    val targetCode: String,
    val visitedDate: String,
    val source: String = "manual",
    val locationId: String? = null,
    val note: String = "",
    val createdAt: String? = null,
    val updatedAt: String? = null,
)
