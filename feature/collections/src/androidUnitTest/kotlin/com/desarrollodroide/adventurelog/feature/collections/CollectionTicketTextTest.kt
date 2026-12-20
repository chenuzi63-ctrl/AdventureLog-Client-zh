package com.desarrollodroide.adventurelog.feature.collections

import com.desarrollodroide.adventurelog.core.model.TripStatus
import com.desarrollodroide.adventurelog.core.model.UltraSlimCollection
import com.desarrollodroide.adventurelog.feature.collections.ui.components.collectionBadge
import com.desarrollodroide.adventurelog.feature.collections.ui.components.ticketDateRange
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** 行程列表票据角标与日期区间中文文案测试。 */
class CollectionTicketTextTest {

    private fun trip(status: TripStatus, days: Int? = null, archived: Boolean = false) = UltraSlimCollection(
        id = "1", name = "Cinque Terre", description = "", isPublic = false, isArchived = archived,
        createdAt = "", updatedAt = "", startDate = "2026-09-05", endDate = "2026-09-09",
        adventureCount = 2, featuredImage = null, link = null, status = status, daysUntilStart = days,
    )

    @Test
    fun `the badge says when the trip is`() {
        assertEquals("8 天后", collectionBadge(trip(TripStatus.UPCOMING, 8)))
        assertEquals("明天", collectionBadge(trip(TripStatus.UPCOMING, 1)))
        assertEquals("今天", collectionBadge(trip(TripStatus.UPCOMING, 0)))
        assertEquals("计划中", collectionBadge(trip(TripStatus.UPCOMING, null)))
        assertEquals("进行中", collectionBadge(trip(TripStatus.IN_PROGRESS, 0)))
    }

    @Test
    fun `a past trip or a folder needs no badge, an archived one says so`() {
        assertNull(collectionBadge(trip(TripStatus.COMPLETED)))
        assertNull(collectionBadge(trip(TripStatus.FOLDER)))
        assertEquals("已归档", collectionBadge(trip(TripStatus.COMPLETED, archived = true)))
    }

    @Test
    fun `dates read like a ticket`() {
        assertEquals("9月5–9日", ticketDateRange("2026-09-05", "2026-09-09"))
        assertEquals("9/28–10/3", ticketDateRange("2026-09-28", "2026-10-03"))
        assertEquals("12/31–1/3", ticketDateRange("2025-12-31", "2026-01-03"))
        assertEquals("9月5日", ticketDateRange("2026-09-05", "2026-09-05"))
        assertEquals("9月5日", ticketDateRange("2026-09-05T00:00:00Z", null))
        assertNull(ticketDateRange(null, null))
    }
}
