package com.desarrollodroide.adventurelog.feature.collections

import kotlin.test.Test
import kotlin.test.assertEquals

class CollectionMessagesTest {

    @Test
    fun localizesLoadAndNetworkErrors() {
        assertEquals(
            "无法连接服务器，请检查网络连接。",
            localizeCollectionMessage("Can't reach the server. Check your connection."),
        )
        assertEquals(
            "无法加载行程列表，请重试。",
            localizeCollectionMessage("Your collections could not be loaded. Please try again."),
        )
        assertEquals(
            "保存行程失败，请稍后重试。",
            localizeCollectionMessage("Failed to save collection"),
        )
        assertEquals(
            "删除失败，请稍后重试。",
            localizeCollectionMessage("Failed to delete collection. Please try again."),
        )
        assertEquals(
            "删除失败（HTTP 500），请稍后重试。",
            localizeCollectionMessage("Failed to delete location with HTTP 500"),
        )
        assertEquals(
            "该行程属于其他用户，只有所有者可以删除。",
            localizeCollectionMessage("That collection belongs to someone else, so only its owner can delete it."),
        )
    }

    @Test
    fun localizesShareArchiveExportAndInviteMessages() {
        assertEquals("已复制为“川西环线”", localizeCollectionMessage("Duplicated as \"川西环线\""))
        assertEquals("正在生成分享卡片…", localizeCollectionMessage("Building the share image…"))
        assertEquals("正在导出 PDF…", localizeCollectionMessage("Building the PDF…"))
        assertEquals("正在导出 ZIP…", localizeCollectionMessage("Building the export…"))
        assertEquals("已移至归档", localizeCollectionMessage("Moved to the archive"))
        assertEquals("已取消归档", localizeCollectionMessage("Restored from archive"))
        assertEquals("已加入行程“云南之行”", localizeCollectionMessage("Joined \"云南之行\""))
        assertEquals("已拒绝行程“云南之行”的邀请", localizeCollectionMessage("Declined \"云南之行\""))
        assertEquals("已向 @alice 发送邀请", localizeCollectionMessage("Invitation sent to @alice"))
        assertEquals("已撤销对 @alice 的邀请", localizeCollectionMessage("Invitation to @alice withdrawn"))
        assertEquals("已移除 @alice 的访问权限", localizeCollectionMessage("@alice no longer has access"))
        assertEquals("已向该用户发送过邀请。", localizeCollectionMessage("Invite already sent to this user"))
    }

    @Test
    fun localizesHeaderCategoryAgendaAndTransportTypes() {
        assertEquals("3 个行程 · 已归档", localizeCollectionsHeader("3 个行程 · Archived"))
        assertEquals("2 个行程 · 共享", localizeCollectionsHeader("2 个行程 · Shared"))
        assertEquals("通用", localizedCategoryDisplayName("General"))
        assertEquals("景点", localizedCategoryDisplayName("景点"))
        assertEquals("入住", localizedAgendaSubtitle("Check in"))
        assertEquals("退房", localizedAgendaSubtitle("Check out"))
        assertEquals("飞机", localizedTransportType("plane"))
        assertEquals("火车", localizedTransportType("train"))
        assertEquals("自驾/汽车", localizedTransportType("car"))
    }

    @Test
    fun preservesChineseMessagesUnchanged() {
        assertEquals("当前处于离线模式，正在查看缓存快照，联网后可编辑。", localizeCollectionMessage("当前处于离线模式，正在查看缓存快照，联网后可编辑。"))
        assertEquals("", localizeCollectionMessage(null))
    }
}
