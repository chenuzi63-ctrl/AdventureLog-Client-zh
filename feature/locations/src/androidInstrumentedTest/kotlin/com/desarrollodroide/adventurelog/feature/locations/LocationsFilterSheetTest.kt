package com.desarrollodroide.adventurelog.feature.locations

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import com.desarrollodroide.adventurelog.core.model.SortDirection
import com.desarrollodroide.adventurelog.feature.locations.model.LocationFilters
import com.desarrollodroide.adventurelog.feature.locations.model.VisitedFilter
import com.desarrollodroide.adventurelog.feature.locations.ui.components.LocationsFilterContent
import com.desarrollodroide.adventurelog.feature.locations.viewmodel.LocationsViewModel.CategoriesState
import com.desarrollodroide.adventurelog.feature.ui.theme.ChinaMiuixTheme
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalTestApi::class)
class LocationsFilterSheetTest {

    private fun noCategories() = CategoriesState.Success(emptyList())

    @Test
    fun anUntouchedSheetSaysNothingIsFiltered() = runComposeUiTest {
        setContent {
            ChinaMiuixTheme {
                LocationsFilterContent(
                    filters = LocationFilters(),
                    categoriesState = noCategories(),
                    onFiltersChanged = {},
                    onApply = {},
                    onCancel = {},
                )
            }
        }

        onNodeWithText("未应用筛选条件").assertIsDisplayed()
    }

    @Test
    fun choosingACategoryCountsAsOneFilter() = runComposeUiTest {
        setContent {
            ChinaMiuixTheme {
                LocationsFilterContent(
                    filters = LocationFilters(categoryNames = listOf("Nature")),
                    categoriesState = noCategories(),
                    onFiltersChanged = {},
                    onApply = {},
                    onCancel = {},
                )
            }
        }

        onNodeWithText("已应用 1 个筛选条件").assertIsDisplayed()
    }

    @Test
    fun turningCollectionsOffIsReportedAsFalse() = runComposeUiTest {
        var latest: LocationFilters? = null
        setContent {
            ChinaMiuixTheme {
                LocationsFilterContent(
                    filters = LocationFilters(),
                    categoriesState = noCategories(),
                    onFiltersChanged = { latest = it },
                    onApply = {},
                    onCancel = {},
                )
            }
        }

        onNodeWithText("行程中的地点").performScrollTo()
        onNode(isToggleable() and hasText("行程中的地点")).assertIsOn()
        onNode(isToggleable() and hasText("行程中的地点")).performClick()

        assertEquals(false, latest?.includeCollections)
    }

    @Test
    fun visitStatusAndOrderAreLeftToTheScreen() = runComposeUiTest {
        setContent {
            ChinaMiuixTheme {
                LocationsFilterContent(
                    filters = LocationFilters(visitedFilter = VisitedFilter.VISITED, sortDirection = SortDirection.ASCENDING),
                    categoriesState = noCategories(),
                    onFiltersChanged = {},
                    onApply = {},
                    onCancel = {},
                )
            }
        }

        onAllNodesWithText("计划去").assertCountEquals(0)
        onAllNodesWithText("从新到旧").assertCountEquals(0)
        onNodeWithText("未应用筛选条件").assertIsDisplayed()
    }

    @Test
    fun resettingRestoresTheDefaults() = runComposeUiTest {
        var latest: LocationFilters? = null
        setContent {
            ChinaMiuixTheme {
                LocationsFilterContent(
                    filters = LocationFilters(
                        visitedFilter = VisitedFilter.VISITED,
                        includeCollections = false,
                        sortDirection = SortDirection.ASCENDING,
                    ),
                    categoriesState = noCategories(),
                    onFiltersChanged = { latest = it },
                    onApply = {},
                    onCancel = {},
                )
            }
        }

        onNodeWithContentDescription("重置筛选").performClick()

        assertEquals(
            LocationFilters(visitedFilter = VisitedFilter.VISITED, sortDirection = SortDirection.ASCENDING),
            latest,
        )
        assertEquals(true, latest?.includeCollections)
    }

    @Test
    fun applyAndCancelAreDistinct() = runComposeUiTest {
        var applied = 0
        var cancelled = 0
        setContent {
            ChinaMiuixTheme {
                LocationsFilterContent(
                    filters = LocationFilters(),
                    categoriesState = noCategories(),
                    onFiltersChanged = {},
                    onApply = { applied++ },
                    onCancel = { cancelled++ },
                )
            }
        }

        onNodeWithText("应用").performClick()
        onNodeWithText("取消").performClick()

        assertEquals(1, applied)
        assertEquals(1, cancelled)
    }

    @Test
    fun categoriesThatFailedToLoadOfferARetry() = runComposeUiTest {
        var retries = 0
        setContent {
            ChinaMiuixTheme {
                LocationsFilterContent(
                    filters = LocationFilters(),
                    categoriesState = CategoriesState.Error("无法加载分类"),
                    onFiltersChanged = {},
                    onApply = {},
                    onCancel = {},
                    onRetryLoadCategories = { retries++ },
                )
            }
        }

        onNodeWithText("无法加载分类").assertIsDisplayed()
        onNodeWithText("重试").performClick()
        assertEquals(1, retries)
    }
}
