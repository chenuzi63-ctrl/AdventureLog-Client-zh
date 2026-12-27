// Phase 4-1B：纯 Miuix 0.9.4 地点与行程本地纯图文分享卡
// 无状态纯展示组件 + 纯 JVM 可测数据格式化/截断模型。
// 约束：零 material3 / 旧 Super* / miuix-icons-symbol；纯图文无二维码；不生成 PDF。

package com.adventurelog.china.ui.share

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import java.util.Locale

const val SHARE_CARD_BRAND_FOOTER: String = "旅迹 · 本地记录"
const val MAX_TRIP_TIMELINE_STOPS: Int = 6
const val MAX_SHARE_TITLE_CHARS: Int = 36
const val MAX_SHARE_NOTE_CHARS: Int = 120
const val MAX_SHARE_STOP_TITLE_CHARS: Int = 24
const val MAX_SHARE_ADDRESS_CHARS: Int = 44

private const val DEFAULT_LOCATION_TITLE = "未命名地点"
private const val DEFAULT_TRIP_TITLE = "未命名行程"
private const val TABULAR_FIGURES = "tnum"

private val CardCornerRadius = 24.dp
private val CardPadding = 20.dp
private val TagCornerRadius = 8.dp
private val TileCornerRadius = 14.dp
private val CoverCornerRadius = 18.dp
private val CoverHeight = 184.dp

/** 地点本地纯图文分享卡输入数据（纯 JVM 模型）。 */
data class LocationShareCardData(
    val name: String,
    val categoryLabel: String? = null,
    val regionOrAddress: String? = null,
    val rating: Double? = null,
    val visitedDate: String? = null,
    val note: String? = null,
    val coverImageUri: String? = null,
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
    val dayCount: Int? = null,
    val stops: List<TripShareStopData> = emptyList(),
    val totalLocationCount: Int? = null,
    val summaryNote: String? = null,
)

/** 格式化与截断后的地点分享卡展示模型。 */
data class FormattedLocationShareCard(
    val displayTitle: String,
    val categoryLabel: String?,
    val regionOrAddress: String?,
    val ratingText: String?,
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
    return normalized.take(maxChars - 1).trimEnd() + "…"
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
    val ratingText = data.rating
        ?.takeIf { it.isFinite() && it > 0.0 }
        ?.coerceIn(0.0, 5.0)
        ?.let { String.format(Locale.US, "%.1f 分", it) }
    val cleanDate = data.visitedDate
        ?.trim()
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
    val sanitizedStops = data.stops
        .mapNotNull { stop ->
            val title = truncateShareText(stop.title, MAX_SHARE_STOP_TITLE_CHARS)
            if (title.isEmpty()) {
                null
            } else {
                Triple(
                    title,
                    stop.subtitle?.let { truncateShareText(it, 28) }?.takeIf { it.isNotEmpty() },
                    stop.dateLabel?.trim()?.takeIf { it.isNotEmpty() },
                )
            }
        }
    val visibleStops = sanitizedStops
        .take(MAX_TRIP_TIMELINE_STOPS)
        .mapIndexed { idx, (title, subtitle, dateLabel) ->
            FormattedTripStop(
                index = idx + 1,
                displayTitle = title,
                subtitle = subtitle,
                dateLabel = dateLabel,
            )
        }
    val effectiveLocationCount = (data.totalLocationCount ?: sanitizedStops.size)
        .coerceAtLeast(sanitizedStops.size)
        .coerceAtLeast(0)
    val overflowStopCount = (effectiveLocationCount - visibleStops.size).coerceAtLeast(0)
    val overflowBadgeText = if (overflowStopCount > 0) {
        "还有 $overflowStopCount 站未展开"
    } else {
        null
    }
    val validDayCount = data.dayCount?.takeIf { it > 0 }
    val summaryParts = buildList {
        add("共 $effectiveLocationCount 个地点")
        if (validDayCount != null) add("$validDayCount 天")
    }
    val cleanNote = data.summaryNote
        ?.let { truncateShareText(it, MAX_SHARE_NOTE_CHARS) }
        ?.takeIf { it.isNotEmpty() }

    return FormattedTripShareCard(
        displayTitle = cleanTitle,
        dateRangeText = dateRangeText,
        locationCount = effectiveLocationCount,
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
    val meta = listOfNotNull(card.ratingText?.let { "评分 $it" }, card.visitedDateText?.let { "到访 $it" })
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
        append("\n精选站点：")
        card.visibleStops.forEach { stop ->
            append("\n").append(stop.index).append(". ").append(stop.displayTitle)
        }
        card.overflowBadgeText?.let { append("\n").append(it) }
    }
    append("\n—— ").append(card.footerText)
}

private fun formatTripDateRange(startDate: String?, endDate: String?): String? {
    val start = startDate?.trim()?.takeIf { it.isNotEmpty() }
    val end = endDate?.trim()?.takeIf { it.isNotEmpty() }
    return when {
        start != null && end != null && start == end -> start
        start != null && end != null -> "$start — $end"
        start != null -> "$start 出发"
        end != null -> "截至 $end"
        else -> null
    }
}

/**
 * 纯 Miuix 0.9.4 地点本地纯图文分享卡（无二维码、无 PDF）。
 *
 * 封面渲染优先级：[coverImageBitmap] > [coverContent] > 优雅渐变兜底。
 */
@Composable
fun LocationShareCard(
    data: LocationShareCardData,
    modifier: Modifier = Modifier,
    coverImageBitmap: ImageBitmap? = null,
    coverContent: (@Composable BoxScope.() -> Unit)? = null,
) {
    val formatted = formatLocationShareCard(data)
    val colorScheme = MiuixTheme.colorScheme

    Card(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = CardCornerRadius,
        insideMargin = PaddingValues(0.dp),
        pressFeedbackType = PressFeedbackType.None,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = CardPadding, end = CardPadding, top = 20.dp, bottom = 18.dp),
        ) {
            // ── 顶部封面区（有图展示封面，无图优雅渐变兜底） ──
            LocationCoverBanner(
                title = formatted.displayTitle,
                categoryLabel = formatted.categoryLabel,
                coverImageBitmap = coverImageBitmap,
                coverContent = coverContent,
            )

            Spacer(modifier = Modifier.height(16.dp))

            // ── 标签与评分行 ──
            if (formatted.categoryLabel != null || formatted.ratingText != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    formatted.categoryLabel?.let { label ->
                        ShareCardPill(
                            text = label,
                            containerColor = colorScheme.primaryContainer,
                            contentColor = colorScheme.onPrimaryContainer,
                        )
                    }
                    formatted.ratingText?.let { rating ->
                        ShareCardPill(
                            text = "★ $rating",
                            containerColor = colorScheme.secondaryContainer,
                            contentColor = colorScheme.onSurfaceContainer,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            // ── 地点名称 ──
            Text(
                text = formatted.displayTitle,
                style = MiuixTheme.textStyles.title2,
                fontWeight = FontWeight.Bold,
                color = colorScheme.onSurfaceContainer,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            // ── 省市/地址与到访日期 ──
            formatted.regionOrAddress?.let { address ->
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = address,
                    style = MiuixTheme.textStyles.body2,
                    color = colorScheme.onSurfaceContainerVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            formatted.visitedDateText?.let { dateText ->
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "到访日期：$dateText",
                    style = MiuixTheme.textStyles.footnote1.tabular(),
                    color = colorScheme.onSurfaceContainerVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // ── 简短备注 ──
            formatted.noteText?.let { note ->
                Spacer(modifier = Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .squircleBackground(
                            color = colorScheme.surfaceContainerHigh,
                            cornerRadius = TileCornerRadius,
                        )
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                ) {
                    Text(
                        text = note,
                        style = MiuixTheme.textStyles.body2,
                        color = colorScheme.onSurfaceContainer,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // ── 底部落款 ──
            ShareCardFooter(footerText = formatted.footerText)
        }
    }
}

/**
 * 纯 Miuix 0.9.4 行程本地纯图文分享卡（无二维码、无 PDF）。
 *
 * 展示行程标题、起止日期、包含地点数/天数摘要与精选站点时间线（最多 6 站 + 溢出计数）。
 */
@Composable
fun TripShareCard(
    data: TripShareCardData,
    modifier: Modifier = Modifier,
) {
    val formatted = formatTripShareCard(data)
    val colorScheme = MiuixTheme.colorScheme

    Card(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = CardCornerRadius,
        insideMargin = PaddingValues(0.dp),
        pressFeedbackType = PressFeedbackType.None,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = CardPadding, end = CardPadding, top = 22.dp, bottom = 18.dp),
        ) {
            // ── 顶部标识与行程标题 ──
            ShareCardPill(
                text = "行程记录",
                containerColor = colorScheme.primaryContainer,
                contentColor = colorScheme.onPrimaryContainer,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = formatted.displayTitle,
                style = MiuixTheme.textStyles.title2,
                fontWeight = FontWeight.Bold,
                color = colorScheme.onSurfaceContainer,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            formatted.dateRangeText?.let { range ->
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = range,
                    style = MiuixTheme.textStyles.footnote1.tabular(),
                    color = colorScheme.onSurfaceContainerVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // ── 摘要统计磁贴（地点数 / 天数） ──
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TripSummaryTile(
                    value = "${formatted.locationCount}",
                    label = "包含地点",
                    modifier = Modifier.weight(1f),
                )
                formatted.dayCount?.let { days ->
                    TripSummaryTile(
                        value = "$days",
                        label = "行程天数",
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // ── 精选站点时间线（最多 6 站 + 溢出提示） ──
            if (formatted.visibleStops.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = colorScheme.dividerLine)
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "精选站点时间线",
                    style = MiuixTheme.textStyles.footnote1,
                    fontWeight = FontWeight.Medium,
                    color = colorScheme.onSurfaceContainerVariant,
                    maxLines = 1,
                )
                Spacer(modifier = Modifier.height(10.dp))

                Column(modifier = Modifier.fillMaxWidth()) {
                    formatted.visibleStops.forEachIndexed { idx, stop ->
                        TripTimelineRow(
                            stop = stop,
                            isLast = idx == formatted.visibleStops.lastIndex,
                        )
                    }
                }

                formatted.overflowBadgeText?.let { overflowText ->
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .squircleBackground(
                                color = colorScheme.secondaryContainer,
                                cornerRadius = 12.dp,
                            )
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = overflowText,
                            style = MiuixTheme.textStyles.footnote1.tabular(),
                            fontWeight = FontWeight.Medium,
                            color = colorScheme.onSurfaceContainerVariant,
                            maxLines = 1,
                        )
                    }
                }
            }

            // ── 可选行程摘要备注 ──
            formatted.noteText?.let { note ->
                Spacer(modifier = Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .squircleBackground(
                            color = colorScheme.surfaceContainerHigh,
                            cornerRadius = TileCornerRadius,
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = note,
                        style = MiuixTheme.textStyles.body2,
                        color = colorScheme.onSurfaceContainer,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // ── 底部落款 ──
            ShareCardFooter(footerText = formatted.footerText)
        }
    }
}

@Composable
private fun LocationCoverBanner(
    title: String,
    categoryLabel: String?,
    coverImageBitmap: ImageBitmap?,
    coverContent: (@Composable BoxScope.() -> Unit)?,
) {
    val colorScheme = MiuixTheme.colorScheme
    val gradient = Brush.linearGradient(
        colors = listOf(
            colorScheme.primaryContainer,
            colorScheme.secondaryContainer,
            colorScheme.surfaceContainerHigh,
        ),
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(CoverHeight)
            .squircleBackground(
                color = colorScheme.surfaceContainerHigh,
                cornerRadius = CoverCornerRadius,
            )
            .background(brush = gradient),
        contentAlignment = Alignment.Center,
    ) {
        when {
            coverImageBitmap != null -> {
                Image(
                    bitmap = coverImageBitmap,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            coverContent != null -> {
                coverContent()
            }
            else -> {
                // 无封面图时的优雅渐变兜底：居中大号首字徽标 + 克制说明
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 24.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(colorScheme.primary.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = title.firstOrNull()?.toString() ?: "旅",
                            style = MiuixTheme.textStyles.title2,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.primary,
                            maxLines = 1,
                        )
                    }
                    Text(
                        text = categoryLabel ?: "本地地点足迹",
                        style = MiuixTheme.textStyles.footnote1,
                        color = colorScheme.onSurfaceContainerVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun ShareCardPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
) {
    Box(
        modifier = Modifier
            .squircleBackground(
                color = containerColor,
                cornerRadius = TagCornerRadius,
            )
            .padding(horizontal = 9.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MiuixTheme.textStyles.footnote1.tabular(),
            fontWeight = FontWeight.Medium,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun TripSummaryTile(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MiuixTheme.colorScheme
    Column(
        modifier = modifier
            .squircleBackground(
                color = colorScheme.surfaceContainerHigh,
                cornerRadius = TileCornerRadius,
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Text(
            text = value,
            style = MiuixTheme.textStyles.title2.tabular(),
            fontWeight = FontWeight.SemiBold,
            color = colorScheme.onSurfaceContainer,
            maxLines = 1,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MiuixTheme.textStyles.footnote1,
            color = colorScheme.onSurfaceContainerVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun TripTimelineRow(
    stop: FormattedTripStop,
    isLast: Boolean,
) {
    val colorScheme = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        verticalAlignment = Alignment.Top,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .width(24.dp)
                .fillMaxHeight(),
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "${stop.index}",
                    style = MiuixTheme.textStyles.footnote2.tabular(),
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onPrimaryContainer,
                    maxLines = 1,
                )
            }
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(1.5.dp)
                        .weight(1f)
                        .padding(vertical = 2.dp)
                        .background(colorScheme.dividerLine),
                )
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = if (isLast) 0.dp else 12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stop.displayTitle,
                    style = MiuixTheme.textStyles.body2,
                    fontWeight = FontWeight.Medium,
                    color = colorScheme.onSurfaceContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                stop.dateLabel?.let { date ->
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = date,
                        style = MiuixTheme.textStyles.footnote2.tabular(),
                        color = colorScheme.onSurfaceContainerVariant,
                        maxLines = 1,
                    )
                }
            }
            stop.subtitle?.let { sub ->
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = sub,
                    style = MiuixTheme.textStyles.footnote2,
                    color = colorScheme.onSurfaceContainerVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ShareCardFooter(footerText: String) {
    val colorScheme = MiuixTheme.colorScheme
    Spacer(modifier = Modifier.height(16.dp))
    HorizontalDivider(color = colorScheme.dividerLine)
    Spacer(modifier = Modifier.height(10.dp))
    Text(
        text = footerText,
        modifier = Modifier.fillMaxWidth(),
        style = MiuixTheme.textStyles.footnote2,
        color = colorScheme.onSurfaceContainerVariant,
        textAlign = TextAlign.Center,
        maxLines = 1,
    )
}

private fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = TABULAR_FIGURES)
