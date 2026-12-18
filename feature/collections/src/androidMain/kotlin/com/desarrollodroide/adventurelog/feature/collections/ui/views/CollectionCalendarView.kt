package com.desarrollodroide.adventurelog.feature.collections.ui.views

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.desarrollodroide.adventurelog.feature.collections.ui.state.AgendaDay
import com.desarrollodroide.adventurelog.feature.collections.ui.state.AgendaEntry
import com.desarrollodroide.adventurelog.feature.collections.ui.state.AgendaKind

/**
 * The collection's dated items in order, one block per day.
 *
 * An agenda rather than a month grid, for the same reason the app's own Calendar screen is one: a
 * trip is a handful of days with a few things on each, and a grid spends most of a phone screen
 * drawing the empty ones.
 */
@Composable
fun CollectionCalendarView(
    days: List<AgendaDay>,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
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
    CalendarCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(52.dp)
                    .background(
                        MaterialTheme.colorScheme.primaryContainer,
                        RoundedCornerShape(12.dp)
                    )
                    .padding(vertical = 6.dp)
            ) {
                Text(
                    text = weekdayName(day.day.dayOfWeek.ordinal),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = day.day.dayOfMonth.toString(),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = monthName(day.day.monthNumber).take(3),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                day.entries.forEach { entry -> EntryRow(entry) }
            }
        }
    }
}

@Composable
private fun EntryRow(entry: AgendaEntry) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = when (entry.kind) {
                AgendaKind.VISIT -> Icons.Default.Place
                AgendaKind.CHECK_IN -> Icons.Default.Hotel
                AgendaKind.CHECK_OUT -> Icons.Default.Logout
                AgendaKind.TRANSPORT -> Icons.Default.Flight
            },
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Column {
            Text(
                text = entry.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            entry.subtitle?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun EmptyCalendar() {
    CalendarCard {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.CalendarMonth,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(40.dp)
            )
            Text(
                text = "暂无带日期的安排",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "给地点添加到访日期，或为住宿设置入住日期后，就会显示在这里。",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CalendarCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) { content() }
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
