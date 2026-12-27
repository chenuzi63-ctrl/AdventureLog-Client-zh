package com.desarrollodroide.adventurelog.feature.home.ui.screen

import com.desarrollodroide.adventurelog.core.data.local.LocalCollectionRecord
import com.desarrollodroide.adventurelog.core.data.local.LocalCurrentWeather
import com.desarrollodroide.adventurelog.core.data.local.LocalFootprintStats
import com.desarrollodroide.adventurelog.core.data.local.LocalHomeDashboardSnapshot
import com.desarrollodroide.adventurelog.core.data.local.LocalWeatherForecast
import com.desarrollodroide.adventurelog.core.data.local.LocalWeatherForecastDay
import com.desarrollodroide.adventurelog.core.data.local.WeatherSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LocalShellStateTest {
    @Test
    fun retryOpensAgainAfterFailure() = runTest {
        var calls = 0
        val states = flowOf(0, 1).storageStates {
            if (++calls == 1) error("unavailable")
        }.toList()
        assertEquals(
            listOf(
                LocalStorageState.Opening, LocalStorageState.Unavailable,
                LocalStorageState.Opening, LocalStorageState.Ready,
            ),
            states,
        )
    }

    @Test
    fun cancellationIsNotAStorageError() = runTest {
        assertFailsWith<CancellationException> {
            flowOf(0).storageStates { throw CancellationException() }.toList()
        }
    }

    @Test
    fun dashboardKeepsRecentOrderAndDistinctCountsAcrossUpdates() = runTest {
        val snapshot = LocalHomeDashboardSnapshot(
            12, 8, 5, 4, 1,
            listOf(
                LocalCollectionRecord("b", "杭州", createdAt = 2, updatedAt = 2),
                LocalCollectionRecord("a", "苏州", createdAt = 1, updatedAt = 1),
            ),
            LocalFootprintStats(20, 2, 3, 6, 7, 0, 0),
        )
        val states = flowOf(snapshot, snapshot.copy(totalCollections = 0, recentCollections = emptyList()))
            .dashboardStates().toList()
        assertEquals(
            DashboardState.Content(
                locations = 12,
                visited = 8,
                trips = 5,
                provinces = 2,
                cities = 3,
                recent = listOf("杭州", "苏州"),
                recentTrips = listOf(
                    LocalHomeTripSummary(id = "b", name = "杭州"),
                    LocalHomeTripSummary(id = "a", name = "苏州"),
                ),
            ),
            states.first(),
        )
        assertEquals(DashboardState.Content(12, 8, 0, 2, 3, emptyList(), emptyList()), states.last())
    }

    @Test
    fun failedQueryDoesNotLookLikeAnEmptyDashboard() = runTest {
        val states = flow<LocalHomeDashboardSnapshot> { error("read") }.dashboardStates().toList()
        assertEquals(DashboardState.Failed, states.single())
    }

    @Test
    fun resolveWeatherTargetFallsBackToBeijingReferenceWhenNoValidCoordinates() {
        val emptyTarget = resolveHomeWeatherTarget(emptyList())
        assertEquals(DEFAULT_WEATHER_LATITUDE, emptyTarget.latitude)
        assertEquals(DEFAULT_WEATHER_LONGITUDE, emptyTarget.longitude)
        assertEquals("北京", emptyTarget.label)
        assertTrue(emptyTarget.isDefaultReference)
        assertEquals("北京 · 默认参考", formatWeatherLocationHeader(emptyTarget))

        val invalidOnly = resolveHomeWeatherTarget(
            listOf(
                LocalWeatherCoordinateCandidate("无坐标地点", null, null, null),
                LocalWeatherCoordinateCandidate("非法坐标", Double.NaN, 120.0, null),
                LocalWeatherCoordinateCandidate("越界坐标", 95.0, 120.0, null),
            ),
        )
        assertTrue(invalidOnly.isDefaultReference)
        assertEquals(DEFAULT_WEATHER_LATITUDE, invalidOnly.latitude)
    }

    @Test
    fun resolveWeatherTargetPicksMostRecentValidLocalLocation() {
        val target = resolveHomeWeatherTarget(
            listOf(
                LocalWeatherCoordinateCandidate("无坐标笔记", null, null, null),
                LocalWeatherCoordinateCandidate("西湖", 30.2429, 120.1487, "330106"),
                LocalWeatherCoordinateCandidate("外滩", 31.2397, 121.4905, "310101"),
            ),
        )
        assertFalse(target.isDefaultReference)
        assertEquals("西湖", target.label)
        assertEquals(30.2429, target.latitude)
        assertEquals(120.1487, target.longitude)
        assertEquals("330106", target.adcode)
        assertEquals("西湖 · 杭州市", formatWeatherLocationHeader(target, resolvedCity = "杭州市"))
    }

    @Test
    fun weatherStateMachineEmitsLoadingThenSuccessWithTruncatedForecast() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val target = HomeWeatherTarget(30.2429, 120.1487, "330106", "西湖", isDefaultReference = false)
        val current = LocalCurrentWeather(
            temperatureC = 22.6,
            conditionText = "晴",
            humidityPercent = 55,
            source = WeatherSource.OPEN_METEO,
            fetchedAtEpochMs = 1_000L,
        )
        val forecast = LocalWeatherForecast(
            days = listOf(
                LocalWeatherForecastDay("2026-12-27", "晴", tempMinC = 10.0, tempMaxC = 22.0),
                LocalWeatherForecastDay("2026-12-28", "多云", tempMinC = 11.0, tempMaxC = 20.0),
                LocalWeatherForecastDay("2026-12-29", "小雨", tempMinC = 9.0, tempMaxC = 17.0),
                LocalWeatherForecastDay("2026-12-30", "阴", tempMinC = 8.0, tempMaxC = 16.0),
            ),
            source = WeatherSource.OPEN_METEO,
            fetchedAtEpochMs = 1_000L,
        )

        val states = flowOf(HomeWeatherRequest(triggerId = 0, forceRefresh = false)).homeWeatherStates(
            ioDispatcher = dispatcher,
            resolveTarget = { target },
            fetchCurrent = { _, force ->
                assertFalse(force)
                Result.success(current)
            },
            fetchForecast = { _, _ -> Result.success(forecast) },
        ).toList()

        assertEquals(2, states.size)
        assertEquals(HomeWeatherState.Loading, states[0])
        val content = states[1] as HomeWeatherState.Content
        assertEquals(target, content.target)
        assertEquals(current, content.current)
        assertEquals(3, content.forecastDays.size)
        assertEquals("Open-Meteo 免配置", weatherSourceLabel(content.current.source))
        assertEquals("高德增强", weatherSourceLabel(WeatherSource.AMAP))
        assertEquals("23°C", formatTemperatureC(content.current.temperatureC))
        assertEquals("12-27 · 晴 · 10° / 22°", formatForecastDaySummary(content.forecastDays.first()))
    }

    @Test
    fun weatherStateMachineFallsBackToOfflineAndRecoversOnForceRefresh() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val target = resolveHomeWeatherTarget(emptyList())
        val recovered = LocalCurrentWeather(
            temperatureC = 6.0,
            conditionText = "多云",
            city = "北京市",
            source = WeatherSource.AMAP,
            fetchedAtEpochMs = 2_000L,
        )
        val observedForceFlags = mutableListOf<Boolean>()
        var attempts = 0

        val states = flowOf(
            HomeWeatherRequest(triggerId = 0, forceRefresh = false),
            HomeWeatherRequest(triggerId = 1, forceRefresh = true),
        ).homeWeatherStates(
            ioDispatcher = dispatcher,
            resolveTarget = { target },
            fetchCurrent = { _, force ->
                observedForceFlags += force
                if (++attempts == 1) Result.failure(IllegalStateException("airplane mode"))
                else Result.success(recovered)
            },
            fetchForecast = { _, _ -> Result.failure(IllegalStateException("forecast unavailable")) },
        ).toList()

        assertEquals(listOf(false, true), observedForceFlags)
        assertEquals(
            listOf(
                HomeWeatherState.Loading,
                HomeWeatherState.Offline(target),
                HomeWeatherState.Loading,
                HomeWeatherState.Content(target = target, current = recovered, forecastDays = emptyList()),
            ),
            states,
        )
    }

    @Test
    fun weatherStateMachinePropagatesCancellation() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        assertFailsWith<CancellationException> {
            flowOf(HomeWeatherRequest()).homeWeatherStates(
                ioDispatcher = dispatcher,
                resolveTarget = { throw CancellationException("cancelled") },
                fetchCurrent = { _, _ -> error("unreachable") },
                fetchForecast = { _, _ -> error("unreachable") },
            ).toList()
        }
    }

    @Test
    fun featuredTripPrefersInProgressThenSoonestUpcomingAndFormatsDates() {
        val day = 86_400_000L
        val dec27Utc = 20_814L * day // 2026-12-27 UTC
        val pastTrip = LocalHomeTripSummary("t-past", "秋天行", startDateMillis = dec27Utc - 10 * day, endDateMillis = dec27Utc - 8 * day)
        val laterUpcoming = LocalHomeTripSummary("t-later", "春节海南", startDateMillis = dec27Utc + 12 * day, endDateMillis = dec27Utc + 18 * day)
        val soonUpcoming = LocalHomeTripSummary("t-soon", "元旦川西", startDateMillis = dec27Utc + 3 * day, endDateMillis = dec27Utc + 5 * day)
        val ongoingTrip = LocalHomeTripSummary("t-now", "云南慢行", startDateMillis = dec27Utc - 1 * day, endDateMillis = dec27Utc + 2 * day)

        val pickedUpcoming = selectFeaturedHomeTrip(listOf(pastTrip, laterUpcoming, soonUpcoming), dec27Utc, zoneOffsetMillis = 0L)
        assertEquals("t-soon", pickedUpcoming?.id)
        assertEquals("下一趟行程 · 3天后出发", formatLocalTripCountdownPill(soonUpcoming, dec27Utc, zoneOffsetMillis = 0L))
        assertEquals("还有 3 天", formatLocalTripStatusBadge(soonUpcoming, dec27Utc, zoneOffsetMillis = 0L))

        val pickedOngoing = selectFeaturedHomeTrip(listOf(laterUpcoming, ongoingTrip, soonUpcoming), dec27Utc, zoneOffsetMillis = 0L)
        assertEquals("t-now", pickedOngoing?.id)
        assertEquals("旅程进行中 · 第 2 天", formatLocalTripCountdownPill(ongoingTrip, dec27Utc, zoneOffsetMillis = 0L))
        assertEquals("2026年12月26日 至 2026年12月29日", formatLocalTripDateRange(ongoingTrip.startDateMillis, ongoingTrip.endDateMillis, zoneOffsetMillis = 0L))
    }

    @Test
    fun nonFiniteTemperaturesDegradeSafelyWithoutCrashing() {
        assertEquals("--°", formatTemperatureC(Double.NaN))
        assertEquals("--°", formatTemperatureC(Double.POSITIVE_INFINITY))
        assertEquals("--°", formatTemperatureC(Double.NEGATIVE_INFINITY))

        assertEquals("--°", formatForecastTempRange(Double.NaN, Double.POSITIVE_INFINITY))
        assertEquals("--°", formatForecastTempRange(null, null))
        assertEquals("20°", formatForecastTempRange(Double.NaN, 19.6))
        assertEquals("8°", formatForecastTempRange(8.2, Double.NEGATIVE_INFINITY))

        val corruptedDay = LocalWeatherForecastDay(
            date = "2026-12-28",
            conditionText = "晴",
            tempMinC = Double.NaN,
            tempMaxC = Double.POSITIVE_INFINITY,
        )
        assertEquals("12-28 · 晴 · --°", formatForecastDaySummary(corruptedDay))
    }

    @Test
    fun countdownUpdatesAcrossMidnightBoundary() {
        val day = 86_400_000L
        val beforeMidnight = 20_814L * day + (23 * 3600 + 59 * 60) * 1000L
        val afterMidnight = 20_815L * day + 60_000L
        val trip = LocalHomeTripSummary("t-ny", "跨年行", startDateMillis = 20_816L * day, endDateMillis = 20_818L * day)

        assertEquals("下一趟行程 · 2天后出发", formatLocalTripCountdownPill(trip, beforeMidnight, zoneOffsetMillis = 0L))
        assertEquals("下一趟行程 · 明天出发", formatLocalTripCountdownPill(trip, afterMidnight, zoneOffsetMillis = 0L))
        assertEquals("明天出发", formatLocalTripStatusBadge(trip, afterMidnight, zoneOffsetMillis = 0L))
    }
}
