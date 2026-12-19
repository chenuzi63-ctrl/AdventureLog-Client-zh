package com.desarrollodroide.adventurelog.feature.collections.ui.state

import com.desarrollodroide.adventurelog.core.model.ChinaExpenseCategory
import com.desarrollodroide.adventurelog.core.model.ChinaPackingTemplate
import com.desarrollodroide.adventurelog.core.model.ChinaTripExtData
import com.desarrollodroide.adventurelog.core.model.ChinaWeather
import com.desarrollodroide.adventurelog.core.model.Collection
import com.desarrollodroide.adventurelog.core.model.TripBudgetCategoryStat
import com.desarrollodroide.adventurelog.core.model.TripBudgetSummary
import com.desarrollodroide.adventurelog.core.model.TripExpense
import kotlinx.datetime.LocalDate

/**
 * F4 行程预算标签页完整状态（币种固定 CNY，全链路整数分 `Long`）。
 */
data class CollectionBudgetUiState(
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val summary: TripBudgetSummary = TripBudgetSummary(),
    val expenses: List<TripExpense> = emptyList(),
    // 总预算与备注编辑弹层
    val showBudgetEditor: Boolean = false,
    val budgetInputYuan: String = "",
    val budgetNoteInput: String = "",
    // 费用明细新增/编辑弹层
    val showExpenseEditor: Boolean = false,
    val editingExpense: TripExpense? = null,
    val expenseTitleInput: String = "",
    val expenseAmountYuanInput: String = "",
    val expenseCategoryInput: ChinaExpenseCategory = ChinaExpenseCategory.FOOD,
    val expenseDateInput: String = "",
    val expenseNoteInput: String = "",
    val expenseLocationIdInput: String? = null,
    // 删除确认弹窗
    val deletingExpense: TripExpense? = null,
) {
    /**
     * 整数分实时汇总对账：优先使用服务端 `TripBudgetSummary`，当费用明细已变更或服务端未带分类聚合时，
     * 以 `Long` 整数分聚合补齐，确保 UI 实时一致且零浮点误差。
     */
    val effectiveSummary: TripBudgetSummary
        get() = reconcileTripBudgetSummary(summary, expenses)
}

/**
 * F5 行程详情目的地天气状态（独立降级，绝不阻塞行程主页面）。
 */
data class CollectionWeatherUiState(
    val isLoading: Boolean = false,
    val weather: ChinaWeather? = null,
    val outOfRangeTip: String? = null,
    val isDegraded: Boolean = false,
    val degradedMessage: String? = null,
)

/**
 * F5 行前清单模板导入弹层状态（追加模式，严禁覆盖已有条目）。
 */
data class PackingTemplateSheetUiState(
    val isVisible: Boolean = false,
    val isLoading: Boolean = false,
    val isAppending: Boolean = false,
    val templates: List<ChinaPackingTemplate> = emptyList(),
    val selectedTemplateIds: Set<String> = emptySet(),
    val targetChecklistId: String? = null,
    val errorMessage: String? = null,
)

/**
 * F2 行程内各条目的中国化扩展数据缓存映射。
 */
data class CollectionChinaExtMap(
    val transportations: Map<String, ChinaTripExtData.Transportation> = emptyMap(),
    val lodging: Map<String, ChinaTripExtData.Lodging> = emptyMap(),
    val locations: Map<String, ChinaTripExtData.Location> = emptyMap(),
)

data class DestinationWeatherQuery(
    val adcode: String? = null,
    val city: String? = null,
    val fallbackCoords: Pair<Double, Double>? = null,
)

private val ChineseCityRegex = Regex("([\\u4e00-\\u9fa5]{2,10}(?:自治州|地区|市|盟|区|县))")
private val SixDigitAdcodeRegex = Regex("^\\d{6}$")
private val StationSuffixes = listOf(
    "国际机场", "机场", "高铁站", "火车站", "汽车站", "客运站",
    "东站", "西站", "南站", "北站", "虹桥站", "站",
)
private val TripTitleSuffixes = listOf(
    "自由行", "自驾游", "深度游", "周末游", "跨年行", "跨年",
    "一日游", "二日游", "两日游", "三日游", "四日游", "五日游", "六日游", "七日游",
    "之旅", "旅行", "行程", "攻略", "打卡",
)

/**
 * 从行程地点、住宿、交通到达地或行程标题中提取高德天气查询参数。
 */
fun Collection.resolveDestinationWeatherQuery(): DestinationWeatherQuery? {
    // 1. 优先从地点结构化城市 / 6 位 adcode / 地址文本中提取
    for (loc in locations) {
        val cityId = loc.city?.id?.trim().orEmpty()
        val regionId = loc.region?.id?.trim().orEmpty()
        val cityName = loc.city?.name?.trim()?.takeIf { it.isNotEmpty() }
        if (SixDigitAdcodeRegex.matches(cityId)) {
            return DestinationWeatherQuery(adcode = cityId, city = cityName)
        }
        if (cityName != null) {
            return DestinationWeatherQuery(city = cityName)
        }
        extractCityFromText(loc.location)?.let { parsed ->
            return DestinationWeatherQuery(city = parsed)
        }
        if (SixDigitAdcodeRegex.matches(regionId)) {
            return DestinationWeatherQuery(adcode = regionId, city = loc.region?.name)
        }
        loc.region?.name?.trim()?.takeIf { it.isNotEmpty() }?.let { regionName ->
            return DestinationWeatherQuery(city = regionName)
        }
    }

    // 2. 住宿地址提取
    for (stay in lodging) {
        extractCityFromText(stay.location)?.let { parsed ->
            return DestinationWeatherQuery(city = parsed)
        }
    }

    // 3. 交通目的地提取（如「北京南站」→「北京」）
    for (leg in transportations) {
        val to = leg.toLocation?.trim()?.takeIf { it.isNotEmpty() } ?: continue
        extractCityFromText(to)?.let { return DestinationWeatherQuery(city = it) }
        val stripped = stripStationSuffix(to)
        if (stripped.length >= 2) {
            return DestinationWeatherQuery(city = stripped)
        }
    }

    // 4. 若地点仅有经纬度，记录坐标供逆地理兜底，同时准备标题城市名兜底
    val coords = locations.firstNotNullOfOrNull { loc ->
        val lat = loc.latitude?.toDoubleOrNull()
        val lon = loc.longitude?.toDoubleOrNull()
        if (lat != null && lon != null) lat to lon else null
    }
    val cleanedTitle = cleanTripTitleToCity(name)
    if (coords != null) {
        return DestinationWeatherQuery(city = cleanedTitle, fallbackCoords = coords)
    }
    if (cleanedTitle != null) {
        return if (SixDigitAdcodeRegex.matches(cleanedTitle)) {
            DestinationWeatherQuery(adcode = cleanedTitle)
        } else {
            DestinationWeatherQuery(city = cleanedTitle)
        }
    }
    return null
}

private fun extractCityFromText(raw: String?): String? {
    val text = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    if (SixDigitAdcodeRegex.matches(text)) return text
    // 去掉省级前缀后匹配第一个地级市/自治州/区县
    val withoutProvince = text.replace(Regex("^[\\u4e00-\\u9fa5]{2,8}(?:省|自治区|特别行政区)"), "")
    return ChineseCityRegex.find(withoutProvince)?.value
        ?: ChineseCityRegex.find(text)?.value
}

private fun stripStationSuffix(raw: String): String {
    var result = raw.trim()
    for (suffix in StationSuffixes) {
        if (result.endsWith(suffix) && result.length - suffix.length >= 2) {
            result = result.removeSuffix(suffix).trim()
            break
        }
    }
    return result
}

private fun cleanTripTitleToCity(title: String): String? {
    var cleaned = title.trim()
    if (cleaned.isEmpty()) return null
    if (SixDigitAdcodeRegex.matches(cleaned)) return cleaned
    extractCityFromText(cleaned)?.let { return it }
    for (suffix in TripTitleSuffixes) {
        if (cleaned.endsWith(suffix) && cleaned.length > suffix.length) {
            cleaned = cleaned.removeSuffix(suffix).trim()
        }
    }
    return cleaned.takeIf { it.isNotEmpty() }
}

/**
 * 计算未来 4 天预报范围提示语：当行程日期超出未来 4 天或无预报数据时明确提示「暂无预报」。
 */
fun computeWeatherOutOfRangeTip(
    weather: ChinaWeather,
    startDate: String?,
    endDate: String?,
    today: LocalDate,
): String? {
    if (weather.forecasts.isEmpty()) {
        return "暂无预报"
    }
    val forecastWindowEnd = LocalDate.fromEpochDays(today.toEpochDays() + 3)
    val start = startDate?.take(10)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    val end = endDate?.take(10)?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: start
    return when {
        start != null && start > forecastWindowEnd -> "行程日期超出未来 4 天，暂无预报"
        end != null && end > forecastWindowEnd -> "仅展示未来 4 天天气，超出 4 天行程暂无预报"
        weather.forecasts.size > 4 -> "仅展示未来 4 天天气，超出 4 天暂无预报"
        weather.fallbackUsed -> "已自动切换至所属城市天气数据"
        else -> null
    }
}

/**
 * 纯整数分对账汇总：不引入任何浮点运算。
 */
fun reconcileTripBudgetSummary(
    summary: TripBudgetSummary,
    expenses: List<TripExpense>,
): TripBudgetSummary {
    if (expenses.isEmpty() && summary.byCategory.isNotEmpty()) return summary
    val computedSpent = if (expenses.isNotEmpty()) {
        expenses.sumOf { it.amountCents }
    } else {
        summary.totalSpentCents
    }
    val totalBudget = summary.totalBudgetCents
    val remaining = totalBudget - computedSpent
    val isOver = totalBudget > 0L && computedSpent > totalBudget
    val categories = if (summary.byCategory.isNotEmpty() && summary.totalSpentCents == computedSpent) {
        summary.byCategory
    } else {
        expenses
            .groupBy { ChinaExpenseCategory.fromWire(it.category).wireValue }
            .map { (cat, list) ->
                val catSpent = list.sumOf { it.amountCents }
                val limit = summary.categoryLimitsJson[cat]
                TripBudgetCategoryStat(
                    category = cat,
                    spentCents = catSpent,
                    limitCents = limit,
                    remainingCents = limit?.let { it - catSpent },
                    isOverLimit = limit != null && catSpent > limit,
                )
            }
            .sortedByDescending { it.spentCents }
    }
    return summary.copy(
        totalSpentCents = computedSpent,
        remainingCents = remaining,
        isOverBudget = isOver,
        byCategory = categories,
    )
}

/**
 * F5 行前清单模板**追加模式**纯函数：
 * - 100% 保留已有清单条目的顺序与勾选状态（严禁覆盖已有条目）；
 * - 将选中模板中的新条目去重后追加到末尾（初始未勾选 `false`）。
 */
fun appendPackingTemplateItems(
    existingItems: List<Pair<String, Boolean>>,
    selectedTemplates: List<ChinaPackingTemplate>,
): List<Pair<String, Boolean>> {
    if (selectedTemplates.isEmpty()) return existingItems
    val merged = existingItems.toMutableList()
    val existingNames = existingItems.map { it.first.trim() }.filter { it.isNotEmpty() }.toMutableSet()
    for (template in selectedTemplates) {
        for (rawItem in template.items) {
            val clean = rawItem.trim()
            if (clean.isNotEmpty() && existingNames.add(clean)) {
                merged.add(clean to false)
            }
        }
    }
    return merged
}
