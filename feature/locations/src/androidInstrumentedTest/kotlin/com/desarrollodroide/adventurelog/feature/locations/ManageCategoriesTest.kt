package com.desarrollodroide.adventurelog.feature.locations

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.desarrollodroide.adventurelog.core.model.Category
import com.desarrollodroide.adventurelog.feature.locations.ui.components.categories.ManageCategoriesDialog
import com.desarrollodroide.adventurelog.feature.locations.viewmodel.LocationsViewModel.CategoriesState
import com.desarrollodroide.adventurelog.feature.ui.theme.ChinaMiuixTheme
import org.junit.Assert.assertEquals
import org.junit.Test
import top.yukonga.miuix.kmp.basic.Scaffold

@OptIn(ExperimentalTestApi::class)
class ManageCategoriesTest {

    private val categories = CategoriesState.Success(
        listOf(
            Category(id = "1", name = "nature", displayName = "自然风光", icon = "🏔️", numAdventures = "7"),
            Category(id = "2", name = "qa", displayName = "测试分类", icon = "🌍", numAdventures = "0"),
        ),
    )

    @Test
    fun theTrashAsksBeforeDeletingAndCancelKeepsIt() = runComposeUiTest {
        val deleted = mutableListOf<String>()
        setContent {
            ChinaMiuixTheme {
                Scaffold {
                    ManageCategoriesDialog(
                        categoriesState = categories,
                        onDismiss = {},
                        onAddCategory = { _, _ -> },
                        onEditCategory = { _, _, _ -> },
                        onDeleteCategory = { deleted += it },
                        onRetryLoadCategories = {},
                    )
                }
            }
        }

        onNodeWithContentDescription("删除自然风光").performClick()
        onNodeWithText("有 7 个地点正在使用此分类，删除后无法撤销。").assertIsDisplayed()
        assertEquals(emptyList<String>(), deleted)

        onNodeWithText("取消").performClick()
        waitForIdle()
        assertEquals(emptyList<String>(), deleted)

        onNodeWithContentDescription("删除测试分类").performClick()
        onNodeWithText("删除").performClick()
        waitForIdle()
        assertEquals(listOf("2"), deleted)
    }
}
