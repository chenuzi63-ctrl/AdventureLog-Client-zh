package com.desarrollodroide.adventurelog.feature.locations

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import com.desarrollodroide.adventurelog.core.model.Category
import com.desarrollodroide.adventurelog.core.testing.testLocation
import com.desarrollodroide.adventurelog.feature.locations.ui.screens.addEdit.AddEditLocationContent
import com.desarrollodroide.adventurelog.feature.ui.theme.ChinaMiuixTheme
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalTestApi::class)
class AddEditLocationLayoutTest {

    private val categories = listOf(
        Category("1", "general", "通用", "🌍", "0"),
    )

    @Test
    fun newLocationFormIsVisibleAboveACompactBottomBar() = runComposeUiTest {
        setContent {
            ChinaMiuixTheme {
                AddEditLocationContent(
                    categories = categories,
                    onNavigateBack = {},
                    onSave = {},
                )
            }
        }

        onNodeWithTag("addEditLocationForm").assertIsDisplayed()
        onNodeWithText("基本信息").assertIsDisplayed()
        onNodeWithText("地点名称").assertIsDisplayed()
        onNodeWithText("创建地点").assertIsDisplayed()
        assertBottomBarDoesNotCoverScreen(
            root = onNodeWithTag("addEditLocationRoot").getUnclippedBoundsInRoot(),
            bottomBar = onNodeWithTag("addEditLocationBottomBar").getUnclippedBoundsInRoot(),
        )
    }

    @Test
    fun editLocationUsesTheSameVisibleFormAndBottomBar() = runComposeUiTest {
        setContent {
            ChinaMiuixTheme {
                AddEditLocationContent(
                    isEditMode = true,
                    existingLocation = testLocation("故宫博物院"),
                    categories = categories,
                    onNavigateBack = {},
                    onSave = {},
                )
            }
        }

        onNodeWithTag("addEditLocationForm").assertIsDisplayed()
        onNodeWithText("故宫博物院").assertIsDisplayed()
        onNodeWithText("保存修改").assertIsDisplayed()
        assertBottomBarDoesNotCoverScreen(
            root = onNodeWithTag("addEditLocationRoot").getUnclippedBoundsInRoot(),
            bottomBar = onNodeWithTag("addEditLocationBottomBar").getUnclippedBoundsInRoot(),
        )
    }

    private fun assertBottomBarDoesNotCoverScreen(
        root: androidx.compose.ui.unit.DpRect,
        bottomBar: androidx.compose.ui.unit.DpRect,
    ) {
        assertTrue("底部操作栏不能从页面顶部开始", bottomBar.top > root.top)
        assertTrue("底部操作栏不能占满半屏以上", bottomBar.height < root.height / 2)
    }
}
