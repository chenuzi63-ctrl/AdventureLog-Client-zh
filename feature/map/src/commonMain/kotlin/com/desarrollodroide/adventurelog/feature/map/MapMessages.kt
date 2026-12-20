package com.desarrollodroide.adventurelog.feature.map

import kotlin.math.abs
import kotlin.math.ln

/**
 * 将 `General` 分类名映射为中文「通用」，其他分类保持原样显示。
 */
fun localizedCategoryDisplayName(displayName: String): String =
    if (displayName.trim().equals("General", ignoreCase = true)) "通用" else displayName

/**
 * 将地图模块与底层仓库/用例可能返回的残余英文文案兜底转换为自然简体中文。
 */
fun localizeMapMessage(raw: String?): String {
    val text = raw?.trim().orEmpty()
    if (text.isEmpty()) return ""
    return when (text) {
        "Failed to load places" -> "加载地点数据失败，请检查网络连接后重试。"
        "Visited city" -> "已访城市"
        "Visited region" -> "已访地区"
        "Can't reach the server. Check your connection." -> "无法连接服务器，请检查网络连接。"
        "Session expired, please log in again",
        "Session expired. Please log in again.",
        -> "登录状态已过期，请重新登录。"
        "You don't have permission to do that." -> "你没有执行此操作的权限。"
        "Could not update that, try again later" -> "更新失败，请稍后重试。"
        "offline" -> "当前处于离线状态，请检查网络。"
        else -> text
    }
}

/**
 * 根据当前视野经纬度范围估算等效 Google/Web 缩放层级（范围 `[2f, 18f]`），
 * 供放大/缩小辅助按钮在不改动底层 MapLibre 引擎的前提下平滑调节视角。
 */
fun estimateZoomFromBounds(
    south: Double,
    west: Double,
    north: Double,
    east: Double,
): Float {
    val latSpan = abs(north - south).coerceAtLeast(0.0005)
    val rawLngSpan = east - west
    val lngSpan = (if (rawLngSpan < 0.0) rawLngSpan + 360.0 else rawLngSpan).coerceAtLeast(0.0005)
    val dominantSpan = maxOf(latSpan, lngSpan)
    val zoom = (ln(360.0 / dominantSpan) / ln(2.0)).toFloat() + 0.5f
    return zoom.coerceIn(2f, 18f)
}
