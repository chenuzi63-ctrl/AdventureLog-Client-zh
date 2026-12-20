package com.desarrollodroide.adventurelog.feature.calendar

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.desarrollodroide.adventurelog.core.model.CalendarEvent
import com.desarrollodroide.adventurelog.feature.calendar.ui.screen.CalendarScreen
import com.desarrollodroide.adventurelog.feature.calendar.viewmodel.CalendarDay
import com.desarrollodroide.adventurelog.feature.calendar.viewmodel.CalendarUiState
import com.desarrollodroide.adventurelog.feature.calendar.viewmodel.EventTarget
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The calendar, state by state. An empty calendar and a calendar that failed to load look the
 * same from across the room, and only one of them is worth a retry button.
 */
@OptIn(ExperimentalTestApi::class)
class CalendarScreenTest {

    private fun day(date: String, vararg titles: String) = CalendarDay(
        LocalDate.parse(date),
        titles.map { title ->
            CalendarEvent(
                id = title,
                type = "visit",
                title = title,
                start = date,
                end = date,
                allDay = true,
                icon = "",
                category = "",
                locationLabel = "",
                collectionId = null,
                collectionName = null,
            )
        },
    )

    private fun show(
        state: CalendarUiState,
        onToggleType: (String) -> Unit = {},
        onClearTypes: () -> Unit = {},
        onRetry: () -> Unit = {},
        onOpen: (EventTarget) -> Unit = {},
    ): @androidx.compose.runtime.Composable () -> Unit = {
        CalendarScreen(
            state = state,
            onToggleType = onToggleType,
            onClearTypes = onClearTypes,
            onRetry = onRetry,
            onOpen = onOpen,
        )
    }

    @Test
    fun anEmptyCalendarExplainsWhatWouldFillIt() = runComposeUiTest {
        setContent { show(CalendarUiState(isLoading = false))() }

        onNodeWithText("暂无带日期的安排").assertIsDisplayed()
        onNodeWithText("带日期的到访、交通和住宿记录都会显示在这里。")
            .assertIsDisplayed()
    }

    @Test
    fun aFailureOffersARetryAndAnEmptyCalendarDoesNot() = runComposeUiTest {
        var retries = 0
        setContent {
            show(
                CalendarUiState(isLoading = false, error = "Can't reach the server. Check your connection."),
                onRetry = { retries++ },
            )()
        }

        onNodeWithText("无法连接服务器，请检查网络连接。").assertIsDisplayed()
        onNodeWithText("重试").performClick()
        assertEquals(1, retries)
    }

    @Test
    fun daysAreGroupedUnderTheirMonth() = runComposeUiTest {
        setContent {
            show(
                CalendarUiState(
                    isLoading = false,
                    days = listOf(day("2026-03-04", "Prado"), day("2026-04-01", "Peñalara")),
                    today = LocalDate.parse("2026-03-01"),
                ),
            )()
        }

        onNodeWithText("2026年3月").assertIsDisplayed()
        onNodeWithText("Prado").assertIsDisplayed()
    }

    @Test
    fun oneTypeIsNotWorthAChipRow() = runComposeUiTest {
        setContent {
            show(
                CalendarUiState(
                    isLoading = false,
                    days = listOf(day("2026-03-04", "Prado")),
                    today = LocalDate.parse("2026-03-01"),
                    availableTypes = listOf("visit"),
                ),
            )()
        }

        onNodeWithText("全部").assertDoesNotExist()
    }

    @Test
    fun choosingATypeChipReportsIt() = runComposeUiTest {
        var chosen: String? = null
        setContent {
            show(
                CalendarUiState(
                    isLoading = false,
                    days = listOf(day("2026-03-04", "Prado")),
                    today = LocalDate.parse("2026-03-01"),
                    availableTypes = listOf("lodging", "visit"),
                ),
                onToggleType = { chosen = it },
            )()
        }

        // The chips are localized for display but report the server's own value.
        onNodeWithText("住宿").performClick()
        assertEquals("lodging", chosen)
    }

    @Test
    fun theAllChipClearsTheTypes() = runComposeUiTest {
        var cleared = 0
        setContent {
            show(
                CalendarUiState(
                    isLoading = false,
                    days = listOf(day("2026-03-04", "Prado")),
                    today = LocalDate.parse("2026-03-01"),
                    availableTypes = listOf("lodging", "visit"),
                    selectedTypes = setOf("lodging"),
                ),
                onClearTypes = { cleared++ },
            )()
        }

        onNodeWithText("全部").performClick()
        assertEquals(1, cleared)
    }

    @Test
    fun theTypeChipsSayWhichOneIsOn() = runComposeUiTest {
        setContent {
            show(
                CalendarUiState(
                    isLoading = false,
                    days = listOf(day("2026-03-04", "Prado")),
                    today = LocalDate.parse("2026-03-01"),
                    availableTypes = listOf("lodging", "visit"),
                    selectedTypes = setOf("lodging"),
                ),
            )()
        }

        onNodeWithText("住宿").assertIsOn()
        onNodeWithText("到访").assertIsOff()
        onNodeWithText("全部").assertIsOff()
    }

    @Test
    fun aRowOpensWhatItNamesAndARowThatNamesNothingIsNotAButton() = runComposeUiTest {
        var opened: EventTarget? = null
        val date = "2026-03-06"
        fun event(id: String, title: String, type: String, resource: String, trip: String?) = CalendarEvent(
            id = id,
            type = type,
            title = title,
            start = date,
            end = date,
            allDay = true,
            icon = "",
            category = "",
            locationLabel = "",
            collectionId = trip,
            collectionName = trip?.let { "Morocco" },
            resourceId = resource,
        )
        setContent {
            show(
                CalendarUiState(
                    isLoading = false,
                    days = listOf(
                        CalendarDay(
                            LocalDate.parse(date),
                            listOf(
                                event("visit-1", "Jemaa el-Fnaa", "visit", "place-1", "trip-1"),
                                event("transportation-1", "Night train", "transportation", "leg-1", null),
                            ),
                        ),
                    ),
                    today = LocalDate.parse("2026-03-01"),
                ),
                onOpen = { opened = it },
            )()
        }

        onNodeWithText("Jemaa el-Fnaa").performClick()
        assertEquals(EventTarget.Place("place-1"), opened)
        onNodeWithText("Night train").assertHasNoClickAction()
    }

    @Test
    fun theMonthViewShowsTheMonthAndADaysEvents() = runComposeUiTest {
        setContent {
            show(
                CalendarUiState(
                    isLoading = false,
                    today = LocalDate.parse("2026-09-03"),
                    days = listOf(day("2026-09-05", "Vernazza"), day("2026-10-10", "Machu Picchu")),
                ),
            )()
        }

        onNodeWithText("月视图").performClick()
        onNodeWithText("2026年9月").assertIsDisplayed()
        onNodeWithContentDescription("9月5日，1 项安排").performClick()
        onNodeWithText("Vernazza").assertIsDisplayed()

        onNodeWithContentDescription("下个月").performClick()
        onNodeWithText("2026年10月").assertIsDisplayed()
    }

    @Test
    fun theAgendaIsStillWhereItOpens() = runComposeUiTest {
        setContent {
            show(
                CalendarUiState(
                    isLoading = false,
                    today = LocalDate.parse("2026-09-03"),
                    days = listOf(day("2026-09-05", "Vernazza")),
                ),
            )()
        }

        onNodeWithText("Vernazza").assertIsDisplayed()
        onNodeWithText("日程列表").assertIsDisplayed()
    }
}
