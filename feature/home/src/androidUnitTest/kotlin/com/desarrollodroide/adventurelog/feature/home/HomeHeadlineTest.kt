package com.desarrollodroide.adventurelog.feature.home

import com.desarrollodroide.adventurelog.core.model.TripStatus
import com.desarrollodroide.adventurelog.core.model.UltraSlimCollection
import com.desarrollodroide.adventurelog.feature.home.ui.screen.HomeHeadline
import com.desarrollodroide.adventurelog.feature.home.ui.screen.homeHeadline
import com.desarrollodroide.adventurelog.feature.home.ui.screen.ticketDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** 首页问候与下一趟行程倒计时中文文案测试。 */
class HomeHeadlineTest {

    private fun trip(status: TripStatus, days: Int?) = UltraSlimCollection(
        id = "1", name = "Cinque Terre", description = "", isPublic = false, isArchived = false,
        createdAt = "", updatedAt = "", startDate = "2026-09-05", endDate = "2026-09-09",
        adventureCount = 2, featuredImage = null, link = null, status = status, daysUntilStart = days,
    )

    @Test
    fun `counts down to the next trip`() {
        assertEquals(
            HomeHeadline("你好，John，下一趟行程还有 ", "8 天", " 出发"),
            homeHeadline("John", trip(TripStatus.UPCOMING, 8), visitedPlaces = 10),
        )
    }

    @Test
    fun `one day is tomorrow, none is today`() {
        assertEquals("明天出发", homeHeadline("John", trip(TripStatus.UPCOMING, 1), 10).emphasis)
        assertEquals("今天出发", homeHeadline("John", trip(TripStatus.UPCOMING, 0), 10).emphasis)
    }

    @Test
    fun `a trip under way is now`() {
        assertEquals(
            HomeHeadline("你好，John，你正在 ", "Cinque Terre"),
            homeHeadline("John", trip(TripStatus.IN_PROGRESS, 0), 10),
        )
    }

    @Test
    fun `an upcoming trip without a count of days still reads`() {
        assertEquals(
            HomeHeadline("你好，John，下一趟行程是 ", "Cinque Terre"),
            homeHeadline("John", trip(TripStatus.UPCOMING, null), 10),
        )
    }

    @Test
    fun `no trip falls back to what has been done`() {
        assertEquals(
            HomeHeadline("你好，John，", "10 个地点", " 已去过"),
            homeHeadline("John", null, visitedPlaces = 10),
        )
        assertEquals("1 个地点", homeHeadline("John", null, visitedPlaces = 1).emphasis)
    }

    @Test
    fun `no first name is still a greeting`() {
        assertEquals("你好，旅行者，下一趟行程还有 ", homeHeadline("", trip(TripStatus.UPCOMING, 8), 10).lead)
        assertEquals("你好，旅行者，下一趟行程还有 ", homeHeadline(null, trip(TripStatus.UPCOMING, 8), 10).lead)
    }

    @Test
    fun `ticket dates read like a ticket`() {
        assertEquals("9月5日", ticketDate("2026-09-05"))
        assertEquals("10月22日", ticketDate("2026-10-22T00:00:00Z"))
        assertNull(ticketDate(null))
        assertNull(ticketDate(""))
    }
}
