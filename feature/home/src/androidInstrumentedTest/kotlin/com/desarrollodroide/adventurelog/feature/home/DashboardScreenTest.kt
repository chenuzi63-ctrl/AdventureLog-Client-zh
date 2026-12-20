package com.desarrollodroide.adventurelog.feature.home

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import com.desarrollodroide.adventurelog.core.model.ChinaBudgetSummary
import com.desarrollodroide.adventurelog.core.model.ChinaFootprintSummary
import com.desarrollodroide.adventurelog.core.model.ChinaHomeDashboard
import com.desarrollodroide.adventurelog.core.model.ChinaNextTripSummary
import com.desarrollodroide.adventurelog.core.model.ChinaWeather
import com.desarrollodroide.adventurelog.core.model.ChinaWeatherLive
import com.desarrollodroide.adventurelog.feature.home.model.HomeUiState
import com.desarrollodroide.adventurelog.feature.home.ui.screen.DashboardScreen
import org.junit.Assert.assertEquals
import org.junit.Test

/** 直接驱动无状态 Miuix 首页，验证中文四态和原有跳转回调。 */
class DashboardScreenTest {

    private val trip = ChinaNextTripSummary(
        tripId = "trip-1",
        title = "云南行",
        destination = "大理",
        startDate = "2026-09-05",
        endDate = "2026-09-09",
        status = "upcoming",
        daysOffset = 8,
        checklistDone = 2,
        checklistTotal = 6,
    )

    private val dashboard = ChinaHomeDashboard(
        nextTrip = trip,
        footprintSummary = ChinaFootprintSummary(
            visitedProvinces = 3,
            visitedCities = 8,
            visitedLocations = 25,
            totalLocations = 6,
        ),
    )

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun loadingStateShowsNoTripContent() = runComposeUiTest {
        setContent { WithAppLocals { DashboardScreen(homeUiState = HomeUiState.Loading) } }
        onNodeWithText("云南行").assertDoesNotExist()
        onNodeWithText("正在整理你的旅行信息").assertIsDisplayed()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun errorStateOffersChineseRetry() = runComposeUiTest {
        var retries = 0
        setContent {
            WithAppLocals {
                DashboardScreen(
                    homeUiState = HomeUiState.Error("首页暂时无法加载，请稍后重试。"),
                    onRetry = { retries++ },
                )
            }
        }

        onNodeWithText("首页暂时无法加载，请稍后重试。").assertIsDisplayed()
        onNodeWithText("重试").performClick()
        assertEquals(1, retries)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun futureTripShowsCountdownAndOpensOriginalTripRoute() = runComposeUiTest {
        var openedId: String? = null
        setContent {
            WithAppLocals {
                DashboardScreen(
                    homeUiState = HomeUiState.Success(dashboard = dashboard),
                    firstName = "小林",
                    onTripClick = { openedId = it.id },
                )
            }
        }

        onNodeWithText("你好，小林").assertIsDisplayed()
        onNodeWithText("下一趟行程 · 8天后出发").assertIsDisplayed()
        onNodeWithText("云南行 · 大理").assertIsDisplayed()
        onNodeWithText("还有 8 天").assertIsDisplayed()
        onNodeWithText("云南行").performClick()
        assertEquals("trip-1", openedId)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun tripUnderWayShowsCurrentDay() = runComposeUiTest {
        val current = dashboard.copy(nextTrip = trip.copy(status = "in_progress", daysOffset = 3))
        setContent { WithAppLocals { DashboardScreen(homeUiState = HomeUiState.Success(dashboard = current)) } }
        onNodeWithText("进行中 · 第 3 天").assertIsDisplayed()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun noTripShowsEmptyStateAndCreateAction() = runComposeUiTest {
        var creates = 0
        setContent {
            WithAppLocals {
                DashboardScreen(
                    homeUiState = HomeUiState.Success(dashboard = ChinaHomeDashboard()),
                    onAddCollection = { creates++ },
                )
            }
        }

        onNodeWithText("你好，旅行者").assertIsDisplayed()
        onNodeWithText("每一次出发，都值得记录").assertIsDisplayed()
        onNodeWithText("还没有下一趟行程").assertIsDisplayed()
        onNodeWithText("创建行程").performClick()
        assertEquals(1, creates)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun offlineNoticeOnlyAppearsForSnapshotFallback() = runComposeUiTest {
        setContent {
            WithAppLocals {
                DashboardScreen(
                    homeUiState = HomeUiState.Success(dashboard = dashboard, isOfflineSnapshot = true),
                )
            }
        }
        onNodeWithText("当前处于离线状态，展示最近保存的旅行快照。").assertIsDisplayed()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun weatherFailureKeepsDashboardAndOffersLocalRetry() = runComposeUiTest {
        var refreshes = 0
        setContent {
            WithAppLocals {
                DashboardScreen(
                    homeUiState = HomeUiState.Success(dashboard = dashboard, weatherLoadFailed = true),
                    onRefreshWeather = { refreshes++ },
                )
            }
        }

        onNodeWithText("云南行").assertExists()
        onNodeWithText("天气暂时不可用，首页其他内容不受影响。").performScrollTo().assertIsDisplayed()
        onNodeWithText("重试天气").performClick()
        assertEquals(1, refreshes)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun weatherCardRefreshIsWired() = runComposeUiTest {
        var refreshes = 0
        val weather = ChinaWeather(
            provider = "amap",
            city = "大理",
            live = ChinaWeatherLive(weather = "晴", temperatureC = 18),
        )
        setContent {
            WithAppLocals {
                DashboardScreen(
                    homeUiState = HomeUiState.Success(dashboard = dashboard, weather = weather),
                    onRefreshWeather = { refreshes++ },
                )
            }
        }

        onNodeWithContentDescription("刷新天气").performScrollTo().performClick()
        assertEquals(1, refreshes)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun footprintCardReusesWorldNavigation() = runComposeUiTest {
        var opened = 0
        setContent {
            WithAppLocals {
                DashboardScreen(
                    homeUiState = HomeUiState.Success(dashboard = dashboard),
                    onSeeWorld = { opened++ },
                )
            }
        }

        onNodeWithText("中国足迹").performScrollTo().performClick()
        assertEquals(1, opened)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun budgetCardIsHiddenWithoutBudget() = runComposeUiTest {
        setContent { WithAppLocals { DashboardScreen(homeUiState = HomeUiState.Success(dashboard = dashboard)) } }
        onNodeWithText("行程预算").assertDoesNotExist()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun budgetCardAppearsWhenAggregateContainsBudget() = runComposeUiTest {
        val withBudget = dashboard.copy(
            budgetSummary = ChinaBudgetSummary(tripId = "trip-1", totalBudgetCents = 500000, totalSpentCents = 120000),
        )
        setContent { WithAppLocals { DashboardScreen(homeUiState = HomeUiState.Success(dashboard = withBudget)) } }
        onNodeWithText("行程预算").performScrollTo().assertIsDisplayed()
    }
}
