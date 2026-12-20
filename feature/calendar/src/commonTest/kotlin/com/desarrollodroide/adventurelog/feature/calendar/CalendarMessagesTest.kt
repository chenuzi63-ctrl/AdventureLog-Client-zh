package com.desarrollodroide.adventurelog.feature.calendar

import com.desarrollodroide.adventurelog.core.testing.testCalendarEvent
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class CalendarMessagesTest {

    @Test
    fun typeLabelsAreLocalizedToSimplifiedChinese() {
        assertEquals("到访", calendarTypeLabel("visit"))
        assertEquals("住宿", calendarTypeLabel("lodging"))
        assertEquals("交通", calendarTypeLabel("transportation"))
        assertEquals("行程", calendarTypeLabel("collection"))
        assertEquals("笔记", calendarTypeLabel("note"))
        assertEquals("清单", calendarTypeLabel("checklist"))
        assertEquals("其他", calendarTypeLabel("   "))
    }

    @Test
    fun datesAndHeadingsUseChineseFormatting() {
        val date = LocalDate(2026, 9, 5)
        assertEquals("2026年9月", calendarMonthHeading(2026, 9))
        assertEquals("2026年9月5日", calendarLongDate(date))
        assertEquals("9月5日 周六", calendarDayHeading(date))
        assertEquals("今天 · 9月5日 周六", calendarTodayLabel(date))
        assertEquals("9月5日", calendarDayCellContentDescription(date, 0))
        assertEquals("9月5日，2 项安排", calendarDayCellContentDescription(date, 2))
    }

    @Test
    fun timeLabelFormatsAllDayTimedAndMultiDayInChinese() {
        val allDay = testCalendarEvent("a", "2026-03-04").copy(end = "2026-03-04", allDay = true)
        val timed = testCalendarEvent("b", "2026-03-04T09:30:00Z").copy(end = "2026-03-04T11:00:00Z", allDay = false)
        val sameYearSpan = testCalendarEvent("c", "2026-03-04").copy(end = "2026-03-18", allDay = true)
        val crossYearSpan = testCalendarEvent("d", "2026-12-28").copy(end = "2027-01-05", allDay = true)

        assertEquals("全天", calendarTimeLabel(allDay))
        assertEquals("09:30", calendarTimeLabel(timed))
        assertEquals("至 3月18日", calendarTimeLabel(sameYearSpan))
        assertEquals("至 2027年1月5日", calendarTimeLabel(crossYearSpan))
    }

    @Test
    fun englishServerErrorsAreLocalizedToChinese() {
        assertEquals(
            "无法连接服务器，请检查网络连接。",
            localizeCalendarMessage("Can't reach the server. Check your connection."),
        )
        assertEquals(
            "登录状态已过期，请重新登录。",
            localizeCalendarMessage("Session expired. Please log in again."),
        )
        assertEquals(
            "当前处于离线状态，请检查网络。",
            localizeCalendarMessage("offline"),
        )
        assertEquals(
            "自定义中文提示",
            localizeCalendarMessage("自定义中文提示"),
        )
    }
}
