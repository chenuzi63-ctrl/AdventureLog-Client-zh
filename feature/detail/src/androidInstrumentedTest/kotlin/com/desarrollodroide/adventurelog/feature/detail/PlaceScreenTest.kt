package com.desarrollodroide.adventurelog.feature.detail

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import coil3.ImageLoader
import com.desarrollodroide.adventurelog.core.model.TripStatus
import com.desarrollodroide.adventurelog.core.model.UltraSlimCollection
import com.desarrollodroide.adventurelog.core.testing.testLocation
import com.desarrollodroide.adventurelog.core.testing.testVisit
import com.desarrollodroide.adventurelog.feature.detail.ui.components.PlaceActionsToolbar
import com.desarrollodroide.adventurelog.feature.detail.ui.screen.AdventureDetailScreen
import com.desarrollodroide.adventurelog.feature.ui.di.LocalImageLoader
import com.desarrollodroide.adventurelog.feature.ui.theme.ChinaMiuixTheme
import org.junit.Assert.assertEquals
import org.junit.Test

/** 地点详情页 Miuix 0.9.4 UI 渲染与核心交互验证测试。 */
@OptIn(ExperimentalTestApi::class)
class PlaceScreenTest {

    @Composable
    private fun WithImages(content: @Composable () -> Unit) {
        val context = LocalContext.current
        ChinaMiuixTheme {
            CompositionLocalProvider(LocalImageLoader provides ImageLoader(context)) { content() }
        }
    }

    private val fjords = UltraSlimCollection(
        id = "c1", name = "Fjords", description = "", isPublic = false, isArchived = false,
        createdAt = "", updatedAt = "", startDate = "2026-07-03", endDate = "2026-07-11",
        adventureCount = 3, featuredImage = null, link = null, status = TripStatus.COMPLETED,
    )

    private val trolltunga = testLocation(
        "Trolltunga",
        isVisited = true,
        category = "Hiking",
        region = "Vestland",
        country = "Norway",
        visits = listOf(testVisit("v1", "2026-07-06")),
    ).copy(rating = 5.0, link = "https://example.org/trolltunga")

    @Test
    fun theHeaderSaysWhatWhereAndHowGood() = runComposeUiTest {
        setContent {
            WithImages {
                AdventureDetailScreen(location = trolltunga, onBackClick = {}, onOpenMap = { _, _ -> }, onOpenLink = {})
            }
        }

        onNodeWithText("Trolltunga").assertIsDisplayed()
        onNodeWithText("Hiking").assertIsDisplayed()
        onNodeWithText("已去过").assertIsDisplayed()
        onNodeWithText("Vestland, Norway").assertIsDisplayed()
        onNodeWithContentDescription("评分 5 / 5").assertIsDisplayed()
    }

    @Test
    fun theFactsStripOpensTheTrip() = runComposeUiTest {
        var opened: UltraSlimCollection? = null
        setContent {
            WithImages {
                AdventureDetailScreen(
                    location = trolltunga,
                    collections = listOf(fjords),
                    onBackClick = {},
                    onOpenMap = { _, _ -> },
                    onOpenLink = {},
                    onCollectionClick = { opened = it },
                )
            }
        }

        onNodeWithText("26年7月6日", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        onNodeWithContentDescription("行程：Fjords").performScrollTo().performClick()
        assertEquals("Fjords", opened?.name)
    }

    @Test
    fun theToolbarOpensMapsTheWebsiteAndTheEditor() = runComposeUiTest {
        var maps = 0
        var sites = 0
        var edits = 0
        setContent {
            ChinaMiuixTheme {
                PlaceActionsToolbar(onOpenMaps = { maps++ }, onOpenWebsite = { sites++ }, onEdit = { edits++ })
            }
        }

        onNodeWithContentDescription("在地图中打开").performClick()
        onNodeWithContentDescription("网站").performClick()
        onNodeWithContentDescription("编辑地点").performClick()
        assertEquals(listOf(1, 1, 1), listOf(maps, sites, edits))
    }

    @Test
    fun thePageWiresTheWebsiteAndTheEditor() = runComposeUiTest {
        var link: String? = null
        var edits = 0
        setContent {
            WithImages {
                AdventureDetailScreen(
                    location = trolltunga,
                    onBackClick = {},
                    onEditClick = { edits++ },
                    onOpenMap = { _, _ -> },
                    onOpenLink = { link = it },
                )
            }
        }

        onNodeWithContentDescription("网站").performClick()
        onNodeWithContentDescription("编辑地点").performClick()
        assertEquals("https://example.org/trolltunga", link)
        assertEquals(1, edits)
    }

    @Test
    fun aPlaceWithoutCoordinatesOrLinkOffersNeither() = runComposeUiTest {
        setContent {
            WithImages {
                AdventureDetailScreen(
                    location = trolltunga.copy(link = null),
                    onBackClick = {},
                    onEditClick = {},
                    onOpenMap = { _, _ -> },
                    onOpenLink = {},
                )
            }
        }

        onNodeWithContentDescription("在地图中打开").assertDoesNotExist()
        onNodeWithContentDescription("网站").assertDoesNotExist()
        onNodeWithContentDescription("编辑地点").assertIsDisplayed()
    }

    @Test
    fun aPlannedPlaceSaysSo() = runComposeUiTest {
        setContent {
            WithImages {
                AdventureDetailScreen(
                    location = trolltunga.copy(isVisited = false, visits = emptyList()),
                    onBackClick = {},
                    onOpenMap = { _, _ -> },
                    onOpenLink = {},
                )
            }
        }

        onNodeWithText("计划去").assertIsDisplayed()
        onNodeWithText("上次到访", useUnmergedTree = true).assertDoesNotExist()
    }
}
