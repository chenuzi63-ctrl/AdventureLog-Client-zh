package com.desarrollodroide.adventurelog.feature.calendar

import com.desarrollodroide.adventurelog.core.model.CalendarEvent
import kotlinx.datetime.LocalDate

internal val CALENDAR_WEEKDAY_SHORT_LABELS: List<String> = listOf(
    "一",
    "二",
    "三",
    "四",
    "五",
    "六",
    "日",
)

internal fun calendarMonthName(month: Int): String = when (month) {
    1 -> "1月"
    2 -> "2月"
    3 -> "3月"
    4 -> "4月"
    5 -> "5月"
    6 -> "6月"
    7 -> "7月"
    8 -> "8月"
    9 -> "9月"
    10 -> "10月"
    11 -> "11月"
    else -> "12月"
}

internal fun calendarMonthHeading(year: Int, month: Int): String = "${year}年${month}月"

internal fun calendarWeekdayName(ordinal: Int): String = when (ordinal) {
    0 -> "周一"
    1 -> "周二"
    2 -> "周三"
    3 -> "周四"
    4 -> "周五"
    5 -> "周六"
    else -> "周日"
}

internal fun calendarLongDate(date: LocalDate): String =
    "${date.year}年${date.monthNumber}月${date.dayOfMonth}日"

internal fun calendarDayHeading(date: LocalDate): String =
    "${date.monthNumber}月${date.dayOfMonth}日 ${calendarWeekdayName(date.dayOfWeek.ordinal)}"

internal fun calendarTodayLabel(date: LocalDate): String =
    "今天 · ${date.monthNumber}月${date.dayOfMonth}日 ${calendarWeekdayName(date.dayOfWeek.ordinal)}"

internal fun calendarShortDate(isoDay: String, showYear: Boolean): String {
    val parts = isoDay.split('-')
    if (parts.size != 3) return isoDay
    val year = parts[0].toIntOrNull() ?: return isoDay
    val month = parts[1].toIntOrNull() ?: return isoDay
    val day = parts[2].toIntOrNull() ?: return isoDay
    return if (showYear) "${year}年${month}月${day}日" else "${month}月${day}日"
}

/**
 * 格式化日程时间标签：跨天日程显示“至 X月X日”，全天显示“全天”，定时日程显示“HH:mm”。
 */
internal fun calendarTimeLabel(event: CalendarEvent): String {
    val startDay = event.start.substringBefore('T')
    val endDay = event.end.substringBefore('T')
    return when {
        endDay.isNotBlank() && endDay != startDay ->
            "至 ${calendarShortDate(endDay, showYear = endDay.take(4) != startDay.take(4))}"
        event.allDay -> "全天"
        event.start.contains('T') -> event.start.substringAfter('T').take(5)
        else -> ""
    }
}

internal fun calendarTypeLabel(type: String): String = when (type.trim().lowercase()) {
    "visit" -> "到访"
    "lodging" -> "住宿"
    "transportation" -> "交通"
    "collection" -> "行程"
    "note" -> "笔记"
    "checklist" -> "清单"
    "adventure", "location" -> "地点"
    "activity" -> "活动"
    else -> type.trim().ifBlank { "其他" }
}

internal fun calendarDayCellContentDescription(date: LocalDate, eventCount: Int): String =
    "${date.monthNumber}月${date.dayOfMonth}日" +
        if (eventCount <= 0) "" else "，${eventCount} 项安排"

/**
 * 将网络层或用例层可能直接透传的英文错误提示本地化为简体中文。
 */
internal fun localizeCalendarMessage(raw: String?): String {
    val text = raw?.trim().orEmpty()
    if (text.isEmpty()) return "加载日程失败，请稍后重试。"
    return when {
        text == "Can't reach the server. Check your connection." ->
            "无法连接服务器，请检查网络连接。"
        text == "Session expired, please log in again" ||
            text == "Session expired. Please log in again." ->
            "登录状态已过期，请重新登录。"
        text == "You don't have permission to do that." ->
            "你没有执行此操作的权限。"
        text.equals("offline", ignoreCase = true) ->
            "当前处于离线状态，请检查网络。"
        text.startsWith("HTTP ", ignoreCase = true) ->
            "服务器响应异常（$text），请稍后重试。"
        else -> text
    }
}
