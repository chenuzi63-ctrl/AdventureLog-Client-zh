package com.desarrollodroide.adventurelog.feature.map

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import coil3.ImageLoader
import com.desarrollodroide.adventurelog.core.testing.testLocation
import com.desarrollodroide.adventurelog.feature.map.ui.components.MapPlaceCard
import com.desarrollodroide.adventurelog.feature.map.ui.components.MapVisibility
import com.desarrollodroide.adventurelog.feature.map.ui.components.MapVisibilityGroup
import com.desarrollodroide.adventurelog.feature.ui.di.LocalImageLoader
import com.desarrollodroide.adventurelog.feature.ui.theme.ChinaMiuixTheme
import org.junit.Assert.assertEquals
import org.junit.Test

/** The controls floating over the map, and the card a tapped pin opens. */
@OptIn(ExperimentalTestApi::class)
class MapControlsTest {

    @Composable
    private fun WithImages(content: @Composable () -> Unit) {
        val context = LocalContext.current
        ChinaMiuixTheme {
            CompositionLocalProvider(LocalImageLoader provides ImageLoader(context)) { content() }
        }
    }

    @Test
    fun theGroupCountsAndChooses() = runComposeUiTest {
        var chosen: MapVisibility? = null
        setContent {
            ChinaMiuixTheme {
                MapVisibilityGroup(
                    visitedCount = 10,
                    plannedCount = 12,
                    selected = MapVisibility.ALL,
                    onSelect = { chosen = it },
                )
            }
        }

        onNodeWithText("全部 22", useUnmergedTree = true).assertIsDisplayed()
        onNodeWithText("已去过 10", useUnmergedTree = true).assertIsDisplayed()
        onNodeWithContentDescription("全部，22 个地点").assertIsOn()

        onNodeWithText("计划去 12", useUnmergedTree = true).performClick()
        assertEquals(MapVisibility.PLANNED, chosen)
    }

    @Test
    fun aTappedPinShowsItsCardWhichOpensThePlace() = runComposeUiTest {
        var opened = 0
        var directions = 0
        val place = testLocation("西湖风景区", region = "浙江省", category = "General", isVisited = true)
            .copy(rating = 5.0)
        setContent {
            WithImages {
                MapPlaceCard(place, onOpen = { opened++ }, onDirections = { directions++ }, onDismiss = {})
            }
        }

        onNodeWithText("西湖风景区").assertIsDisplayed()
        onNodeWithText("浙江省 · 通用", useUnmergedTree = true).assertIsDisplayed()
        onNodeWithText("打开").performClick()
        onNodeWithText("导航路线").performClick()
        assertEquals(listOf(1, 1), listOf(opened, directions))
    }
}
