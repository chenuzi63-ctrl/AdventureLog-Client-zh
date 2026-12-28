package com.desarrollodroide.adventurelog.feature.collections.ui

import com.adventurelog.china.ui.share.formatTripShareCard
import com.desarrollodroide.adventurelog.core.data.local.LocalChecklistItemRecord
import com.desarrollodroide.adventurelog.core.data.local.LocalCollectionRecord
import com.desarrollodroide.adventurelog.core.data.local.LocalCollectionSpendSummary
import com.desarrollodroide.adventurelog.core.data.local.LocalItineraryItemRecord
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LocalTripStateTest {
    @Test fun archiveAndShareRespectSelectionAndStopOrder() {
        val trip = LocalCollectionRecord("a", "杭州", startDate = "2028-02-29".tripDate(), createdAt = 1, updatedAt = 2)
        val archived = trip.copy(id = "b", isArchived = true)
        val trips = listOf(archived, trip)
        assertEquals(listOf(trip), trips.visibleTrips(false))
        assertEquals(listOf(archived), trips.visibleTrips(true))
        val item = LocalItineraryItemRecord("1", "a", trip.startDate, itemType = "note", title = "看日出")
        val card = trip.copy(description = "春游", endDate = "2028-03-01".tripDate())
            .shareModel(listOf("断桥", "西湖"), listOf(item), 12345L)
        assertEquals("2028-02-29", card.startDate)
        val formatted = formatTripShareCard(card)
        assertEquals("春游", formatted.noteText)
        assertEquals(2, formatted.dayCount)
        assertEquals(2, formatted.locationCount)
        assertEquals(1, formatted.itineraryCount)
        assertEquals("¥123.45", formatted.budgetLabel)
        assertEquals(listOf("看日出", "断桥", "西湖"), formatted.visibleStops.map { it.displayTitle })
        assertEquals("2028-02-29", formatted.visibleStops.first().dateLabel)
        assertNull("2027-02-29".tripDate())
    }

    @Test fun exactMoneyAndBudgetBoundary() {
        assertEquals(101L, "1.01".minorUnits())
        listOf("-1", "0.001", "1e3", "", "99999999999999999999").forEach { assertNull(it.minorUnits()) }
        val summary = LocalCollectionSpendSummary("a", 100, 100, 0, false, emptyList())
        assertEquals("剩余 ¥0.00", summary.balanceLabel())
        assertEquals("已超支 ¥0.01", summary.copy(totalSpentMinor = 101, remainingMinor = -1, isOverBudget = true).balanceLabel())
    }

    @Test fun checklistProgressReflectsToggle() {
        val item = LocalChecklistItemRecord("a", "list", "雨伞")
        assertEquals("0 / 0", emptyList<LocalChecklistItemRecord>().progressLabel())
        assertEquals("1 / 2", listOf(item, item.copy(id = "b", isChecked = true)).progressLabel())
    }

    @Test fun tripCountsSubtitleAndSaveFilterSync() {
        val activeTrip = LocalCollectionRecord("a", "杭州", isArchived = false, createdAt = 1, updatedAt = 2)
        val archivedTrip = activeTrip.copy(id = "b", isArchived = true)
        val counts = listOf(activeTrip, archivedTrip, activeTrip.copy(id = "c")).tripCounts()
        assertEquals(2, counts.active)
        assertEquals(1, counts.archived)
        assertEquals("进行中 2 · 已归档 1", counts.subtitleLabel())
        assertEquals(false, nextArchivedFilterAfterSave(activeTrip))
        assertEquals(true, nextArchivedFilterAfterSave(archivedTrip))
    }

    @Test fun dateRangeValidationAndFormatting() {
        assertNull(validateTripDateRange("", ""))
        assertNull(validateTripDateRange("2026-05-01", ""))
        assertNull(validateTripDateRange("", "2026-05-03"))
        assertNull(validateTripDateRange("2026-05-01", "2026-05-03"))
        assertEquals("结束日期不能早于开始日期", validateTripDateRange("2026-05-05", "2026-05-01"))
        assertEquals("请检查开始日期格式", validateTripDateRange("2026-02-30", "2026-05-01"))
        assertEquals("请检查结束日期格式", validateTripDateRange("2026-05-01", "bad-date"))

        val start = "2026-05-01".tripDate()
        val end = "2026-05-03".tripDate()
        assertEquals("2026-05-01 至 2026-05-03", formatDateRangeLabel(start, end))
        assertEquals("2026-05-01", formatDateRangeLabel(start, start))
        assertEquals("2026-05-01", formatDateRangeLabel(start, null))
        assertNull(formatDateRangeLabel(null, null))
    }
}
