package com.desarrollodroide.adventurelog.feature.detail.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.desarrollodroide.adventurelog.core.model.Visit
import com.desarrollodroide.adventurelog.core.model.isAllDayVisit
import com.desarrollodroide.adventurelog.core.model.visitBoundText
import com.desarrollodroide.adventurelog.core.model.visitLocalDateTime
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val MONTH_NAMES = listOf("1月", "2月", "3月", "4月", "5月", "6月", "7月", "8月", "9月", "10月", "11月", "12月")

/** 将 ISO 日期格式化为中文长日期（如 "2026年7月5日"），格式异常时返回原值。 */
internal fun longDate(iso: String): String {
    val parts = iso.substringBefore('T').split("-")
    val month = parts.getOrNull(1)?.toIntOrNull()?.let { MONTH_NAMES.getOrNull(it - 1) }
    val day = parts.getOrNull(2)?.toIntOrNull()
    return if (parts.size == 3 && month != null && day != null) "${parts[0]}年${month}${day}日" else iso
}

/**
 * 地点到访记录列表（纯 Miuix 0.9.4 分组卡片 + 超椭圆日期牌）。
 * 最近一次到访以主题主色高亮展示。
 */
@Composable
fun VisitsSection(
    visits: List<Visit>,
    modifier: Modifier = Modifier,
) {
    if (visits.isEmpty()) return
    val colors = MiuixTheme.colorScheme
    val latest = visits.maxByOrNull { it.startDate.orEmpty() }

    Card(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        insideMargin = PaddingValues(0.dp),
    ) {
        visits.forEachIndexed { index, visit ->
            VisitRow(visit = visit, highlighted = visit === latest)
            if (index < visits.lastIndex) {
                HorizontalDivider(
                    modifier = Modifier.padding(start = 74.dp, end = 16.dp),
                    color = colors.dividerLine.copy(alpha = 0.45f),
                )
            }
        }
    }
}

@Composable
private fun VisitRow(visit: Visit, highlighted: Boolean) {
    val colors = MiuixTheme.colorScheme
    val allDay = isAllDayVisit(visit.startDate, visit.endDate)
    val zone = visit.timezone.takeUnless { allDay }
    val start = visitLocalDateTime(visit.startDate, zone)
    val end = visitLocalDateTime(visit.endDate, zone)
    val parts = start?.substringBefore('T')?.split("-").orEmpty()
    val month = parts.getOrNull(1)?.toIntOrNull()?.let { MONTH_NAMES.getOrNull(it - 1) }
    val day = parts.getOrNull(2)?.toIntOrNull()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (month != null && day != null) {
            DetailDateTile(month = month, day = day, highlighted = highlighted)
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = when {
                    start == null -> "无日期"
                    allDay -> longDate(start)
                    else -> "自 ${visitBoundText(start)}"
                },
                style = MiuixTheme.textStyles.body1,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurfaceContainer,
            )
            val detail = listOfNotNull(
                if (allDay) "全天" else end?.let { "至 ${visitBoundText(it)}" },
                visit.timezone?.takeIf { it.isNotBlank() }?.substringAfterLast('/')?.replace('_', ' '),
            ).joinToString(" · ")
            if (detail.isNotEmpty()) {
                Text(
                    text = detail,
                    style = MiuixTheme.textStyles.footnote1,
                    color = colors.onSurfaceVariantSummary,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            visit.notes?.takeIf { it.isNotBlank() }?.let { notes ->
                Text(
                    text = notes,
                    style = MiuixTheme.textStyles.body2,
                    color = colors.onSurfaceVariantSummary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}
