package com.desarrollodroide.adventurelog.feature.home

import com.desarrollodroide.adventurelog.core.model.ChinaUpcomingScheduleItem
import com.desarrollodroide.adventurelog.feature.home.ui.screen.homeScheduleItems
import kotlin.test.Test
import kotlin.test.assertEquals

/** 首页安排区保持服务端顺序，并且最多展示六条。 */
class HomeComingUpTest {

    private fun schedule(index: Int) = ChinaUpcomingScheduleItem(
        type = "location",
        id = "item-$index",
        tripId = "trip-1",
        title = "安排 $index",
        startAt = "2026-12-${18 + index}T09:00:00+08:00",
    )

    @Test
    fun `six entries all remain available`() {
        val entries = (1..6).map(::schedule)
        assertEquals(entries, entries.homeScheduleItems())
    }

    @Test
    fun `seventh entry is folded without reordering the first six`() {
        val entries = (1..8).map(::schedule)
        assertEquals((1..6).map { "安排 $it" }, entries.homeScheduleItems().map { it.title })
    }

    @Test
    fun `empty schedule stays folded`() {
        assertEquals(emptyList(), emptyList<ChinaUpcomingScheduleItem>().homeScheduleItems())
    }
}
