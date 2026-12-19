package com.desarrollodroide.adventurelog.feature.world.ui.state

import com.desarrollodroide.adventurelog.core.model.AnnualFootprintReport
import com.desarrollodroide.adventurelog.core.model.FootprintSummary
import com.desarrollodroide.adventurelog.core.model.ScenicSpotRecord
import com.desarrollodroide.adventurelog.core.model.TransportLineRecord

/** F3 中国式足迹打卡中心的 4 个分段。 */
enum class FootprintSection(val label: String) {
    SCENIC("景区"),
    RAIL("高铁线路"),
    ROAD("旅行国道"),
    ANNUAL("年度足迹"),
}

/**
 * 5A / 4A 景区筛选条件。
 *
 * [level] 与 [checkedIn] 直接作为 `ChinaRepository.getScenicFootprints` 的查询参数，
 * 本地同时用 [matches] 做一次过滤兜底，保证界面与服务端筛选口径一致。
 */
enum class ScenicFilter(
    val label: String,
    val level: String?,
    val checkedIn: Boolean?,
) {
    ALL("全部", null, null),
    LEVEL_5A("5A", "5A", null),
    LEVEL_4A("4A", "4A", null),
    CHECKED_IN("已打卡", null, true);

    fun matches(spot: ScenicSpotRecord): Boolean {
        if (checkedIn != null && spot.checkedIn != checkedIn) return false
        if (level != null && !spot.level.trim().equals(level, ignoreCase = true)) return false
        return true
    }
}

/** 服务端 `FootprintCheckIn.kind` 取值，与后端足迹目录保持一致。 */
object FootprintKind {
    const val SCENIC = "scenic"
    const val REGION = "region"
    const val RAIL_LINE = "rail_line"
    const val NATIONAL_ROAD = "national_road"

    fun pendingKey(kind: String, code: String): String = "$kind:$code"
}

data class WorldUiState(
    val selectedSection: FootprintSection = FootprintSection.SCENIC,
    val summary: FootprintSummary? = null,
    val summaryLoading: Boolean = false,
    val summaryError: String? = null,
    val scenicFilter: ScenicFilter = ScenicFilter.ALL,
    val scenicSpots: List<ScenicSpotRecord> = emptyList(),
    val scenicLoading: Boolean = false,
    val scenicError: String? = null,
    val railLines: List<TransportLineRecord> = emptyList(),
    val railLoading: Boolean = false,
    val railError: String? = null,
    val nationalRoads: List<TransportLineRecord> = emptyList(),
    val nationalRoadsLoading: Boolean = false,
    val nationalRoadsError: String? = null,
    val reportYear: Int = DEFAULT_REPORT_YEAR,
    val currentYear: Int = DEFAULT_REPORT_YEAR,
    val annualReport: AnnualFootprintReport? = null,
    val annualLoading: Boolean = false,
    val annualError: String? = null,
    /** 正在打卡 / 取消打卡的目标（`kind:code`），用于防止重复点击。 */
    val pendingTargets: Set<String> = emptySet(),
    /** 下拉刷新进行中。 */
    val isRefreshing: Boolean = false,
    /** 一次性的操作提示（如打卡失败原因）。 */
    val notice: String? = null,
) {
    companion object {
        const val MIN_REPORT_YEAR = 2000
        const val DEFAULT_REPORT_YEAR = 2026
    }
}

/**
 * 年度足迹分享文本。
 *
 * 只包含年度聚合计数与省份名称，默认不含家庭住址、精确坐标或位置备注。
 */
fun AnnualFootprintReport.toShareText(): String = buildString {
    appendLine("我的 $year 中国旅行年度足迹")
    appendLine("新增省份 $newProvincesCount 个 · 新增城市 $newCitiesCount 个")
    appendLine("打卡景区 $newScenicCount 个 · 点亮线路 $newLinesCount 条")
    appendLine("全年出行 $travelDays 天")
    val provinceNames = topProvinces
        .map { it.name.trim() }
        .filter { it.isNotEmpty() }
        .take(3)
    if (provinceNames.isNotEmpty()) {
        append("年度常去省份：${provinceNames.joinToString("、")}")
    }
}.trimEnd()
