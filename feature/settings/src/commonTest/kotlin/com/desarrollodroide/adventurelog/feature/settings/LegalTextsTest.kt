package com.desarrollodroide.adventurelog.feature.settings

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

    @Test
    fun `titles are localized to Simplified Chinese`() {
        assertEquals("使用条款", TermsOfUse.title)
        assertEquals("隐私政策", PrivacyPolicy.title)
    }

    @Test
    fun `neither text names another app or leaves a placeholder`() {
        listOf(terms, privacy).forEach { text ->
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
    fun `the terms name the Chinese edition and keep the upstream credit`() {
        assertTrue("云旅迹" in terms)
        assertTrue("中文发行版" in terms)
        assertTrue("Antonio Corrales" in terms)
    }

    @Test
    fun `the policy names every service the app talks to`() {
        listOf("AdventureLog 服务器", "高德地图", "维基百科").forEach {
            assertTrue(it in privacy, it)
        }
        assertTrue("生效日期：2026年12月21日。" in privacy)
    }

    @Test
    fun `the policy names the map services MapLibre draws with`() {
        listOf("MapLibre", "高德地图", "OpenFreeMap", "OpenStreetMap").forEach {
            assertTrue(it in privacy, it)
        }
    }

    @Test
    fun `the policy credits the components and the data it ships`() {
        listOf("Miuix", "Apache License 2.0", "阿里云 DataV.GeoAtlas", "ODbL", "BSD-3-Clause").forEach {
            assertTrue(it in privacy, it)
        }
    }

    @Test
    fun `the policy no longer names the overseas sources that were removed`() {
        listOf("OpenTopoMap", "Esri", "USGS", "Google Maps", "Apple 地图", "iOS").forEach {
            assertFalse(it in privacy, it)
        }
    }

    @Test
    fun `the policy says a provider sign-in goes through the provider`() {
        assertTrue("你选择的第三方登录服务商" in privacy)
    }

    @Test
    fun `the policy names the permission a server on the local network needs`() {
        assertTrue("附近设备" in privacy)
    }
}
