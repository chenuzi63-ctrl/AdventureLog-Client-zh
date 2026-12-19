package com.desarrollodroide.adventurelog.feature.settings

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.desarrollodroide.adventurelog.feature.settings.ui.components.LegalDoc
import com.desarrollodroide.adventurelog.feature.settings.ui.components.LegalScreen
import com.desarrollodroide.adventurelog.feature.ui.theme.ChinaMiuixTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference

/**
 * 验证设置页 Miuix 0.9.4 组件交互与简体中文条款/隐私页面切换。
 */
@OptIn(ExperimentalTestApi::class)
class LegalScreenTest {

    @Test
    fun theLegalPageOpensOnTheDocAskedForAndSwitches() = runComposeUiTest {
        setContent { LegalScreen(initial = LegalDoc.PRIVACY, onBack = {}) }

        onNodeWithText("隐私政策").assertIsDisplayed()
        onNodeWithText("隐私").assertIsSelected()
        onNodeWithText("条款").assertIsNotSelected()

        onNodeWithText("条款").performClick()
        onNodeWithText("使用条款").assertIsDisplayed()
        onNodeWithText("条款").assertIsSelected()
    }

    @Test
    fun backLeavesTheLegalPage() = runComposeUiTest {
        var left = false
        setContent { LegalScreen(initial = LegalDoc.TERMS, onBack = { left = true }) }

        onNodeWithContentDescription("返回").performClick()
        assertTrue(left)
    }

    @Test
    fun miuixCardGroupKeepsPreferenceRowsClickable() = runComposeUiTest {
        var tapped: String? = null
        var dynamic = false
        setContent {
            ChinaMiuixTheme {
                SmallTitle(text = "外观与主题")
                Card {
                    ArrowPreference(
                        title = "主题模式",
                        summary = "浅色",
                        onClick = { tapped = "主题模式" },
                    )
                    SwitchPreference(
                        checked = dynamic,
                        onCheckedChange = { dynamic = it },
                        title = "动态取色",
                    )
                }
            }
        }

        onNodeWithText("外观与主题").assertIsDisplayed()
        onNodeWithText("主题模式").performClick()
        assertEquals("主题模式", tapped)
        onNodeWithText("动态取色").performClick()
        assertTrue(dynamic)
    }
}
