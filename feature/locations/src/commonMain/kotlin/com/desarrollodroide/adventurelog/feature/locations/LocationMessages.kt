package com.desarrollodroide.adventurelog.feature.locations

/**
 * 将 `General` 分类名映射为中文「通用」，其他分类保持原样显示。
 */
fun localizedCategoryDisplayName(displayName: String): String =
    if (displayName.trim().equals("General", ignoreCase = true)) "通用" else displayName

/**
 * 将底层仓库、用例或网络层返回的残余英文提示兜底转换为自然简体中文，保证界面 100% 简体中文。
 */
fun localizeLocationMessage(raw: String?): String {
    val text = raw?.trim().orEmpty()
    if (text.isEmpty()) return ""
    return when {
        text == "Can't reach the server. Check your connection." ->
            "无法连接服务器，请检查网络连接。"
        text == "Your places could not be loaded. Please try again." ->
            "无法加载地点列表，请重试。"
        text == "Failed to delete location. Please try again." ->
            "删除失败，请稍后重试。"
        text.startsWith("Failed to delete location with HTTP ") -> {
            val status = text.removePrefix("Failed to delete location with HTTP ").trim().trimEnd('.')
            "删除失败（HTTP $status），请稍后重试。"
        }
        text == "That place belongs to someone else, so it cannot be deleted from here." ->
            "该地点属于其他用户，你无法删除。"
        text == "Nothing on this device can share an image." ->
            "当前设备不支持分享图片。"
        text.startsWith("Duplicated as \"") && text.endsWith("\"") -> {
            val name = text.removePrefix("Duplicated as \"").removeSuffix("\"")
            "已复制为“$name”"
        }
        text == "Please select a category" ->
            "请选择分类"
        text == "Failed to read image file" ->
            "读取图片文件失败，请重新选择图片。"
        text.startsWith("Failed to upload image:") -> {
            val fileName = text.removePrefix("Failed to upload image:").trim()
            if (fileName.isEmpty()) "上传图片失败，请稍后重试。" else "上传图片失败：$fileName"
        }
        text == "The place was saved, but the primary photo could not be changed." ->
            "地点已保存，但设置封面图片失败。"
        text.startsWith("Failed to create category:") -> {
            val detail = text.removePrefix("Failed to create category:").trim()
            if (detail.isEmpty()) "创建分类失败，请稍后重试。" else "创建分类失败：${localizeLocationMessage(detail)}"
        }
        text == "URL must include http:// or https://" ->
            "链接必须以 http:// 或 https:// 开头"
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
