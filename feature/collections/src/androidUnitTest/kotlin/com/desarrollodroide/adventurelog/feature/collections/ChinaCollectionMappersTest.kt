package com.desarrollodroide.adventurelog.feature.collections

import com.adventurelog.china.contract.ChinaTransportMode
import com.desarrollodroide.adventurelog.core.model.ChinaPackingTemplate
import com.desarrollodroide.adventurelog.core.model.ChinaTripExtData
import com.desarrollodroide.adventurelog.core.model.ChinaWeather
import com.desarrollodroide.adventurelog.core.model.ChinaWeatherForecast
import com.desarrollodroide.adventurelog.core.model.ChinaWeatherLive
import com.desarrollodroide.adventurelog.core.model.Lodging
import com.desarrollodroide.adventurelog.core.model.Transportation
import com.desarrollodroide.adventurelog.core.model.TripBudgetCategoryStat
import com.desarrollodroide.adventurelog.core.model.TripBudgetSummary
import com.desarrollodroide.adventurelog.core.model.TripExpense
import com.desarrollodroide.adventurelog.feature.collections.ui.components.toBoardingCardUiModel
import com.desarrollodroide.adventurelog.feature.collections.ui.components.toBudgetSummaryUiModel
import com.desarrollodroide.adventurelog.feature.collections.ui.components.toCollectionWeatherCardUiModel
import com.desarrollodroide.adventurelog.feature.collections.ui.components.toExpenseItemUiModel
import com.desarrollodroide.adventurelog.feature.collections.ui.components.toLodgingExtUiModel
import com.desarrollodroide.adventurelog.feature.collections.ui.components.toPackingTemplateUiModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class ChinaCollectionMappersTest {

    @Test
    fun `boarding card mapper formats 24h Chinese date and handles legacy transport without china_ext`() {
        val rail = Transportation(
            id = "t1",
            user = "u1",
            type = "train",
            name = "京沪高铁",
            date = "2026-12-25T00:30:00Z",
            endDate = "2026-12-25T05:00:00Z",
            flightNumber = "G79",
            fromLocation = "北京南站",
            toLocation = "上海虹桥站",
            startTimezone = "Asia/Shanghai",
            endTimezone = "Asia/Shanghai",
            createdAt = "",
            updatedAt = "",
        )
        val withExt = rail.toBoardingCardUiModel(
            ChinaTripExtData.Transportation(
                transportMode = "high_speed_rail",
                terminalOrWaitingArea = "二楼候车厅",
                gate = "12A",
                seat = "05车 12F",
                boardingTime = "2026-12-25T08:15:00+08:00",
            )
        )
        assertEquals(ChinaTransportMode.HIGH_SPEED_RAIL, withExt.mode)
        assertEquals("G79", withExt.code)
        assertEquals("08:30", withExt.departureTimeText)
        assertEquals("13:00", withExt.arrivalTimeText)
        assertEquals("2026年12月25日", withExt.dateText)
        assertEquals("二楼候车厅", withExt.waitingArea)
        assertEquals("12A", withExt.gate)
        assertEquals("05车 12F", withExt.seat)
        assertEquals("检票 08:15", withExt.note)

        // 无 china_ext 的历史数据：自动隐藏票根扩展字段，不报错
        val legacy = rail.copy(flightNumber = null, name = "普通列车").toBoardingCardUiModel(null)
        assertEquals(ChinaTransportMode.TRAIN, legacy.mode)
        assertNull(legacy.waitingArea)
        assertNull(legacy.gate)
        assertNull(legacy.seat)
    }

    @Test
    fun `lodging budget weather and packing template mappers output localized Chinese contracts`() {
        val stay = Lodging(
            id = "l1",
            user = "u1",
            name = "洱海民宿",
            type = "bnb",
            checkIn = "2026-12-25",
            checkOut = "2026-12-27",
            location = "大理古城东门",
            createdAt = "",
            updatedAt = "",
        )
        val lodgingCard = stay.toLodgingExtUiModel(
            ChinaTripExtData.Lodging(roomType = "海景大床房", phone = "0872-1234567")
        )
        assertEquals("海景大床房", lodgingCard.roomTypeOrHours)
        assertEquals("0872-1234567", lodgingCard.phoneOrPlatform)

        val budgetUi = TripBudgetSummary(
            totalBudgetCents = 200_000L,
            totalSpentCents = 66_000L,
            byCategory = listOf(TripBudgetCategoryStat(category = "food", spentCents = 66_000L)),
        ).toBudgetSummaryUiModel()
        assertEquals(200_000L, budgetUi.totalBudgetCents)
        assertEquals("餐饮", budgetUi.slices.single().categoryLabel)

        val expenseUi = TripExpense(
            id = "e1",
            title = "野生菌火锅",
            amountCents = 16_800L,
            category = "food",
            spentDate = "2026-12-25",
        ).toExpenseItemUiModel()
        assertEquals("餐饮", expenseUi.categoryLabel)
        assertEquals("2026年12月25日", expenseUi.dateText)

        val weatherUi = ChinaWeather(
            provider = "amap",
            city = "大理市",
            updatedAt = "2026-12-19T14:05:00+08:00",
            live = ChinaWeatherLive(weather = "晴", temperatureC = 17),
            forecasts = (1..6).map { idx ->
                ChinaWeatherForecast("2026-12-2$idx", "周$idx", "晴", "晴", 20, 6)
            },
        ).toCollectionWeatherCardUiModel(outOfRangeTip = "超出 4 天暂无预报")
        assertNotNull(weatherUi)
        assertEquals(4, weatherUi.forecasts.size)
        assertEquals("2026年12月19日 14:05", weatherUi.updatedText)
        assertEquals("超出 4 天暂无预报", weatherUi.outOfRangeTip)

        val tplUi = ChinaPackingTemplate(
            id = "t1",
            name = "证件",
            category = "general",
            items = listOf("身份证"),
        ).toPackingTemplateUiModel()
        assertEquals("通用必带", tplUi.category)
    }
}
