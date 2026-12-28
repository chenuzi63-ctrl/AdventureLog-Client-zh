package com.adventurelog.china.ui.share

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale

const val SHARE_CARD_BRAND_FOOTER: String = "旅迹 · 本地记录"
const val MAX_TRIP_TIMELINE_STOPS: Int = 6
const val MAX_SHARE_TITLE_CHARS: Int = 36
const val MAX_SHARE_NOTE_CHARS: Int = 120
const val MAX_SHARE_STOP_TITLE_CHARS: Int = 24
const val MAX_SHARE_ADDRESS_CHARS: Int = 44

private const val DEFAULT_LOCATION_TITLE = "未命名地点"
private const val DEFAULT_TRIP_TITLE = "未命名行程"

/** 地点本地纯图文分享卡输入数据（纯 JVM 模型）。 */
data class LocationShareCardData(
    val name: String,
    val categoryLabel: String? = null,
    val regionOrAddress: String? = null,
    val rating: Double? = null,
    val visitedDate: String? = null,
    val note: String? = null,
    val coverImageUri: String? = null,
    val isVisited: Boolean = false,
)

/** 行程时间线站点输入数据（纯 JVM 模型）。 */
data class TripShareStopData(
    val title: String,
    val subtitle: String? = null,
    val dateLabel: String? = null,
)

/** 行程本地纯图文分享卡输入数据（纯 JVM 模型）。 */
data class TripShareCardData(
    val title: String,
    val startDate: String? = null,
    val endDate: String? = null,
    val dayCount: Int? = computeInclusiveDayCount(startDate, endDate),
    val stops: List<TripShareStopData> = emptyList(),
    val totalLocationCount: Int? = null,
    val summaryNote: String? = null,
    val itinerary: List<TripShareStopData> = emptyList(),
    val itineraryCount: Int? = null,
    val budgetLabel: String? = null,
)

/** 格式化与截断后的地点分享卡展示模型。 */
data class FormattedLocationShareCard(
    val displayTitle: String,
    val categoryLabel: String?,
    val regionOrAddress: String?,
    val ratingText: String?,
    val stars: Float?,
    val isVisited: Boolean,
    val visitedDateText: String?,
    val noteText: String?,
    val hasCoverImage: Boolean,
    val coverImageUri: String?,
    val footerText: String = SHARE_CARD_BRAND_FOOTER,
)

/** 格式化与截断后的行程站点条目。 */
data class FormattedTripStop(
    val index: Int,
    val displayTitle: String,
    val subtitle: String?,
    val dateLabel: String?,
)

/** 格式化与截断后的行程分享卡展示模型。 */
data class FormattedTripShareCard(
    val displayTitle: String,
    val dateRangeText: String?,
    val locationCount: Int,
    val dayCount: Int?,
    val summaryLine: String,
    val itineraryCount: Int?,
    val budgetLabel: String?,
    val visibleStops: List<FormattedTripStop>,
    val overflowStopCount: Int,
    val overflowBadgeText: String?,
    val noteText: String?,
    val footerText: String = SHARE_CARD_BRAND_FOOTER,
)

/** 规范空白字符并按最大字符数截断（超出末尾补省略号 `…`）。 */
fun truncateShareText(raw: String, maxChars: Int): String {
    val normalized = raw
        .replace(Regex("[\\r\\n\\t]+"), " ")
        .replace(Regex(" {2,}"), " ")
        .trim()
    if (maxChars <= 0 || normalized.length <= maxChars) return normalized
    if (maxChars == 1) return "…"
    val last = maxChars - 1
    val end = if (normalized[last - 1].isHighSurrogate()) last - 1 else last
    return normalized.take(end).trimEnd() + "…"
}

/** 格式化地点分享卡数据：空标题兜底、长文案截断、评分收敛与无封面标记。 */
fun formatLocationShareCard(data: LocationShareCardData): FormattedLocationShareCard {
    val cleanTitle = truncateShareText(data.name, MAX_SHARE_TITLE_CHARS)
        .ifEmpty { DEFAULT_LOCATION_TITLE }
    val cleanCategory = data.categoryLabel
        ?.let { truncateShareText(it, 16) }
        ?.takeIf { it.isNotEmpty() }
    val cleanAddress = data.regionOrAddress
        ?.let { truncateShareText(it, MAX_SHARE_ADDRESS_CHARS) }
        ?.takeIf { it.isNotEmpty() }
    val rating = data.rating
        ?.takeIf { it.isFinite() && it > 0.0 }
        ?.coerceIn(0.0, 5.0)
    val ratingText = rating?.let { String.format(Locale.US, "%.1f 分", it) }
    val cleanDate = data.visitedDate
        ?.let { truncateShareText(it, 24) }
        ?.takeIf { it.isNotEmpty() }
    val cleanNote = data.note
        ?.let { truncateShareText(it, MAX_SHARE_NOTE_CHARS) }
        ?.takeIf { it.isNotEmpty() }
    val cleanCoverUri = data.coverImageUri
        ?.trim()
        ?.takeIf { it.isNotEmpty() }

    return FormattedLocationShareCard(
        displayTitle = cleanTitle,
        categoryLabel = cleanCategory,
        regionOrAddress = cleanAddress,
        ratingText = ratingText,
        stars = rating?.toFloat(),
        isVisited = data.isVisited || cleanDate != null,
        visitedDateText = cleanDate,
        noteText = cleanNote,
        hasCoverImage = cleanCoverUri != null,
        coverImageUri = cleanCoverUri,
        footerText = SHARE_CARD_BRAND_FOOTER,
    )
}

/** 格式化行程分享卡数据：日期区间合并、前 6 站时间线截断与溢出计数。 */
fun formatTripShareCard(data: TripShareCardData): FormattedTripShareCard {
    val cleanTitle = truncateShareText(data.title, MAX_SHARE_TITLE_CHARS)
        .ifEmpty { DEFAULT_TRIP_TITLE }
    val dateRangeText = formatTripDateRange(data.startDate, data.endDate)
    // 日程可多于关联地点，不能以时间线长度推断地点数。
    val locationCount = maxOf(data.totalLocationCount ?: 0, data.stops.count { it.title.isNotBlank() })
    val itineraryCount = data.itineraryCount?.coerceAtLeast(data.itinerary.size)
        ?: data.itinerary.size.takeIf { it > 0 }
    val itineraryRows = data.itinerary.count { it.title.isNotBlank() }
    val visibleStops = (data.itinerary.asSequence() + data.stops.asSequence())
        .filter { it.title.isNotBlank() }
        .take(MAX_TRIP_TIMELINE_STOPS)
        .mapIndexed { idx, stop ->
            FormattedTripStop(
                index = idx + 1,
                displayTitle = truncateShareText(stop.title, MAX_SHARE_STOP_TITLE_CHARS),
                subtitle = stop.subtitle?.let { truncateShareText(it, 28) }?.takeIf { it.isNotEmpty() },
                dateLabel = stop.dateLabel?.let { truncateShareText(it, 24) }?.takeIf { it.isNotEmpty() },
            )
        }.toList()
    val overflowStopCount = (locationCount + itineraryRows - visibleStops.size).coerceAtLeast(0)
    val overflowBadgeText = when {
        overflowStopCount == 0 -> null
        itineraryRows > 0 -> "还有 $overflowStopCount 项未展开"
        else -> "还有 $overflowStopCount 站未展开"
    }
    val validDayCount = data.dayCount?.takeIf { it > 0 }
    val summaryParts = buildList {
        add("共 $locationCount 个地点")
        if (validDayCount != null) add("$validDayCount 天")
        if (itineraryCount != null) add("$itineraryCount 项日程")
        data.budgetLabel?.let { add("预算 $it") }
    }
    val cleanNote = data.summaryNote
        ?.let { truncateShareText(it, MAX_SHARE_NOTE_CHARS) }
        ?.takeIf { it.isNotEmpty() }

    return FormattedTripShareCard(
        displayTitle = cleanTitle,
        dateRangeText = dateRangeText,
        locationCount = locationCount,
        itineraryCount = itineraryCount,
        budgetLabel = data.budgetLabel,
        dayCount = validDayCount,
        summaryLine = summaryParts.joinToString(" · "),
        visibleStops = visibleStops,
        overflowStopCount = overflowStopCount,
        overflowBadgeText = overflowBadgeText,
        noteText = cleanNote,
        footerText = SHARE_CARD_BRAND_FOOTER,
    )
}

/** 构造地点分享卡纯文本摘要（用于系统分享附带文案或降级分享）。 */
fun buildLocationShareText(card: FormattedLocationShareCard): String = buildString {
    append(card.displayTitle)
    card.categoryLabel?.let { append(" · ").append(it) }
    card.regionOrAddress?.let { append("\n位置：").append(it) }
    val visit = card.visitedDateText?.let { "到访 $it" } ?: "已到访".takeIf { card.isVisited }
    val meta = listOfNotNull(card.ratingText?.let { "评分 $it" }, visit)
    if (meta.isNotEmpty()) append("\n").append(meta.joinToString(" · "))
    card.noteText?.let { append("\n").append(it) }
    append("\n—— ").append(card.footerText)
}

/** 构造行程分享卡纯文本摘要（用于系统分享附带文案或降级分享）。 */
fun buildTripShareText(card: FormattedTripShareCard): String = buildString {
    append(card.displayTitle)
    card.dateRangeText?.let { append("\n日期：").append(it) }
    append("\n").append(card.summaryLine)
    if (card.visibleStops.isNotEmpty()) {
        append("\n精选行程：")
        card.visibleStops.forEach { stop ->
            append("\n").append(stop.index).append(". ").append(stop.displayTitle)
        }
        card.overflowBadgeText?.let { append("\n").append(it) }
    }
    append("\n—— ").append(card.footerText)
}

private fun formatTripDateRange(startDate: String?, endDate: String?): String? {
    val start = startDate?.let { truncateShareText(it, 24) }?.takeIf { it.isNotEmpty() }
    val end = endDate?.let { truncateShareText(it, 24) }?.takeIf { it.isNotEmpty() }
    return when {
        start != null && end != null && start == end -> start
        start != null && end != null -> "$start — $end"
        start != null -> "$start 出发"
        end != null -> "截至 $end"
        else -> null
    }
}

private fun computeInclusiveDayCount(startDate: String?, endDate: String?): Int? {
    if (startDate.isNullOrBlank() || endDate.isNullOrBlank()) return null
    return runCatching {
        val start = LocalDate.parse(startDate)
        val end = LocalDate.parse(endDate)
        val days = ChronoUnit.DAYS.between(start, end) + 1L
        days.takeIf { it > 0L }?.toInt()
    }.getOrNull()
}

internal fun ShareCardLayout.locationCard(card: FormattedLocationShareCard) {
    heading("地点卡片", card.displayTitle)
    val visit = card.visitedDateText?.let { "已到访 · $it" } ?: "已到访".takeIf { card.isVisited }
    badges(listOfNotNull(card.categoryLabel, visit))
    if (card.stars != null && card.ratingText != null) rating(card.stars, card.ratingText)
    card.regionOrAddress?.let { paragraph("位置 · $it", lines = 3) }
    card.noteText?.let {
        section("旅行笔记")
        paragraph(it)
    }
}

internal fun ShareCardLayout.tripCard(card: FormattedTripShareCard) {
    heading("行程卡片", card.displayTitle)
    badges(listOfNotNull(card.dateRangeText, card.dayCount?.let { "$it 天" }))
    card.noteText?.let { paragraph(it) }
    metrics(buildList {
        add("关联地点" to card.locationCount.toString())
        card.itineraryCount?.let { add("日程" to it.toString()) }
        card.budgetLabel?.let { add("总预算" to it) }
    })
    if (card.visibleStops.isNotEmpty()) {
        section("精选行程")
        card.visibleStops.forEach { stop ->
            entry(stop.index, stop.displayTitle, listOfNotNull(stop.dateLabel, stop.subtitle).joinToString(" · "))
        }
        card.overflowBadgeText?.let { paragraph(it) }
    }
}
