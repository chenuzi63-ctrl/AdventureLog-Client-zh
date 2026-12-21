package com.desarrollodroide.adventurelog.feature.collections

/**
 * 将 `General` 分类名映射为中文「通用」，其他分类保持原样显示。
 */
fun localizedCategoryDisplayName(displayName: String): String =
    if (displayName.trim().equals("General", ignoreCase = true)) "通用" else displayName

/**
 * 将日程视图中住宿入住/退房的英文副标题兜底转换为简体中文。
 */
fun localizedAgendaSubtitle(raw: String?): String? {
    val text = raw?.trim() ?: return null
    return when {
        text.equals("Check in", ignoreCase = true) -> "入住"
        text.equals("Check out", ignoreCase = true) -> "退房"
        else -> raw
    }
}

/**
 * 将交通类型的英文标识转换为自然简体中文。
 */
fun localizedTransportType(type: String): String = when (type.trim().lowercase()) {
    "plane", "flight", "airplane" -> "飞机"
    "train" -> "火车"
    "high_speed_rail", "hsr" -> "高铁/动车"
    "bus" -> "大巴"
    "boat", "ship", "ferry" -> "轮渡/船"
    "bicycle", "bike" -> "骑行"
    "motorcycle" -> "摩托车"
    "taxi" -> "出租车"
    "subway", "metro" -> "地铁"
    "walking", "walk" -> "步行"
    "car", "automobile", "self_drive" -> "自驾/汽车"
    "other" -> "其他"
    else -> type.trim().replaceFirstChar { it.uppercase() }
}

/**
 * 将行程模块头部统计中的英文标签兜底转换为简体中文。
 */
fun localizeCollectionsHeader(raw: String): String = raw
    .replace(" · Shared", " · 共享")
    .replace(" · Archived", " · 已归档")
    .replace(" · Invites", " · 邀请")
    .replace(" · Mine", " · 我的")

/**
 * 将行程模块、底层仓库或网络层返回的残余英文文案兜底转换为自然简体中文，保证界面 100% 简体中文。
 */
fun localizeCollectionMessage(raw: String?): String {
    val text = raw?.trim().orEmpty()
    if (text.isEmpty()) return ""
    return when {
        text == "Can't reach the server. Check your connection." ->
            "无法连接服务器，请检查网络连接。"
        text == "Your collections could not be loaded. Please try again." ->
            "无法加载行程列表，请重试。"
        text == "Failed to save collection" ->
            "保存行程失败，请稍后重试。"
        text == "Failed to delete location. Please try again." ||
            text == "Failed to delete collection. Please try again." ->
            "删除失败，请稍后重试。"
        text.startsWith("Failed to delete location with HTTP ") -> {
            val status = text.removePrefix("Failed to delete location with HTTP ").trim().trimEnd('.')
            "删除失败（HTTP $status），请稍后重试。"
        }
        text == "That place belongs to someone else, so it cannot be deleted from here." ->
            "该地点属于其他用户，你无法删除。"
        text == "That collection belongs to someone else, so only its owner can delete it." ->
            "该行程属于其他用户，只有所有者可以删除。"
        text == "Duplicating…" ->
            "正在复制行程…"
        text.startsWith("Duplicated as \"") && text.endsWith("\"") -> {
            val name = text.removePrefix("Duplicated as \"").removeSuffix("\"")
            "已复制为“$name”"
        }
        text == "Archiving…" ->
            "正在归档…"
        text == "Restoring…" ->
            "正在取消归档…"
        text == "Moved to the archive" ->
            "已移至归档"
        text == "Restored from archive" ->
            "已取消归档"
        text == "Building the share image…" ->
            "正在生成分享卡片…"
        text == "Building the PDF…" ->
            "正在导出 PDF…"
        text == "Building the export…" ->
            "正在导出 ZIP…"
        text.startsWith("Nothing on this device can open a ") -> {
            val ext = text.removePrefix("Nothing on this device can open a ").removeSuffix(" file.")
            "当前设备没有可打开 $ext 文件的应用。"
        }
        text == "Nothing on this device can share an image." ->
            "当前设备不支持分享图片。"
        text == "Accepting…" ->
            "正在接受邀请…"
        text == "Declining…" ->
            "正在拒绝邀请…"
        text.startsWith("Joined \"") && text.endsWith("\"") -> {
            val name = text.removePrefix("Joined \"").removeSuffix("\"")
            "已加入行程“$name”"
        }
        text.startsWith("Declined \"") && text.endsWith("\"") -> {
            val name = text.removePrefix("Declined \"").removeSuffix("\"")
            "已拒绝行程“$name”的邀请"
        }
        text.startsWith("Invitation sent to @") -> {
            val user = text.removePrefix("Invitation sent to @")
            "已向 @$user 发送邀请"
        }
        text.startsWith("Invitation to @") && text.endsWith(" withdrawn") -> {
            val user = text.removePrefix("Invitation to @").removeSuffix(" withdrawn")
            "已撤销对 @$user 的邀请"
        }
        text.startsWith("@") && text.endsWith(" no longer has access") -> {
            val user = text.removePrefix("@").removeSuffix(" no longer has access")
            "已移除 @$user 的访问权限"
        }
        text == "Invite already sent to this user" ->
            "已向该用户发送过邀请。"
        text == "Session expired, please log in again" ||
            text == "Session expired. Please log in again." ->
            "登录状态已过期，请重新登录。"
        text == "You don't have permission to do that." ->
            "你没有执行此操作的权限。"
        text == "Could not update that, try again later" ->
            "更新失败，请稍后重试。"
        text == "offline" ->
            "当前处于离线状态，请检查网络。"
        else -> text
    }
}
