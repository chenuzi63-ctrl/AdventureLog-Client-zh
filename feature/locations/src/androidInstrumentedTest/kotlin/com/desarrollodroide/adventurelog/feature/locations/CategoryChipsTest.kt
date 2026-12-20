package com.desarrollodroide.adventurelog.feature.locations

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import com.desarrollodroide.adventurelog.core.model.Category
import com.desarrollodroide.adventurelog.feature.locations.ui.screens.addEdit.components.CategoryChips
import com.desarrollodroide.adventurelog.feature.ui.theme.ChinaMiuixTheme
import org.junit.Assert.assertEquals
import org.junit.Test
import top.yukonga.miuix.kmp.basic.Scaffold

@OptIn(ExperimentalTestApi::class)
class CategoryChipsTest {

    private fun category(id: String, name: String) =
        Category(id = id, name = name.lowercase(), displayName = name, icon = "🌍", numAdventures = "0")

    @Test
    fun aCategoryCreatedHereIsChosenOnceItArrives() = runComposeUiTest {
        var categories by mutableStateOf(listOf(category("1", "General")))
        var chosen: Category? = null
        var created: String? = null
        setContent {
            ChinaMiuixTheme {
                Scaffold {
                    CategoryChips(
                        categories = categories,
                        selectedCategory = chosen,
                        onCategorySelected = { chosen = it },
                        onAddCategory = { name, _ -> created = name },
                    )
                }
            }
        }

        onNodeWithText("🌍 通用").assertIsDisplayed()
        onNode(hasText("分类") and hasClickAction()).performClick()
        onNodeWithText("分类名称").performTextInput("古迹")
        waitForIdle()
        onNodeWithText("创建").assertIsEnabled().assertIsDisplayed().performClick()
        waitForIdle()
        assertEquals("古迹", created)
        assertEquals(null, chosen)

        categories = categories + category("2", "古迹")
        waitForIdle()

        assertEquals("2", chosen?.id)
    }
}
