package com.desarrollodroide.adventurelog.feature.collections.ui.views

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.desarrollodroide.adventurelog.feature.collections.localizedAgendaSubtitle
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsIconBadge
import com.desarrollodroide.adventurelog.feature.collections.ui.state.AgendaDay
import com.desarrollodroide.adventurelog.feature.collections.ui.state.AgendaEntry
import com.desarrollodroide.adventurelog.feature.collections.ui.state.AgendaKind
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 行程日历按天议程列表（纯 Miuix 0.9.4 实现）。
 */
@Composable
fun CollectionCalendarView(
    days: List<AgendaDay>,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (days.isEmpty()) {
            EmptyCalendar()
            return@Column
        }
        days.forEach { day -> DayCard(day) }
    }
}

@Composable
private fun DayCard(day: AgendaDay) {
    val colors = MiuixTheme.colorScheme
    CalendarCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(54.dp)
                    .squircleBackground(color = colors.primaryContainer, cornerRadius = 12.dp)
                    .padding(vertical = 8.dp),
            ) {
                Text(
                    text = weekdayName(day.day.dayOfWeek.ordinal),
                    style = MiuixTheme.textStyles.footnote1,
                    color = colors.onPrimaryContainer,
                )
                Text(
                    text = day.day.dayOfMonth.toString(),
                    style = MiuixTheme.textStyles.title3,
                    fontWeight = FontWeight.Bold,
                    color = colors.onPrimaryContainer,
                )
                Text(
                    text = monthName(day.day.monthNumber),
                    style = MiuixTheme.textStyles.footnote2,
                    color = colors.onPrimaryContainer,
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                day.entries.forEach { entry -> EntryRow(entry) }
            }
        }
    }
}

@Composable
private fun EntryRow(entry: AgendaEntry) {
    val colors = MiuixTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = when (entry.kind) {
                AgendaKind.VISIT -> ChinaIcons.Location
                AgendaKind.CHECK_IN -> ChinaIcons.Home
                AgendaKind.CHECK_OUT -> ChinaIcons.Forward
                AgendaKind.TRANSPORT -> ChinaIcons.World
            },
            contentDescription = null,
            tint = colors.primary,
            modifier = Modifier.size(19.dp),
        )
        Column {
            Text(
                text = entry.title,
                style = MiuixTheme.textStyles.body1,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurfaceContainer,
            )
            localizedAgendaSubtitle(entry.subtitle)?.let {
                Text(
                    text = it,
                    style = MiuixTheme.textStyles.footnote1,
                    color = colors.onSurfaceVariantSummary,
                )
            }
        }
    }
}

@Composable
private fun EmptyCalendar() {
    val colors = MiuixTheme.colorScheme
    CalendarCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CollectionsIconBadge(
                icon = ChinaIcons.Calendar,
                size = 52.dp,
                iconSize = 26.dp,
                cornerRadius = 16.dp,
            )
            Text(
                text = "暂无带日期的安排",
                style = MiuixTheme.textStyles.title4,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurfaceContainer,
            )
            Text(
                text = "给地点添加到访日期，或为住宿设置入住日期后，就会显示在这里。",
                style = MiuixTheme.textStyles.body2,
                textAlign = TextAlign.Center,
                color = colors.onSurfaceVariantSummary,
            )
        }
    }
}

@Composable
private fun CalendarCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        insideMargin = PaddingValues(16.dp),
    ) {
        content()
    }
}

private fun monthName(month: Int): String = when (month) {
    1 -> "1月"; 2 -> "2月"; 3 -> "3月"; 4 -> "4月"
    5 -> "5月"; 6 -> "6月"; 7 -> "7月"; 8 -> "8月"
    9 -> "9月"; 10 -> "10月"; 11 -> "11月"; else -> "12月"
}

private fun weekdayName(ordinal: Int): String = when (ordinal) {
    0 -> "周一"; 1 -> "周二"; 2 -> "周三"; 3 -> "周四"
    4 -> "周五"; 5 -> "周六"; else -> "周日"
}
