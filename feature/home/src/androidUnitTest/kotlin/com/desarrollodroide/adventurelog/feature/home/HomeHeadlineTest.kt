package com.desarrollodroide.adventurelog.feature.home

import com.desarrollodroide.adventurelog.core.model.ChinaNextTripSummary
import com.desarrollodroide.adventurelog.core.model.ChinaWeather
import com.desarrollodroide.adventurelog.core.model.ChinaWeatherForecast
import com.desarrollodroide.adventurelog.core.model.ChinaWeatherLive
import com.desarrollodroide.adventurelog.feature.home.ui.screen.dateRangeText
import com.desarrollodroide.adventurelog.feature.home.ui.screen.homeGreeting
import com.desarrollodroide.adventurelog.feature.home.ui.screen.homeSubtitle
import com.desarrollodroide.adventurelog.feature.home.ui.screen.statusBadgeText
import com.desarrollodroide.adventurelog.feature.home.ui.screen.toCardUiModel
import com.desarrollodroide.adventurelog.feature.home.ui.screen.toWeatherCardUiModelOrNull
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** 首页问候、倒计时与组件数据映射测试。 */
class HomeHeadlineTest {

    private fun trip(status: String = "upcoming", days: Int = 8) = ChinaNextTripSummary(
        tripId = "trip-1",
        title = "云南行",
        destination = "大理",
        startDate = "2026-09-05",
        endDate = "2026-09-09",
        status = status,
        daysOffset = days,
        checklistDone = 2,
        checklistTotal = 6,
    )

    @Test
    fun `future trip counts down in Chinese`() {
        assertEquals("还有 8 天", trip().statusBadgeText())
        assertEquals("下一趟行程还有 8 天", homeSubtitle(trip()))
        assertEquals("明天出发", trip(days = 1).statusBadgeText())
        assertEquals("今天出发", trip(days = 0).statusBadgeText())
    }

    @Test
    fun `trip under way reports its current day`() {
        val current = trip(status = "in_progress", days = 3)
        assertEquals("进行中 · 第 3 天", current.statusBadgeText())
        assertEquals("正在云南行 · 旅程第 3 天", homeSubtitle(current))
        assertEquals("进行中 · 第 1 天", trip(status = "in_progress", days = 0).statusBadgeText())
    }

    @Test
    fun `no trip and missing name have restrained empty copy`() {
        assertEquals("你好，旅行者", homeGreeting(null))
        assertEquals("你好，旅行者", homeGreeting(" "))
        assertEquals("你好，小林", homeGreeting("小林"))
        assertEquals("每一次出发，都值得记录", homeSubtitle(null))
    }

    @Test
    fun `trip card maps server fields without recalculating dates`() {
        val model = trip().toCardUiModel(weather = null)
        assertEquals("trip-1", model.tripId)
        assertEquals("大理", model.destination)
        assertEquals("2026年9月5日 至 2026年9月9日", model.dateRangeText)
        assertEquals(2, model.checklistDone)
        assertEquals(6, model.checklistTotal)
        assertNull(model.weatherSummary)
        assertEquals("日期待定", dateRangeText(null, null))
    }

    @Test
    fun `weather mapping provides live data and at most four forecasts`() {
        val weather = ChinaWeather(
            provider = "amap",
            city = "大理",
            updatedAt = "2026-12-18T09:30:00+08:00",
            live = ChinaWeatherLive(weather = "晴", temperatureC = 18, humidityPct = 45),
            forecasts = (1..5).map { day ->
                ChinaWeatherForecast(
                    date = "2026-12-$day",
                    week = "5",
                    dayWeather = "晴",
                    highC = 20,
                    lowC = 10,
                )
            },
        )

        val model = weather.toWeatherCardUiModelOrNull()!!
        assertEquals(18, model.currentTempC)
        assertEquals("晴", model.currentWeather)
        assertEquals(4, model.forecasts.size)
        assertEquals("周五", model.forecasts.first().week)
        assertEquals("2026年12月18日 09:30", model.updatedText)
    }

    @Test
    fun `incomplete weather is not coerced to zero degrees`() {
        assertNull(ChinaWeather(provider = "amap", city = "大理").toWeatherCardUiModelOrNull())
    }
}
