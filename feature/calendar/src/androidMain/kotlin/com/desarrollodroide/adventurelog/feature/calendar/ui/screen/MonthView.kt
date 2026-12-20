package com.desarrollodroide.adventurelog.feature.calendar.ui.screen

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.desarrollodroide.adventurelog.feature.calendar.CALENDAR_WEEKDAY_SHORT_LABELS
import com.desarrollodroide.adventurelog.feature.calendar.calendarDayCellContentDescription
import com.desarrollodroide.adventurelog.feature.calendar.calendarDayHeading
import com.desarrollodroide.adventurelog.feature.calendar.calendarMonthHeading
import com.desarrollodroide.adventurelog.feature.calendar.viewmodel.CalendarDay
import com.desarrollodroide.adventurelog.feature.calendar.viewmodel.CalendarUiState
import com.desarrollodroide.adventurelog.feature.calendar.viewmodel.EventTarget
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.TabRowDefaults
import top.yukonga.miuix.kmp.basic.TabRowWithContour
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical

/** The calendar's two ways of looking: the agenda list it always had, or a month as a grid. */
enum class CalendarMode { AGENDA, MONTH }

/** The month's days in a Monday-first grid: nulls before the 1st and after the last, whole weeks. */
fun monthCells(year: Int, month: Int): List<LocalDate?> {
    val first = LocalDate(year, month, 1)
    val next = first.plus(DatePeriod(months = 1))
    val length = (next.toEpochDays() - first.toEpochDays()).toInt()
    val lead = first.dayOfWeek.ordinal // Monday = 0
    val cells = List(lead) { null } + (0 until length).map { first.plus(DatePeriod(days = it)) }
    val trail = (7 - cells.size % 7) % 7
    return cells + List(trail) { null }
}

private fun isoDay(value: String): LocalDate? =
    runCatching { LocalDate.parse(value.substringBefore('T')) }.getOrNull()

/** The days covered by events that run over more than one day - a trip, a stay - drawn as a band. */
fun spannedDays(days: List<CalendarDay>): Set<LocalDate> = buildSet {
    days.flatMap { it.events }.forEach { event ->
        val start = isoDay(event.start) ?: return@forEach
        val end = isoDay(event.end) ?: return@forEach
        var day = start
        while (day <= end && end > start) {
            add(day)
            day = day.plus(DatePeriod(days = 1))
        }
    }
}

/** 日程列表 / 月视图 切换分段控件（纯 Miuix 0.9.4 `TabRowWithContour`）。 */
@Composable
fun CalendarModeToggle(
    mode: CalendarMode,
    onMode: (CalendarMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    TabRowWithContour(
        tabs = listOf("日程列表", "月视图"),
        selectedTabIndex = if (mode == CalendarMode.AGENDA) 0 else 1,
        onTabSelected = { index ->
            onMode(if (index == 0) CalendarMode.AGENDA else CalendarMode.MONTH)
        },
        modifier = modifier,
        colors = TabRowDefaults.tabRowColors(
            backgroundColor = colors.surfaceContainerHigh,
            contentColor = colors.onSurfaceVariantSummary,
            selectedBackgroundColor = colors.surfaceContainer,
            selectedContentColor = colors.onSurface,
        ),
    )
}

/**
 * 纯 Miuix 0.9.4 月视图：网格卡片展示整月日期与跨天行程条，底部展示所选日期的日程卡片。
 */
@Composable
fun MonthView(
    state: CalendarUiState,
    onOpen: (EventTarget) -> Unit,
    modifier: Modifier = Modifier,
) {
    val start = state.today ?: state.days.firstOrNull()?.date ?: LocalDate(2026, 1, 1)
    var year by rememberSaveable { mutableIntStateOf(start.year) }
    var month by rememberSaveable { mutableIntStateOf(start.monthNumber) }
    var selected by rememberSaveable { mutableStateOf(state.today?.toString()) }

    val byDate = state.days.associateBy { it.date }
    val spans = spannedDays(state.days)
    val colors = MiuixTheme.colorScheme

    fun shift(by: Int) {
        val moved = LocalDate(year, month, 1).let {
            if (by > 0) it.plus(DatePeriod(months = by)) else it.minus(DatePeriod(months = -by))
        }
        year = moved.year
        month = moved.monthNumber
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .overScrollVertical()
            .verticalScroll(rememberScrollState())
            .padding(top = 6.dp, bottom = 96.dp),
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 22.dp,
            insideMargin = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 6.dp, top = 2.dp, bottom = 10.dp),
            ) {
                Text(
                    text = calendarMonthHeading(year, month),
                    style = MiuixTheme.textStyles.title2,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurfaceContainer,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = { shift(-1) },
                    backgroundColor = colors.secondaryContainer,
                    cornerRadius = 12.dp,
                    minWidth = 36.dp,
                    minHeight = 36.dp,
                ) {
                    Icon(
                        imageVector = ChinaIcons.ChevronBackward,
                        contentDescription = "上个月",
                        tint = colors.onSecondaryContainer,
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(
                    onClick = { shift(1) },
                    backgroundColor = colors.secondaryContainer,
                    cornerRadius = 12.dp,
                    minWidth = 36.dp,
                    minHeight = 36.dp,
                ) {
                    Icon(
                        imageVector = ChinaIcons.ChevronForward,
                        contentDescription = "下个月",
                        tint = colors.onSecondaryContainer,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
            ) {
                CALENDAR_WEEKDAY_SHORT_LABELS.forEach { label ->
                    Text(
                        text = label,
                        modifier = Modifier
                            .weight(1f)
                            .clearAndSetSemantics { },
                        textAlign = TextAlign.Center,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurfaceVariantSummary,
                    )
                }
            }

            monthCells(year, month).chunked(7).forEach { week ->
                Row(Modifier.fillMaxWidth()) {
                    week.forEach { date ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (date != null) {
                                val events = byDate[date]?.events.orEmpty()
                                val inSpan = date in spans
                                val isToday = date == state.today
                                val isSelected = date.toString() == selected

                                if (inSpan) {
                                    val prev = date.minus(DatePeriod(days = 1)) in spans && date.dayOfWeek.ordinal != 0
                                    val next = date.plus(DatePeriod(days = 1)) in spans && date.dayOfWeek.ordinal != 6
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(34.dp)
                                            .clip(
                                                RoundedCornerShape(
                                                    topStart = if (prev) 0.dp else 17.dp,
                                                    bottomStart = if (prev) 0.dp else 17.dp,
                                                    topEnd = if (next) 0.dp else 17.dp,
                                                    bottomEnd = if (next) 0.dp else 17.dp,
                                                ),
                                            )
                                            .background(colors.primaryContainer),
                                    )
                                }

                                val grow by animateFloatAsState(
                                    targetValue = if (isSelected) 1f else 0f,
                                    animationSpec = spring(
                                        dampingRatio = 0.78f,
                                        stiffness = Spring.StiffnessMediumLow,
                                    ),
                                    label = "selectedDay",
                                )
                                if (grow > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .graphicsLayer {
                                                scaleX = grow
                                                scaleY = grow
                                            }
                                            .squircleBackground(
                                                color = colors.primary,
                                                cornerRadius = 13.dp,
                                            ),
                                    )
                                }

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(13.dp))
                                        .then(
                                            if (isToday && !isSelected) {
                                                Modifier.border(
                                                    width = 1.5.dp,
                                                    color = colors.primary,
                                                    shape = RoundedCornerShape(13.dp),
                                                )
                                            } else {
                                                Modifier
                                            },
                                        )
                                        .clickable { selected = date.toString() }
                                        .semantics {
                                            contentDescription = calendarDayCellContentDescription(date, events.size)
                                        },
                                ) {
                                    Text(
                                        text = date.dayOfMonth.toString(),
                                        style = MiuixTheme.textStyles.body2,
                                        fontWeight = if (events.isNotEmpty() || isToday || isSelected) {
                                            FontWeight.Bold
                                        } else {
                                            FontWeight.Normal
                                        },
                                        color = when {
                                            isSelected -> colors.onPrimary
                                            isToday -> colors.primary
                                            inSpan -> colors.onPrimaryContainer
                                            else -> colors.onSurfaceContainer
                                        },
                                    )
                                    if (events.isNotEmpty()) {
                                        Spacer(Modifier.height(2.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(4.5.dp)
                                                .clip(CircleShape)
                                                .background(if (isSelected) colors.onPrimary else colors.primary),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        val day = selected?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        Spacer(Modifier.height(18.dp))
        if (day != null) {
            Text(
                text = calendarDayHeading(day),
                style = MiuixTheme.textStyles.title3,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface,
                modifier = Modifier.padding(start = 4.dp, bottom = 10.dp),
            )
            val events = byDate[day]?.events.orEmpty()
            if (events.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 18.dp,
                    insideMargin = PaddingValues(horizontal = 16.dp, vertical = 18.dp),
                ) {
                    Text(
                        text = "这一天还没有安排。",
                        style = MiuixTheme.textStyles.body2,
                        color = colors.onSurfaceVariantSummary,
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    events.forEach { event ->
                        EventCard(event = event, onOpen = onOpen)
                    }
                }
            }
        }
    }
}
