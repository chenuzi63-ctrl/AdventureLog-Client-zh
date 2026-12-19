package com.desarrollodroide.adventurelog.feature.settings

import com.desarrollodroide.adventurelog.feature.settings.ui.components.IosPrivacyPolicy
import com.desarrollodroide.adventurelog.feature.settings.ui.components.IosTermsOfUse
import com.desarrollodroide.adventurelog.feature.settings.ui.components.PrivacyPolicy
import com.desarrollodroide.adventurelog.feature.settings.ui.components.TermsOfUse
import com.desarrollodroide.adventurelog.feature.settings.ui.components.plainText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * 校验使用条款与隐私政策已全面汉化为简体中文，且各项事实声明准确完整、无遗留占位符。
 */
class LegalTextsTest {

    private val terms = TermsOfUse.plainText()
    private val privacy = PrivacyPolicy.plainText()
    private val iosTerms = IosTermsOfUse.plainText()
    private val iosPrivacy = IosPrivacyPolicy.plainText()

    @Test
    fun `titles are localized to Simplified Chinese`() {
        assertEquals("使用条款", TermsOfUse.title)
        assertEquals("隐私政策", PrivacyPolicy.title)
        assertEquals("使用条款", IosTermsOfUse.title)
        assertEquals("隐私政策", IosPrivacyPolicy.title)
    }

    @Test
    fun `neither text names another app or leaves a placeholder`() {
        listOf(terms, privacy, iosTerms, iosPrivacy).forEach { text ->
            assertFalse("Shiori" in text, "不应出现其他应用名称")
            assertFalse("[Insert" in text || "Insert Date" in text, "不应遗留未替换占位符")
        }
    }

    @Test
    fun `the terms name this app's licence and say it is an independent client`() {
        assertTrue("MIT 许可证" in terms && "MIT License" in terms)
        assertFalse("Apache" in terms)
        assertTrue("独立开源客户端" in terms)
        assertTrue("无隶属或背书关系" in terms)
    }

    @Test
    fun `the policy names every service the app talks to`() {
        listOf("AdventureLog 服务器", "高德地图", "Google Maps", "维基百科").forEach {
            assertTrue(it in privacy, it)
        }
        assertTrue("生效日期：2026年12月7日。" in privacy)
    }

    @Test
    fun `the Android policy names the map services MapLibre draws with`() {
        listOf("高德地图", "OpenFreeMap", "OpenStreetMap", "OpenTopoMap", "Esri", "USGS").forEach {
            assertTrue(it in privacy, it)
        }
        assertFalse("OpenFreeMap" in iosPrivacy)
    }

    @Test
    fun `both policies say a provider sign-in goes through the provider`() {
        listOf(privacy, iosPrivacy).forEach {
            assertTrue("你选择的第三方登录服务商" in it)
        }
    }

    @Test
    fun `the iOS texts describe the iPhone app and not the Android one`() {
        assertTrue("AdventureLog iOS 版" in iosTerms)
        listOf("Android", "Google Maps", "存储权限").forEach { assertFalse(it in iosPrivacy, it) }
        assertTrue("Apple 地图" in iosPrivacy)
        assertTrue("仅限本机钥匙串" in iosPrivacy)
    }

    @Test
    fun `the iOS policy names what the iPhone app now does`() {
        assertTrue("维基百科" in iosPrivacy)
        assertTrue("相机 - 仅在你主动选择为地点拍摄照片时使用" in iosPrivacy)
        assertFalse("不申请任何权限" in iosPrivacy)
    }

    @Test
    fun `the Android policy names the permission a server on the local network needs`() {
        assertTrue("附近设备" in privacy)
        assertFalse("附近设备" in iosPrivacy)
    }
}
