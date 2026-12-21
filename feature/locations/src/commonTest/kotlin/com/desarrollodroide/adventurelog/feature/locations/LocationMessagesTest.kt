package com.desarrollodroide.adventurelog.feature.locations

import kotlin.test.Test
import kotlin.test.assertEquals

class LocationMessagesTest {

    @Test
    fun generalCategoryMapsToChineseDefaultName() {
        assertEquals("通用", localizedCategoryDisplayName("General"))
        assertEquals("通用", localizedCategoryDisplayName("general"))
        assertEquals("通用", localizedCategoryDisplayName("  GENERAL  "))
        assertEquals("博物馆", localizedCategoryDisplayName("博物馆"))
        assertEquals("Hiking", localizedCategoryDisplayName("Hiking"))
    }

    @Test
    fun residualEnglishErrorsAreLocalizedToSimplifiedChinese() {
        assertEquals(
            "无法连接服务器，请检查网络连接。",
            localizeLocationMessage("Can't reach the server. Check your connection."),
        )
        assertEquals(
            "无法加载地点列表，请重试。",
            localizeLocationMessage("Your places could not be loaded. Please try again."),
        )
        assertEquals(
            "删除失败，请稍后重试。",
            localizeLocationMessage("Failed to delete location. Please try again."),
        )
        assertEquals(
            "删除失败（HTTP 500），请稍后重试。",
            localizeLocationMessage("Failed to delete location with HTTP 500"),
        )
        assertEquals(
            "该地点属于其他用户，你无法删除。",
            localizeLocationMessage("That place belongs to someone else, so it cannot be deleted from here."),
        )
        assertEquals(
            "当前设备不支持分享图片。",
            localizeLocationMessage("Nothing on this device can share an image."),
        )
        assertEquals(
            "已复制为“故宫博物院副本”",
            localizeLocationMessage("Duplicated as \"故宫博物院副本\""),
        )
        assertEquals(
            "请选择分类",
            localizeLocationMessage("Please select a category"),
        )
        assertEquals(
            "链接必须以 http:// 或 https:// 开头",
            localizeLocationMessage("URL must include http:// or https://"),
        )
        assertEquals(
            "上传图片失败：photo.jpg",
            localizeLocationMessage("Failed to upload image: photo.jpg"),
        )
        assertEquals(
            "创建分类失败：无法连接服务器，请检查网络连接。",
            localizeLocationMessage("Failed to create category: Can't reach the server. Check your connection."),
        )
        assertEquals(
            "自定义中文提示",
            localizeLocationMessage("自定义中文提示"),
        )
        assertEquals("", localizeLocationMessage(null))
    }
}
