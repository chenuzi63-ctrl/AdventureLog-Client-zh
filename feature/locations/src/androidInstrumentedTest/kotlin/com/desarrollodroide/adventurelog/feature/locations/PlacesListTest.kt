package com.desarrollodroide.adventurelog.feature.locations

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import com.desarrollodroide.adventurelog.core.model.UserStats
import com.desarrollodroide.adventurelog.core.testing.testLocation
import com.desarrollodroide.adventurelog.feature.locations.model.LocationSortField
import com.desarrollodroide.adventurelog.feature.locations.model.VisitedFilter
import com.desarrollodroide.adventurelog.feature.locations.ui.components.LocationListCard
import com.desarrollodroide.adventurelog.feature.locations.ui.screens.locationsList.PlacesFilterChips
import com.desarrollodroide.adventurelog.feature.locations.ui.screens.locationsList.PlacesView
import com.desarrollodroide.adventurelog.feature.locations.ui.screens.locationsList.PlacesViewToggle
import com.desarrollodroide.adventurelog.feature.locations.ui.screens.locationsList.VisitedFilterGroup
import com.desarrollodroide.adventurelog.feature.locations.ui.screens.locationsList.rememberPlacesView
import com.desarrollodroide.adventurelog.feature.ui.di.LocalImageLoader
import com.desarrollodroide.adventurelog.feature.ui.theme.ChinaMiuixTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import top.yukonga.miuix.kmp.basic.Scaffold

@OptIn(ExperimentalTestApi::class)
class PlacesListTest {

    @Composable
    private fun WithMiuixImages(content: @Composable () -> Unit) {
        val context = LocalContext.current
        ChinaMiuixTheme {
            CompositionLocalProvider(LocalImageLoader provides ImageLoader(context)) {
                Scaffold { content() }
            }
        }
    }

    private val trolltunga = testLocation("故宫博物院", region = "北京市", category = "博物馆")
        .copy(rating = 5.0)

    @Test
    fun aRowSaysWhereWhatAndHowGood() = runComposeUiTest {
        setContent {
            WithMiuixImages {
                LocationListCard(
                    location = trolltunga,
                    onClick = {},
                    onEdit = {},
                    onAddPhoto = {},
                    onDuplicate = {},
                    onShare = {},
                    onManageCollections = {},
                    onDelete = {},
                )
            }
        }

        onNodeWithText("故宫博物院").assertIsDisplayed()
        onNodeWithText("北京市 · 博物馆", useUnmergedTree = true).assertIsDisplayed()
        onNodeWithContentDescription("评分 5 / 5", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun anUnratedPlaceHasNoRating() = runComposeUiTest {
        setContent {
            WithMiuixImages {
                LocationListCard(
                    location = trolltunga.copy(rating = null),
                    onClick = {},
                    onEdit = {},
                    onAddPhoto = {},
                    onDuplicate = {},
                    onShare = {},
                    onManageCollections = {},
                    onDelete = {},
                )
            }
        }

        onNodeWithContentDescription("评分", substring = true, useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun tappingOpensAndTheMenuOffersTheActions() = runComposeUiTest {
        var opened = 0
        setContent {
            WithMiuixImages {
                LocationListCard(
                    location = trolltunga,
                    onClick = { opened++ },
                    onEdit = {},
                    onAddPhoto = {},
                    onDuplicate = {},
                    onShare = {},
                    onManageCollections = {},
                    onDelete = {},
                )
            }
        }

        onNodeWithText("故宫博物院").performClick()
        assertEquals(1, opened)

        onNodeWithContentDescription("更多选项").performClick()
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithText("编辑地点").fetchSemanticsNodes().isNotEmpty() }
        onAllNodesWithText("编辑地点").onFirst().assertExists()
    }

    @Test
    fun aLongPressOffersTheActionsToo() = runComposeUiTest {
        setContent {
            WithMiuixImages {
                LocationListCard(
                    location = trolltunga,
                    onClick = {},
                    onEdit = {},
                    onAddPhoto = {},
                    onDuplicate = {},
                    onShare = {},
                    onManageCollections = {},
                    onDelete = {},
                )
            }
        }

        onNodeWithText("故宫博物院").performTouchInput { longClick() }
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithText("编辑地点").fetchSemanticsNodes().isNotEmpty() }
        onAllNodesWithText("编辑地点").onFirst().assertExists()
    }

    @Test
    fun aLongNameStaysOnOneLine() = runComposeUiTest {
        val long = trolltunga.copy(name = "一个非常非常非常非常非常长而且完整写出来的地点名称测试案例")
        setContent {
            WithMiuixImages {
                Box(Modifier.width(360.dp)) {
                    LocationListCard(
                        location = long,
                        onClick = {},
                        onEdit = {},
                        onAddPhoto = {},
                        onDuplicate = {},
                        onShare = {},
                        onManageCollections = {},
                        onDelete = {},
                    )
                }
            }
        }

        val layouts = mutableListOf<TextLayoutResult>()
        onNodeWithText(long.name, useUnmergedTree = true).fetchSemanticsNode()
            .config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
        assertEquals(1, layouts.first().lineCount)
    }

    @Test
    fun allVisitedPlannedCountTheWholeLibrary() = runComposeUiTest {
        var chosen: VisitedFilter? = null
        setContent {
            ChinaMiuixTheme {
                VisitedFilterGroup(
                    counts = UserStats(locationCount = 22, visitedLocationCount = 17),
                    selected = VisitedFilter.ALL,
                    onSelect = { chosen = it },
                )
            }
        }

        onNodeWithText("全部 22", useUnmergedTree = true).assertIsDisplayed()
        onNodeWithText("已去过 17", useUnmergedTree = true).assertIsDisplayed()
        onNodeWithText("计划去 5", useUnmergedTree = true).assertIsDisplayed()

        onNodeWithText("计划去 5", useUnmergedTree = true).performClick()
        assertEquals(VisitedFilter.NOT_VISITED, chosen)
    }

    @Test
    fun theChosenFilterIsTheCheckedOne() = runComposeUiTest {
        setContent {
            ChinaMiuixTheme {
                VisitedFilterGroup(
                    counts = UserStats(locationCount = 22, visitedLocationCount = 17),
                    selected = VisitedFilter.VISITED,
                    onSelect = {},
                )
            }
        }

        onNodeWithContentDescription("已去过，17 个地点").assertIsOn()
        onNodeWithContentDescription("全部，22 个地点").assertIsOff()
    }

    @Test
    fun withoutCountsTheFiltersStillWork() = runComposeUiTest {
        var chosen: VisitedFilter? = null
        setContent {
            ChinaMiuixTheme {
                VisitedFilterGroup(counts = null, selected = VisitedFilter.ALL, onSelect = { chosen = it })
            }
        }

        onNodeWithText("已去过", useUnmergedTree = true).performClick()
        assertTrue(chosen == VisitedFilter.VISITED)
    }

    @Test
    fun theViewToggleSwitchesBetweenRowsAndPhotos() = runComposeUiTest {
        var chosen: PlacesView? = null
        setContent {
            ChinaMiuixTheme {
                PlacesViewToggle(PlacesView.ROWS, onChange = { chosen = it })
            }
        }

        onNodeWithContentDescription("网格视图").performClick()
        assertEquals(PlacesView.PHOTOS, chosen)
    }

    @Test
    fun theChosenViewIsRememberedNextTime() = runComposeUiTest {
        var shown by mutableStateOf(true)
        setContent {
            WithMiuixImages {
                if (shown) {
                    val (view, onChange) = rememberPlacesView()
                    PlacesViewToggle(view, onChange)
                }
            }
        }
        if (onAllNodesWithContentDescription("列表视图").fetchSemanticsNodes().isNotEmpty()) {
            onNodeWithContentDescription("列表视图").performClick()
        }
        onNodeWithContentDescription("网格视图").performClick()
        onNodeWithContentDescription("列表视图").assertIsDisplayed()

        shown = false
        waitForIdle()
        shown = true
        onNodeWithContentDescription("列表视图").assertIsDisplayed()

        onNodeWithContentDescription("列表视图").performClick()
    }

    @Test
    fun theFilterChipsSayWhatIsOnAndOpenTheSheet() = runComposeUiTest {
        var opened = 0
        setContent {
            ChinaMiuixTheme {
                PlacesFilterChips(
                    sheetFilterCount = 2,
                    categoryNames = listOf("徒步", "城市"),
                    sortField = LocationSortField.RATING,
                    onOpen = { opened++ },
                )
            }
        }

        onNodeWithText("筛选 · 2").assertIsDisplayed()
        onNodeWithText("徒步 +1").assertIsDisplayed()
        onNodeWithText("排序：评分 ↓").performClick()
        assertEquals(1, opened)
    }

    @Test
    fun withNothingChosenTheChipsReadPlain() = runComposeUiTest {
        setContent {
            ChinaMiuixTheme {
                PlacesFilterChips(0, emptyList(), LocationSortField.UPDATED_AT, onOpen = {})
            }
        }

        onNodeWithText("筛选").assertIsDisplayed()
        onNodeWithText("分类").assertIsDisplayed()
        onNodeWithText("排序：最近更新 ↓").assertIsDisplayed()
    }
}
