package com.desarrollodroide.adventurelog.feature.collections.ui.components

import com.adventurelog.china.contract.BoardingCardUiModel
import com.adventurelog.china.contract.BudgetCategorySlice
import com.adventurelog.china.contract.ChinaTransportMode
import com.adventurelog.china.contract.LodgingScenicExtUiModel
import com.adventurelog.china.contract.PackingTemplateUiModel
import com.adventurelog.china.contract.TripBudgetSummaryUiModel
import com.adventurelog.china.contract.TripExpenseItemUiModel
import com.adventurelog.china.contract.WeatherCardUiModel
import com.adventurelog.china.contract.WeatherForecastItem
import com.desarrollodroide.adventurelog.core.common.data.TimezoneData
import com.desarrollodroide.adventurelog.core.common.utils.extract24HourTimeOrNull
import com.desarrollodroide.adventurelog.core.common.utils.formatChineseDateTime24
import com.desarrollodroide.adventurelog.core.common.utils.formatDateForDisplay
import com.desarrollodroide.adventurelog.core.model.ChinaExpenseCategory
import com.desarrollodroide.adventurelog.core.model.ChinaLodgingTypeLabels
import com.desarrollodroide.adventurelog.core.model.ChinaPackingTemplate
import com.desarrollodroide.adventurelog.core.model.ChinaTransportModeOption
import com.desarrollodroide.adventurelog.core.model.ChinaTripExtData
import com.desarrollodroide.adventurelog.core.model.ChinaWeather
import com.desarrollodroide.adventurelog.core.model.ChinaWeatherForecast
import com.desarrollodroide.adventurelog.core.model.Location
import com.desarrollodroide.adventurelog.core.model.Lodging
import com.desarrollodroide.adventurelog.core.model.Transportation
import com.desarrollodroide.adventurelog.core.model.TripBudgetSummary
import com.desarrollodroide.adventurelog.core.model.TripExpense
import com.desarrollodroide.adventurelog.feature.collections.ui.screens.addEditTransportation.data.TransportDates

fun ChinaTransportModeOption.toContractMode(): ChinaTransportMode = when (this) {
    ChinaTransportModeOption.HIGH_SPEED_RAIL -> ChinaTransportMode.HIGH_SPEED_RAIL
    ChinaTransportModeOption.TRAIN -> ChinaTransportMode.TRAIN
    ChinaTransportModeOption.FLIGHT -> ChinaTransportMode.FLIGHT
    ChinaTransportModeOption.METRO -> ChinaTransportMode.METRO
    ChinaTransportModeOption.BUS -> ChinaTransportMode.BUS
    ChinaTransportModeOption.SELF_DRIVE -> ChinaTransportMode.SELF_DRIVE
    ChinaTransportModeOption.WALK -> ChinaTransportMode.WALK
    ChinaTransportModeOption.OTHER -> ChinaTransportMode.OTHER
}

/**
 * 将交通记录与可选 `china_ext` 转换为 `BoardingCardUiModel`，兼容无扩展字段的历史数据。
 */
fun Transportation.toBoardingCardUiModel(
    ext: ChinaTripExtData.Transportation? = null,
): BoardingCardUiModel {
    val rawCode = flightNumber?.trim()?.takeIf { it.isNotEmpty() }
    val modeOption = ChinaTransportModeOption.fromWireOrOfficial(
        wireMode = ext?.transportMode,
        officialType = type,
        codeOrName = rawCode ?: name,
    )
    val startZone = startTimezone?.takeIf { it.isNotBlank() } ?: TimezoneData.DEFAULT_TIMEZONE
    val endZone = endTimezone?.takeIf { it.isNotBlank() } ?: startZone

    val startAllDay = date.isNullOrBlank() || TransportDates.isAllDay(date.orEmpty())
    val endRaw = endDate ?: date
    val endAllDay = endRaw.isNullOrBlank() || TransportDates.isAllDay(endRaw.orEmpty())

    val startLocal = date?.takeIf { it.isNotBlank() }?.let {
        TransportDates.toLocal(it, startZone, startAllDay)
    }
    val endLocal = endRaw?.takeIf { it.isNotBlank() }?.let {
        TransportDates.toLocal(it, endZone, endAllDay)
    }

    val departureTimeText = when {
        startLocal == null -> "--:--"
        startAllDay -> "全天"
        else -> startLocal.time ?: "--:--"
    }
    val arrivalTimeText = when {
        endLocal == null -> "--:--"
        endAllDay -> "全天"
        else -> endLocal.time ?: "--:--"
    }
    val dateText = startLocal?.date?.takeIf { it.isNotBlank() }?.let(::formatDateForDisplay).orEmpty()

    val boardingLabel = if (modeOption == ChinaTransportModeOption.FLIGHT) "登机" else "检票"
    val boardingTimeSnippet = ext?.boardingTime?.let(::extract24HourTimeOrNull)?.let { "$boardingLabel $it" }
    val noteParts = listOfNotNull(
        boardingTimeSnippet,
        ext?.highwayOrDistanceNote?.trim()?.takeIf { it.isNotEmpty() },
        ext?.bookingNote?.trim()?.takeIf { it.isNotEmpty() },
        description?.trim()?.takeIf { it.isNotEmpty() && ext?.bookingNote.isNullOrBlank() },
    )

    return BoardingCardUiModel(
        id = id,
        mode = modeOption.toContractMode(),
        code = rawCode ?: name,
        fromName = fromLocation?.trim()?.takeIf { it.isNotEmpty() } ?: "出发地待定",
        toName = toLocation?.trim()?.takeIf { it.isNotEmpty() } ?: "目的地待定",
        departureTimeText = departureTimeText,
        arrivalTimeText = arrivalTimeText,
        dateText = dateText,
        waitingArea = ext?.terminalOrWaitingArea?.trim()?.takeIf { it.isNotEmpty() },
        gate = ext?.gate?.trim()?.takeIf { it.isNotEmpty() },
        seat = ext?.seat?.trim()?.takeIf { it.isNotEmpty() },
        note = noteParts.joinToString(" · ").takeIf { it.isNotBlank() },
    )
}

/**
 * 将住宿记录与可选 `china_ext` 转换为 `LodgingScenicExtUiModel`，兼容无扩展字段的历史数据。
 */
fun Lodging.toLodgingExtUiModel(
    ext: ChinaTripExtData.Lodging? = null,
): LodgingScenicExtUiModel {
    val zone = timezone?.takeIf { it.isNotBlank() } ?: TimezoneData.DEFAULT_TIMEZONE
    val checkInDisplay = formatStoredStayMoment(checkIn, zone)?.let { "入住 $it" }
    val checkOutDisplay = formatStoredStayMoment(checkOut, zone)?.let { "退房 $it" }
    val dateLine = listOfNotNull(checkInDisplay, checkOutDisplay).joinToString(" · ").takeIf { it.isNotBlank() }

    val roomOrType = listOfNotNull(
        ChinaLodgingTypeLabels.labelFor(type).takeIf { ext?.roomType.isNullOrBlank() },
        ext?.roomType?.trim()?.takeIf { it.isNotEmpty() },
    ).joinToString(" · ").takeIf { it.isNotBlank() }

    val nearbyOrAddress = ext?.nearbyTransit?.trim()?.takeIf { it.isNotEmpty() }
        ?: location?.trim()?.takeIf { it.isNotEmpty() }

    val extraParts = listOfNotNull(
        dateLine,
        reservationNumber?.trim()?.takeIf { it.isNotEmpty() }?.let { "订单号 $it" },
        ext?.bookingChannelNote?.trim()?.takeIf { it.isNotEmpty() },
    )

    return LodgingScenicExtUiModel(
        title = name,
        isLodging = true,
        roomTypeOrHours = roomOrType,
        phoneOrPlatform = ext?.phone?.trim()?.takeIf { it.isNotEmpty() },
        nearbyOrTicketNote = nearbyOrAddress,
        reservationRequired = false,
        reservationTimeText = null,
        extraNote = extraParts.joinToString(" · ").takeIf { it.isNotBlank() },
    )
}

private fun formatStoredStayMoment(stored: String?, zone: String): String? {
    val raw = stored?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val allDay = TransportDates.isAllDay(raw)
    val local = TransportDates.toLocal(raw, zone, allDay)
    val dayText = formatDateForDisplay(local.date)
    return if (!allDay && !local.time.isNullOrBlank()) "$dayText ${local.time}" else dayText
}

/**
 * 将景点/停靠点与 `china_ext` 转换为 `LodgingScenicExtUiModel`。
 */
fun Location.toScenicExtUiModel(
    ext: ChinaTripExtData.Location,
): LodgingScenicExtUiModel = LodgingScenicExtUiModel(
    title = name,
    isLodging = false,
    roomTypeOrHours = ext.openingHours?.trim()?.takeIf { it.isNotEmpty() },
    phoneOrPlatform = ext.reservationPlatform?.trim()?.takeIf { it.isNotEmpty() },
    nearbyOrTicketNote = ext.ticketPriceNote?.trim()?.takeIf { it.isNotEmpty() },
    reservationRequired = ext.reservationRequired == true,
    reservationTimeText = ext.reservationTime
        ?.let(::formatChineseDateTime24)
        ?.takeIf { it.isNotBlank() },
    extraNote = null,
)

/**
 * F4 预算汇总领域模型 → UI 契约模型（整数分 `Long`）。
 */
fun TripBudgetSummary.toBudgetSummaryUiModel(): TripBudgetSummaryUiModel = TripBudgetSummaryUiModel(
    totalBudgetCents = totalBudgetCents,
    totalSpentCents = totalSpentCents,
    slices = byCategory
        .filter { it.spentCents > 0L }
        .map { stat ->
            val cat = ChinaExpenseCategory.fromWire(stat.category)
            BudgetCategorySlice(
                categoryLabel = cat.label,
                spentCents = stat.spentCents,
                colorHex = cat.colorHex,
            )
        },
)

/**
 * F4 费用明细领域模型 → UI 契约模型（整数分 `Long` + 中文日期）。
 */
fun TripExpense.toExpenseItemUiModel(): TripExpenseItemUiModel {
    val cat = ChinaExpenseCategory.fromWire(category)
    return TripExpenseItemUiModel(
        id = id,
        title = title,
        categoryLabel = cat.label,
        categoryColorHex = cat.colorHex,
        amountCents = amountCents,
        dateText = formatDateForDisplay(spentDate),
        note = note.trim().takeIf { it.isNotEmpty() },
    )
}

/**
 * F5 天气领域模型 → `WeatherCardUiModel`（最多取 4 天预报，携带超出 4 天「暂无预报」提示）。
 */
fun ChinaWeather.toCollectionWeatherCardUiModel(
    outOfRangeTip: String? = null,
): WeatherCardUiModel? {
    val firstForecast = forecasts.firstOrNull()
    val currentTemp = live?.temperatureC ?: firstForecast?.highC ?: 0
    val hasAnyWeather = live?.temperatureC != null ||
        !live?.weather.isNullOrBlank() ||
        forecasts.isNotEmpty()
    if (!hasAnyWeather) return null

    val currentWeather = live?.weather?.trim()?.takeIf { it.isNotEmpty() }
        ?: firstForecast?.dayWeather?.trim()?.takeIf { it.isNotEmpty() }
        ?: "暂无实况"

    val updatedDisplay = updatedAt?.let(::formatChineseDateTime24)?.takeIf { it.isNotBlank() } ?: "刚刚"

    return WeatherCardUiModel(
        city = city.trim().ifEmpty { "目的地" },
        currentTempC = currentTemp,
        currentWeather = currentWeather,
        humidityPct = live?.humidityPct,
        updatedText = updatedDisplay,
        forecasts = forecasts.mapNotNull(ChinaWeatherForecast::toContractForecastOrNull).take(4),
        outOfRangeTip = outOfRangeTip,
    )
}

private fun ChinaWeatherForecast.toContractForecastOrNull(): WeatherForecastItem? {
    val high = highC ?: return null
    val low = lowC ?: return null
    return WeatherForecastItem(
        date = date.orEmpty(),
        week = normalizeChineseWeek(week),
        dayWeather = dayWeather?.trim()?.takeIf { it.isNotEmpty() }
            ?: nightWeather?.trim()?.takeIf { it.isNotEmpty() }
            ?: "待定",
        highC = high,
        lowC = low,
    )
}

private fun normalizeChineseWeek(week: String?): String {
    val value = week?.trim().orEmpty()
    if (value.isEmpty()) return "待定"
    if (value.startsWith("周") || value.startsWith("星期")) return value
    return when (value.lowercase()) {
        "1", "mon", "monday" -> "周一"
        "2", "tue", "tuesday" -> "周二"
        "3", "wed", "wednesday" -> "周三"
        "4", "thu", "thursday" -> "周四"
        "5", "fri", "friday" -> "周五"
        "6", "sat", "saturday" -> "周六"
        "7", "sun", "sunday" -> "周日"
        else -> "周$value"
    }
}

/**
 * F5 行前清单模板领域模型 → `PackingTemplateUiModel`（100% 简体中文分类标签）。
 */
fun ChinaPackingTemplate.toPackingTemplateUiModel(): PackingTemplateUiModel = PackingTemplateUiModel(
    id = id,
    name = name,
    category = localizePackingCategory(category),
    items = items,
)

fun localizePackingCategory(raw: String?): String = when (raw?.trim()?.lowercase()) {
    "", null -> ""
    "general", "basic", "common" -> "通用必带"
    "docs", "documents" -> "证件票务"
    "electronics", "digital" -> "数码充电"
    "clothing", "clothes" -> "衣物穿搭"
    "toiletries", "personal_care" -> "洗漱护理"
    "medicine", "medical", "health" -> "常用药品"
    "self_drive", "driving", "car" -> "自驾出行"
    "outdoor", "hiking", "camping" -> "户外徒步"
    "winter", "snow" -> "冬季保暖"
    "summer", "beach", "island" -> "海岛防晒"
    "family", "kids", "baby" -> "亲子出行"
    "high_altitude", "plateau" -> "高原出行"
    else -> raw.trim()
}
