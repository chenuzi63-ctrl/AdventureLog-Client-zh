package com.desarrollodroide.adventurelog.feature.calendar.ui.screen

import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.desarrollodroide.adventurelog.core.model.CalendarEvent
import com.desarrollodroide.adventurelog.feature.calendar.calendarLongDate
import com.desarrollodroide.adventurelog.feature.calendar.calendarMonthHeading
import com.desarrollodroide.adventurelog.feature.calendar.calendarMonthName
import com.desarrollodroide.adventurelog.feature.calendar.calendarTimeLabel
import com.desarrollodroide.adventurelog.feature.calendar.calendarTodayLabel
import com.desarrollodroide.adventurelog.feature.calendar.calendarTypeLabel
import com.desarrollodroide.adventurelog.feature.calendar.localizeCalendarMessage
import com.desarrollodroide.adventurelog.feature.calendar.ui.components.CalendarDateTile
import com.desarrollodroide.adventurelog.feature.calendar.ui.components.CalendarFilterChip
import com.desarrollodroide.adventurelog.feature.calendar.ui.components.CalendarIconBadge
import com.desarrollodroide.adventurelog.feature.calendar.ui.components.CalendarThemeHost
import com.desarrollodroide.adventurelog.feature.calendar.viewmodel.CalendarDay
import com.desarrollodroide.adventurelog.feature.calendar.viewmodel.CalendarUiState
import com.desarrollodroide.adventurelog.feature.calendar.viewmodel.CalendarViewModel
import com.desarrollodroide.adventurelog.feature.calendar.viewmodel.Earlier
import com.desarrollodroide.adventurelog.feature.calendar.viewmodel.EventTarget
import com.desarrollodroide.adventurelog.feature.calendar.viewmodel.target
import com.desarrollodroide.adventurelog.feature.ui.components.ContentColumn
import com.desarrollodroide.adventurelog.feature.ui.components.HideShellChrome
import com.desarrollodroide.adventurelog.feature.ui.components.LocalShellActionHost
import com.desarrollodroide.adventurelog.feature.ui.components.LocalShellRailActionHost
import com.desarrollodroide.adventurelog.feature.ui.components.MaxContentWidth
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import kotlinx.datetime.LocalDate
import org.koin.compose.viewmodel.koinViewModel
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import top.yukonga.miuix.kmp.utils.overScrollVertical

@Composable
fun CalendarScreenRoute(
    onOpenPlace: (String) -> Unit,
    onOpenCollection: (id: String, name: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel = koinViewModel<CalendarViewModel>()
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    CalendarScreen(
        state = state,
        onToggleType = viewModel::toggleType,
        onClearTypes = viewModel::clearTypes,
        onRetry = viewModel::load,
        onShowEarlier = viewModel::loadEarlier,
        onOpen = { target ->
            when (target) {
                is EventTarget.Place -> onOpenPlace(target.id)
                is EventTarget.Collection -> onOpenCollection(target.id, target.name)
            }
        },
        modifier = modifier,
    )
}

/**
 * 纯 Miuix 0.9.4 日历页面：支持日程列表与月视图切换、类型筛选、历史记录加载与今日定位。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalendarScreen(
    state: CalendarUiState,
    onToggleType: (String) -> Unit,
    onClearTypes: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    onShowEarlier: () -> Unit = {},
    onOpen: (EventTarget) -> Unit = {},
) {
    val onPhoneInShell = LocalShellActionHost.current != null
    val onWideInShell = LocalShellRailActionHost.current != null
    if (onPhoneInShell) {
        HideShellChrome()
    }
    val backDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher

    CalendarThemeHost {
        val colors = MiuixTheme.colorScheme
        val showMiuixTopBar = !onWideInShell
        val eventCount = state.days.sumOf { it.events.size }
        val subtitle = when {
            state.isLoading && state.days.isEmpty() -> "正在同步日程…"
            eventCount > 0 -> "共 $eventCount 项安排"
            else -> ""
        }

        Scaffold(
            modifier = modifier.fillMaxSize(),
            topBar = {
                if (showMiuixTopBar) {
                    SmallTopAppBar(
                        title = "日历",
                        subtitle = subtitle,
                        defaultWindowInsetsPadding = false,
                        navigationIcon = {
                            if (onPhoneInShell && backDispatcher != null) {
                                IconButton(onClick = { backDispatcher.onBackPressed() }) {
                                    Icon(
                                        imageVector = ChinaIcons.Back,
                                        contentDescription = "返回",
                                        tint = colors.onSurface,
                                    )
                                }
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = onRetry,
                                enabled = !state.isLoading,
                            ) {
                                Icon(
                                    imageVector = ChinaIcons.Refresh,
                                    contentDescription = "刷新日程",
                                    tint = colors.onSurface,
                                )
                            }
                        },
                    )
                }
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                when {
                    state.isLoading && state.days.isEmpty() -> CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                    )

                    state.error != null && state.days.isEmpty() -> Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CalendarIconBadge(
                            icon = ChinaIcons.UploadCloud,
                            tint = colors.error,
                        )
                        Text(
                            text = localizeCalendarMessage(state.error),
                            style = MiuixTheme.textStyles.body1,
                            color = colors.onSurface,
                            textAlign = TextAlign.Center,
                        )
                        TextButton(
                            text = "重试",
                            onClick = onRetry,
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                        )
                    }

                    state.isEmpty -> Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CalendarIconBadge(
                            icon = ChinaIcons.Calendar,
                            tint = colors.primary,
                        )
                        Text(
                            text = "暂无带日期的安排",
                            style = MiuixTheme.textStyles.title3,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSurface,
                        )
                        Text(
                            text = "带日期的到访、交通和住宿记录都会显示在这里。",
                            style = MiuixTheme.textStyles.body2,
                            color = colors.onSurfaceVariantSummary,
                            textAlign = TextAlign.Center,
                        )
                    }

                    else -> Column(Modifier.fillMaxSize()) {
                        var mode by rememberSaveable { mutableStateOf(CalendarMode.AGENDA) }
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            CalendarModeToggle(
                                mode = mode,
                                onMode = { mode = it },
                                modifier = Modifier
                                    .widthIn(max = MaxContentWidth)
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                            )
                        }
                        if (mode == CalendarMode.MONTH) {
                            ContentColumn(Modifier.weight(1f)) {
                                MonthView(
                                    state = state,
                                    onOpen = onOpen,
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                )
                            }
                        } else {
                            Box(Modifier.weight(1f)) {
                                val listState = rememberLazyListState()
                                val items = agendaItems(state)

                                LaunchedEffect(state.today, state.selectedTypes) {
                                    val index = todayScrollIndex(state)
                                    if (index > 0) listState.scrollToItem(index)
                                }

                                ContentColumn {
                                    LazyColumn(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .overScrollVertical(),
                                        state = listState,
                                        contentPadding = PaddingValues(
                                            start = 16.dp,
                                            end = 16.dp,
                                            top = 4.dp,
                                            bottom = 96.dp,
                                        ),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        items.forEach { agendaItem ->
                                            item(key = agendaItem.key) {
                                                when (agendaItem) {
                                                    AgendaItem.Chips -> TypeChips(state, onToggleType, onClearTypes)
                                                    AgendaItem.Earlier -> EarlierRow(state, onShowEarlier)
                                                    is AgendaItem.Month -> MonthHeading(agendaItem.date)
                                                    is AgendaItem.Today -> TodayMarker(agendaItem.date)
                                                    is AgendaItem.Day -> DayRow(
                                                        day = agendaItem.day,
                                                        isToday = agendaItem.day.date == state.today,
                                                        onOpen = onOpen,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * One row of the agenda. The list and the index it scrolls to are both read from [agendaItems], so
 * the two cannot disagree about where today is.
 */
internal sealed interface AgendaItem {
    val key: String

    data object Chips : AgendaItem {
        override val key = "chips"
    }

    data object Earlier : AgendaItem {
        override val key = "earlier"
    }

    data class Month(val date: LocalDate) : AgendaItem {
        override val key get() = "month-${monthKey(date)}"
    }

    data class Today(val date: LocalDate) : AgendaItem {
        override val key get() = "today"
    }

    data class Day(val day: CalendarDay) : AgendaItem {
        override val key get() = "day-${day.date}"
    }
}

/**
 * The agenda, top to bottom: the type chips when there is a choice, what is known before the
 * window, then each month's heading and days - with today marked where it falls, even on a date
 * with nothing on it.
 */
internal fun agendaItems(state: CalendarUiState): List<AgendaItem> = buildList {
    if (state.availableTypes.size > 1) add(AgendaItem.Chips)
    val earlier = state.earlier
    if (state.windowStart != null && !(earlier is Earlier.Loaded && earlier.found > 0)) {
        add(AgendaItem.Earlier)
    }

    val today = state.today
    var todayPlaced = today == null
    var lastMonth: String? = null
    state.days.forEach { day ->
        val month = monthKey(day.date)
        val todayGoesHere = !todayPlaced && today != null && day.date >= today
        if (todayGoesHere && monthKey(today!!) != month) {
            add(AgendaItem.Today(today))
            todayPlaced = true
        }
        if (month != lastMonth) {
            lastMonth = month
            add(AgendaItem.Month(day.date))
        }
        if (todayGoesHere && !todayPlaced) {
            add(AgendaItem.Today(today!!))
            todayPlaced = true
        }
        add(AgendaItem.Day(day))
    }
    if (!todayPlaced && today != null) add(AgendaItem.Today(today))
}

private fun monthKey(date: LocalDate) = "${date.year}-${date.monthNumber}"

/** Where each day sits in its run of consecutive days: (index, count), by item key. */
internal fun daySegments(items: List<AgendaItem>): Map<String, Pair<Int, Int>> = buildMap {
    var run = mutableListOf<String>()
    fun flush() {
        run.forEachIndexed { i, key -> put(key, i to run.size) }
        run = mutableListOf()
    }
    items.forEach { if (it is AgendaItem.Day) run.add(it.key) else flush() }
    flush()
}

/** Where the list opens: today's marker. 0 (the top) when there is no today to mark. */
internal fun todayScrollIndex(state: CalendarUiState): Int =
    agendaItems(state).indexOfFirst { it is AgendaItem.Today }.coerceAtLeast(0)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TypeChips(
    state: CalendarUiState,
    onToggleType: (String) -> Unit,
    onClearTypes: () -> Unit,
) {
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val all = state.selectedTypes.isEmpty()
        CalendarFilterChip(
            text = "全部",
            selected = all,
            onClick = onClearTypes,
        )
        state.availableTypes.forEach { type ->
            val on = type in state.selectedTypes
            CalendarFilterChip(
                text = calendarTypeLabel(type),
                selected = on,
                onClick = { onToggleType(type) },
            )
        }
    }
}

@Composable
private fun EarlierRow(state: CalendarUiState, onShowEarlier: () -> Unit) {
    val since = state.windowStart?.let(::calendarLongDate) ?: return
    val colors = MiuixTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        when (val earlier = state.earlier) {
            Earlier.NotAsked -> TextButton(
                text = "显示 $since 之前的全部记录",
                onClick = onShowEarlier,
            )

            Earlier.Loading -> Row(
                modifier = Modifier.padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(size = 18.dp, strokeWidth = 2.dp)
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "正在查找 $since 之前的记录…",
                    style = MiuixTheme.textStyles.body2,
                    color = colors.onSurfaceVariantSummary,
                )
            }

            is Earlier.Failed -> Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = localizeCalendarMessage(earlier.message),
                    style = MiuixTheme.textStyles.body2,
                    color = colors.onSurfaceVariantSummary,
                    textAlign = TextAlign.Center,
                )
                TextButton(
                    text = "重试",
                    onClick = onShowEarlier,
                )
            }

            is Earlier.Loaded -> Text(
                text = "$since 之前没有记录",
                style = MiuixTheme.textStyles.body2,
                color = colors.onSurfaceVariantSummary,
                modifier = Modifier.padding(vertical = 10.dp),
            )
        }
    }
}

@Composable
private fun TodayMarker(date: LocalDate) {
    val color = MiuixTheme.colorScheme.primary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(56.dp)
                .padding(end = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(color),
            )
        }
        Text(
            text = calendarTodayLabel(date),
            style = MiuixTheme.textStyles.footnote1,
            fontWeight = FontWeight.Bold,
            color = color,
        )
        Spacer(Modifier.width(12.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.5.dp)
                .background(color.copy(alpha = 0.45f)),
        )
    }
}

@Composable
private fun MonthHeading(date: LocalDate) {
    Text(
        text = calendarMonthHeading(date.year, date.monthNumber),
        style = MiuixTheme.textStyles.title2,
        fontWeight = FontWeight.Bold,
        color = MiuixTheme.colorScheme.onSurface,
        modifier = Modifier.padding(start = 4.dp, top = 14.dp, bottom = 2.dp),
    )
}

@Composable
private fun DayRow(
    day: CalendarDay,
    isToday: Boolean,
    onOpen: (EventTarget) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        insideMargin = PaddingValues(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
        ) {
            CalendarDateTile(
                month = calendarMonthName(day.date.monthNumber),
                day = day.date.dayOfMonth,
                highlighted = isToday,
                modifier = Modifier.padding(top = 4.dp, end = 6.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                day.events.forEachIndexed { index, event ->
                    if (index > 0) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            color = colors.dividerLine.copy(alpha = 0.4f),
                        )
                    }
                    EventLine(event = event, onOpen = onOpen)
                }
            }
        }
    }
}

@Composable
private fun EventLine(event: CalendarEvent, onOpen: (EventTarget) -> Unit) {
    val target = event.target()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .then(if (target != null) Modifier.clickable { onOpen(target) } else Modifier),
    ) {
        EventCardContent(event)
    }
}

@Composable
internal fun EventCard(
    event: CalendarEvent,
    onOpen: (EventTarget) -> Unit,
    cornerRadius: Dp = 18.dp,
) {
    val target = event.target()
    if (target != null) {
        Card(
            onClick = { onOpen(target) },
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = cornerRadius,
            insideMargin = PaddingValues(0.dp),
            pressFeedbackType = PressFeedbackType.Sink,
            showIndication = true,
        ) {
            EventCardContent(event)
        }
    } else {
        Card(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = cornerRadius,
            insideMargin = PaddingValues(0.dp),
        ) {
            EventCardContent(event)
        }
    }
}

@Composable
private fun EventCardContent(event: CalendarEvent) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (event.icon.isNotBlank()) {
            Text(
                text = event.icon,
                style = MiuixTheme.textStyles.title4,
            )
            Spacer(Modifier.width(10.dp))
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = event.title,
                style = MiuixTheme.textStyles.body1,
                fontWeight = FontWeight.Medium,
                color = colors.onSurfaceContainer,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val detail = listOfNotNull(
                event.locationLabel.takeIf { it.isNotBlank() },
                event.collectionName?.takeIf { it.isNotBlank() },
            ).distinct().filterNot { it == event.title }.joinToString(" · ")
            if (detail.isNotBlank()) {
                Text(
                    text = detail,
                    style = MiuixTheme.textStyles.footnote1,
                    color = colors.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        val time = calendarTimeLabel(event)
        if (time.isNotBlank()) {
            Spacer(Modifier.width(10.dp))
            Text(
                text = time,
                style = MiuixTheme.textStyles.footnote2,
                color = colors.onSurfaceVariantSummary,
                maxLines = 1,
            )
        }
    }
}
