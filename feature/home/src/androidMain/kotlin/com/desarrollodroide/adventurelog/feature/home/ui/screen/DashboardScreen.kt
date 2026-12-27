package com.desarrollodroide.adventurelog.feature.home.ui.screen

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.DecayAnimationSpec
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adventurelog.china.contract.FootprintSummaryUiModel
import com.adventurelog.china.contract.NextTripCardUiModel
import com.adventurelog.china.contract.TripBudgetSummaryUiModel
import com.adventurelog.china.contract.WeatherCardUiModel
import com.adventurelog.china.contract.WeatherForecastItem
import com.adventurelog.china.ui.components.AmapEnhancePill
import com.adventurelog.china.ui.components.DestinationWeatherCard
import com.adventurelog.china.ui.components.FootprintSummaryCard
import com.adventurelog.china.ui.components.NextTripDashboardCard
import com.adventurelog.china.ui.components.TripBudgetSummaryCard
import com.desarrollodroide.adventurelog.core.model.ChinaBudgetSummary
import com.desarrollodroide.adventurelog.core.model.ChinaFootprintSummary
import com.desarrollodroide.adventurelog.core.model.ChinaNextTripSummary
import com.desarrollodroide.adventurelog.core.model.ChinaUpcomingScheduleItem
import com.desarrollodroide.adventurelog.core.model.ChinaWeather
import com.desarrollodroide.adventurelog.core.model.ChinaWeatherForecast
import com.desarrollodroide.adventurelog.core.model.Location
import com.desarrollodroide.adventurelog.core.model.TripStatus
import com.desarrollodroide.adventurelog.core.model.UltraSlimCollection
import com.desarrollodroide.adventurelog.feature.calendar.viewmodel.EventTarget
import com.desarrollodroide.adventurelog.feature.home.model.HomeUiState
import com.desarrollodroide.adventurelog.feature.home.ui.components.WithShellMiuixTheme
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TopAppBarState
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 浅色模式首页顶部克制浅天蓝氛围色，与新版蓝白「旅迹」图标自然呼应。 */
private val HomeAtmosphereLightTop = Color(0xFFEAF4FF)

/** 浅色模式倒计时胶囊浅蓝底色与品牌蓝文字色。 */
private val HomeCountdownPillLightBg = Color(0xFFDCEBFF)
private val HomeCountdownPillLightFg = Color(0xFF1D6CE0)

/** 下拉回顶时优先将剩余滚量交给宿主顶栏展开，避免顶栏未展开前提前触发 PullToRefresh。 */
internal val LocalHomeShellExpandConnection = staticCompositionLocalOf<NestedScrollConnection?> { null }

/** 计算首页顶部微渐变起始色：浅色为 `#EAF4FF`，深色基于 `surface` 混入极克制微蓝。 */
internal fun homeAtmosphereTopColor(surface: Color, primary: Color): Color {
    val isDark = surface.luminance() < 0.5f
    return if (isDark) lerp(surface, primary, 0.14f) else HomeAtmosphereLightTop
}

/** F6 中国旅行首页。保留原有回调签名，外部导航无需跟随本次重构变化。 */
@Composable
fun DashboardScreen(
    modifier: Modifier = Modifier,
    homeUiState: HomeUiState,
    onAdventureClick: (Location) -> Unit = { },
    onTripClick: (UltraSlimCollection) -> Unit = { },
    onSeeCalendar: () -> Unit = { },
    onSeeAllPlaces: () -> Unit = { },
    onAddPlace: () -> Unit = { },
    onAddPlaceToTrip: (UltraSlimCollection) -> Unit = { onAddPlace() },
    onAddCollection: () -> Unit = { },
    onRetry: () -> Unit = { },
    onSeeInvitations: () -> Unit = { },
    onOpenEvent: (EventTarget) -> Unit = { },
    firstName: String? = null,
    onSeeWorld: () -> Unit = { },
    onRefresh: () -> Unit = onRetry,
    onRefreshWeather: () -> Unit = { },
    hasAmapKey: Boolean = true,
    onConfigureAmapKey: (() -> Unit)? = null,
) {
    WithShellMiuixTheme {
        val colorScheme = MiuixTheme.colorScheme
        val success = homeUiState as? HomeUiState.Success
        val greeting = homeGreeting(firstName ?: success?.userName)
        val shellExpandBehavior = rememberShellExpandScrollBehavior()
        val atmosphereTop = homeAtmosphereTopColor(
            surface = colorScheme.surface,
            primary = colorScheme.primary,
        )

        Box(
            modifier = modifier
                .fillMaxSize()
                .background(colorScheme.surface)
                .clipToBounds(),
        ) {
            // 顶部极克制浅天蓝到页面底色的柔和过渡，与「旅迹」品牌栏无缝衔接。
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .background(
                        Brush.verticalGradient(
                            0f to atmosphereTop,
                            0.55f to lerp(atmosphereTop, colorScheme.surface, 0.55f),
                            1f to colorScheme.surface,
                        ),
                    ),
            )

            PullToRefresh(
                isRefreshing = success?.isRefreshing == true,
                onRefresh = onRefresh,
                modifier = Modifier.fillMaxSize(),
                topAppBarScrollBehavior = shellExpandBehavior,
                refreshTexts = listOf("下拉刷新", "松开刷新", "正在刷新", "刷新完成"),
            ) {
                when (homeUiState) {
                    HomeUiState.Loading -> CenteredState {
                        CircularProgressIndicator()
                        Spacer(Modifier.height(16.dp))
                        Text("正在整理你的旅行信息")
                    }

                    is HomeUiState.Error -> CenteredState {
                        Text(
                            text = homeUiState.message,
                            style = MiuixTheme.textStyles.body1,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(onClick = onRetry) { Text("重试") }
                    }

                    is HomeUiState.Success -> DashboardContent(
                        state = homeUiState,
                        greeting = greeting,
                        onTripClick = onTripClick,
                        onSeeCalendar = onSeeCalendar,
                        onSeeAllPlaces = onSeeAllPlaces,
                        onAddPlace = onAddPlace,
                        onAddCollection = onAddCollection,
                        onSeeWorld = onSeeWorld,
                        onRefreshWeather = onRefreshWeather,
                        hasAmapKey = hasAmapKey,
                        onConfigureAmapKey = onConfigureAmapKey,
                    )
                }
            }
        }
    }
}

@Composable
private fun rememberShellExpandScrollBehavior(): ScrollBehavior? {
    val shellConnection = LocalHomeShellExpandConnection.current ?: return null
    val state = rememberTopAppBarState()
    return remember(shellConnection, state) {
        object : ScrollBehavior {
            override val state: TopAppBarState = state
            override val isPinned: Boolean = false
            override val snapAnimationSpec: AnimationSpec<Float>? = null
            override val flingAnimationSpec: DecayAnimationSpec<Float>? = null
            override val nestedScrollConnection: NestedScrollConnection = object : NestedScrollConnection {
                override fun onPostScroll(
                    consumed: Offset,
                    available: Offset,
                    source: NestedScrollSource,
                ): Offset {
                    if (available.y <= 0f) return Offset.Zero
                    return shellConnection.onPostScroll(consumed, available, source)
                }
            }
        }
    }
}

@Composable
private fun CenteredState(
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) { content() }
    }
}

@Composable
private fun DashboardContent(
    state: HomeUiState.Success,
    greeting: String,
    onTripClick: (UltraSlimCollection) -> Unit,
    onSeeCalendar: () -> Unit,
    onSeeAllPlaces: () -> Unit,
    onAddPlace: () -> Unit,
    onAddCollection: () -> Unit,
    onSeeWorld: () -> Unit,
    onRefreshWeather: () -> Unit,
    hasAmapKey: Boolean = true,
    onConfigureAmapKey: (() -> Unit)? = null,
) {
    val dashboard = state.dashboard
    val nextTrip = dashboard.nextTrip
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 8.dp,
            bottom = 152.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") {
            HomeGreetingHeader(
                greeting = greeting,
                nextTrip = nextTrip,
                onTripClick = nextTrip?.let { trip -> { onTripClick(trip.toTripShell()) } },
            )
        }

        if (state.isOfflineSnapshot) {
            item(key = "offline") { OfflineSnapshotNotice() }
        }

        item(key = "next-trip") {
            if (nextTrip == null) {
                EmptyTripCard(onAddCollection = onAddCollection, onAddPlace = onAddPlace)
            } else {
                NextTripDashboardCard(
                    model = nextTrip.toCardUiModel(state.weather),
                    onOpenTrip = { onTripClick(nextTrip.toTripShell()) },
                )
            }
        }

        if (dashboard.upcomingSchedule.isNotEmpty()) {
            item(key = "schedule-title") {
                SectionTitle(title = "今日 / 明日安排", action = "查看日历", onClick = onSeeCalendar)
            }
            items(
                items = dashboard.upcomingSchedule.homeScheduleItems(),
                key = { "${it.tripId}-${it.type}-${it.id}" },
            ) { schedule ->
                ScheduleCard(schedule = schedule, onClick = { onTripClick(schedule.toTripShell()) })
            }
        }

        if (nextTrip != null) {
            item(key = "weather") {
                val weatherModel = state.weather?.toWeatherCardUiModelOrNull()
                when {
                    weatherModel != null -> DestinationWeatherCard(
                        model = weatherModel,
                        onRefresh = onRefreshWeather,
                        cornerAction = if (!hasAmapKey && onConfigureAmapKey != null) {
                            { AmapEnhancePill(onClick = onConfigureAmapKey) }
                        } else {
                            null
                        },
                    )

                    state.isWeatherLoading -> WeatherStatusCard("正在获取目的地天气…")
                    else -> WeatherStatusCard(
                        message = if (state.weatherLoadFailed) "天气暂时不可用，首页其他内容不受影响。" else "暂无完整天气数据。",
                        onRetry = onRefreshWeather,
                    )
                }
            }
        }

        dashboard.footprintSummary?.let { footprint ->
            item(key = "footprint") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FootprintSummaryCard(
                        model = footprint.toUiModel(),
                        onOpenFootprints = onSeeWorld,
                        showAllAction = true,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = footprint.totalLocations?.let { total ->
                                "已记录 ${total.coerceAtLeast(0)} 个旅行地点"
                            } ?: if (state.isLocationCountLoading) {
                                "正在统计旅行地点…"
                            } else {
                                "旅行地点总数暂不可用"
                            },
                            style = MiuixTheme.textStyles.footnote2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(text = "查看地点", onClick = onSeeAllPlaces)
                    }
                }
            }
        }

        dashboard.budgetSummary?.let { budget ->
            item(key = "budget") {
                TripBudgetSummaryCard(
                    model = budget.toUiModel(),
                    onClick = { onTripClick(budget.toTripShell(nextTrip)) },
                )
            }
        }
    }
}

@Composable
private fun HomeGreetingHeader(
    greeting: String,
    nextTrip: ChinaNextTripSummary?,
    onTripClick: (() -> Unit)? = null,
) {
    val colorScheme = MiuixTheme.colorScheme
    val isDark = colorScheme.surface.luminance() < 0.5f
    val pillBackground = if (isDark) {
        colorScheme.primary.copy(alpha = 0.22f)
    } else {
        HomeCountdownPillLightBg
    }
    val pillContentColor = if (isDark) {
        colorScheme.primary
    } else {
        HomeCountdownPillLightFg
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp, bottom = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = greeting,
            style = MiuixTheme.textStyles.title1.copy(
                fontSize = 29.sp,
                lineHeight = 36.sp,
                letterSpacing = (-0.3).sp,
            ),
            fontWeight = FontWeight.Bold,
            color = colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        if (nextTrip != null) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(pillBackground)
                    .then(
                        if (onTripClick != null) Modifier.clickable(onClick = onTripClick) else Modifier,
                    )
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = ChinaIcons.Calendar,
                    contentDescription = null,
                    tint = pillContentColor,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = homeCountdownPillText(nextTrip),
                    style = MiuixTheme.textStyles.footnote1.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    fontWeight = FontWeight.SemiBold,
                    color = pillContentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            homeTripSubtitle(nextTrip)?.let { tripCaption ->
                Text(
                    text = tripCaption,
                    style = MiuixTheme.textStyles.footnote1,
                    color = colorScheme.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 2.dp),
                )
            }
        } else {
            Text(
                text = homeSubtitle(null),
                style = MiuixTheme.textStyles.body2,
                color = colorScheme.onSurfaceVariantSummary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun OfflineSnapshotNotice() {
    Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(16.dp)) {
        Text(
            text = "当前处于离线状态，展示最近保存的旅行快照。",
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
    }
}

@Composable
private fun EmptyTripCard(onAddCollection: () -> Unit, onAddPlace: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(20.dp)) {
        Text("还没有下一趟行程", style = MiuixTheme.textStyles.title3, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Text(
            text = "创建一个行程，或先收藏想去的地方。",
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = onAddCollection, modifier = Modifier.weight(1f)) { Text("创建行程") }
            TextButton(text = "添加地点", onClick = onAddPlace, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun SectionTitle(title: String, action: String, onClick: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MiuixTheme.textStyles.title4, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.weight(1f))
        TextButton(text = action, onClick = onClick)
    }
}

@Composable
private fun ScheduleCard(schedule: ChinaUpcomingScheduleItem, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 13.dp),
        onClick = onClick,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = schedule.title,
                    style = MiuixTheme.textStyles.body1,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val detail = listOfNotNull(
                    scheduleDateText(schedule).takeIf { it.isNotBlank() },
                    schedule.location?.trim()?.takeIf { it.isNotEmpty() },
                ).joinToString(" · ")
                if (detail.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = detail,
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = scheduleTypeLabel(schedule.type),
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun WeatherStatusCard(message: String, onRetry: (() -> Unit)? = null) {
    Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (onRetry == null) {
                CircularProgressIndicator(size = 24.dp)
                Spacer(Modifier.width(12.dp))
            }
            Text(message, style = MiuixTheme.textStyles.body2, modifier = Modifier.weight(1f))
            onRetry?.let {
                Spacer(Modifier.width(8.dp))
                TextButton(text = "重试天气", onClick = it)
            }
        }
    }
}

internal fun homeGreeting(name: String?): String =
    "你好，${name?.trim()?.takeIf { it.isNotEmpty() } ?: "旅行者"}"

internal fun homeSubtitle(trip: ChinaNextTripSummary?): String = when {
    trip == null -> "每一次出发，都值得记录"
    trip.status.equals("in_progress", ignoreCase = true) -> "正在${trip.title} · 旅程第 ${trip.daysOffset.coerceAtLeast(1)} 天"
    trip.daysOffset == 0 -> "下一趟行程今天出发"
    trip.daysOffset == 1 -> "下一趟行程明天出发"
    trip.daysOffset > 1 -> "下一趟行程还有 ${trip.daysOffset} 天"
    else -> "下一趟行程是 ${trip.title}"
}

internal fun homeCountdownPillText(trip: ChinaNextTripSummary): String = when {
    trip.status.equals("in_progress", ignoreCase = true) -> "旅程进行中 · 第 ${trip.daysOffset.coerceAtLeast(1)} 天"
    trip.daysOffset == 0 -> "下一趟行程 · 今天出发"
    trip.daysOffset == 1 -> "下一趟行程 · 明天出发"
    trip.daysOffset > 1 -> "下一趟行程 · ${trip.daysOffset}天后出发"
    else -> "下一趟行程 · 即将出发"
}

internal fun homeTripSubtitle(trip: ChinaNextTripSummary): String? {
    val title = trip.title.trim().takeIf { it.isNotEmpty() } ?: return null
    val destination = trip.destination?.trim()?.takeIf { it.isNotEmpty() && !title.contains(it) }
    return when {
        destination != null -> "$title · $destination"
        trip.status.equals("in_progress", ignoreCase = true) -> "正在前往 · $title"
        else -> "即将前往 · $title"
    }
}

internal fun ChinaNextTripSummary.statusBadgeText(): String = when {
    status.equals("in_progress", ignoreCase = true) -> "进行中 · 第 ${daysOffset.coerceAtLeast(1)} 天"
    daysOffset == 0 -> "今天出发"
    daysOffset == 1 -> "明天出发"
    daysOffset > 1 -> "还有 $daysOffset 天"
    else -> "即将出行"
}

internal fun ChinaNextTripSummary.toCardUiModel(weather: ChinaWeather?): NextTripCardUiModel =
    NextTripCardUiModel(
        tripId = tripId,
        title = title,
        destination = destination?.trim()?.takeIf { it.isNotEmpty() } ?: "目的地待定",
        dateRangeText = dateRangeText(startDate, endDate),
        statusBadge = statusBadgeText(),
        checklistDone = checklistDone,
        checklistTotal = checklistTotal,
        weatherSummary = weather?.weatherSummary(),
    )

internal fun ChinaWeather.toWeatherCardUiModelOrNull(): WeatherCardUiModel? {
    val firstForecast = forecasts.firstOrNull()
    val currentTemp = live?.temperatureC ?: firstForecast?.highC ?: return null
    val currentWeather = live?.weather?.trim()?.takeIf { it.isNotEmpty() }
        ?: firstForecast?.dayWeather?.trim()?.takeIf { it.isNotEmpty() }
        ?: "暂无实况"
    return WeatherCardUiModel(
        city = city.trim().ifEmpty { "目的地" },
        currentTempC = currentTemp,
        currentWeather = currentWeather,
        humidityPct = live?.humidityPct,
        updatedText = updatedAt?.let(::weatherUpdatedText) ?: "刚刚",
        forecasts = forecasts.mapNotNull(ChinaWeatherForecast::toForecastUiModelOrNull).take(4),
        outOfRangeTip = if (fallbackUsed) "当前展示可用的天气数据，联网后可刷新。" else null,
    )
}

private fun ChinaWeatherForecast.toForecastUiModelOrNull(): WeatherForecastItem? {
    val high = highC ?: return null
    val low = lowC ?: return null
    return WeatherForecastItem(
        date = date.orEmpty(),
        week = chineseWeek(week),
        dayWeather = dayWeather?.trim()?.takeIf { it.isNotEmpty() } ?: nightWeather.orEmpty().ifEmpty { "天气待定" },
        highC = high,
        lowC = low,
    )
}

private fun ChinaWeather.weatherSummary(): String? {
    val temperature = live?.temperatureC ?: forecasts.firstOrNull()?.highC
    val description = live?.weather ?: forecasts.firstOrNull()?.dayWeather
    return listOfNotNull(
        description?.trim()?.takeIf { it.isNotEmpty() },
        temperature?.let { "$it°" },
    ).joinToString(" ").takeIf { it.isNotBlank() }
}

private fun ChinaFootprintSummary.toUiModel(): FootprintSummaryUiModel = FootprintSummaryUiModel(
    provincesCount = visitedProvinces,
    provincesTotal = provincesTotal,
    citiesCount = visitedCities,
    districtsCount = districtsCount,
    scenic5ACount = scenic5aCount,
)

private fun ChinaBudgetSummary.toUiModel(): TripBudgetSummaryUiModel = TripBudgetSummaryUiModel(
    totalBudgetCents = totalBudgetCents,
    totalSpentCents = totalSpentCents,
)

private fun ChinaNextTripSummary.toTripShell(): UltraSlimCollection = tripShell(
    id = tripId,
    title = title,
    startDate = startDate,
    endDate = endDate,
    status = TripStatus.fromApi(status),
    daysOffset = daysOffset,
)

private fun ChinaUpcomingScheduleItem.toTripShell(): UltraSlimCollection = tripShell(
    id = tripId,
    title = title,
    startDate = date ?: startAt,
    endDate = date ?: endAt,
)

private fun ChinaBudgetSummary.toTripShell(nextTrip: ChinaNextTripSummary?): UltraSlimCollection =
    if (nextTrip?.tripId == tripId) nextTrip.toTripShell() else tripShell(tripId, "行程预算")

private fun tripShell(
    id: String,
    title: String,
    startDate: String? = null,
    endDate: String? = null,
    status: TripStatus = TripStatus.FOLDER,
    daysOffset: Int = 0,
): UltraSlimCollection = UltraSlimCollection(
    id = id,
    name = title,
    description = "",
    isPublic = false,
    isArchived = false,
    createdAt = "",
    updatedAt = "",
    startDate = startDate,
    endDate = endDate,
    adventureCount = 0,
    featuredImage = null,
    link = null,
    status = status,
    daysUntilStart = daysOffset,
)

internal fun dateRangeText(start: String?, end: String?): String {
    val startText = start?.let(::shortChineseDate)
    val endText = end?.let(::shortChineseDate)
    return when {
        startText == null && endText == null -> "日期待定"
        startText == null -> "至 $endText"
        endText == null || startText == endText -> startText
        else -> "$startText 至 $endText"
    }
}

private fun shortChineseDate(raw: String): String {
    val parts = raw.substringBefore('T').split('-')
    if (parts.size != 3) return raw.substringBefore('T')
    val month = parts[1].toIntOrNull()
    val day = parts[2].toIntOrNull()
    return if (month != null && day != null && month in 1..12 && day in 1..31) {
        "${parts[0]}年${month}月${day}日"
    } else {
        raw.substringBefore('T')
    }
}

private fun scheduleDateText(schedule: ChinaUpcomingScheduleItem): String {
    val raw = schedule.startAt ?: schedule.date ?: return ""
    val date = raw.substringBefore('T').split('-')
    val dateText = if (date.size == 3) {
        val month = date[1].toIntOrNull()
        val day = date[2].toIntOrNull()
        if (month != null && day != null) "${month}月${day}日" else date.joinToString("-")
    } else raw.substringBefore('T')
    val time = raw.substringAfter('T', "").substringBefore('+').substringBefore('Z').take(5)
    return listOf(dateText, time).filter { it.isNotBlank() }.joinToString(" ")
}

private fun scheduleTypeLabel(type: String): String = when (type.trim().lowercase()) {
    "transport", "transportation" -> "交通"
    "lodging", "hotel" -> "住宿"
    "location", "visit", "scenic" -> "行程"
    "note" -> "笔记"
    else -> "安排"
}

private fun chineseWeek(week: String?): String {
    val value = week?.trim().orEmpty()
    if (value.isEmpty()) return "待定"
    if (value.startsWith("周") || value.startsWith("星期")) return value
    return when (value.lowercase()) {
        "1", "mon", "monday" -> "周一"
        "2", "tue", "tuesday" -> "周二"
        "3", "wed", "wednesday" -> "周三"
        "4", "thu", "thursday" -> "周四"
        "5", "fri", "friday" -> "周五"
        "6", "sat", "saturday" -> "周六"
        "7", "sun", "sunday" -> "周日"
        else -> "周$value"
    }
}

private fun weatherUpdatedText(raw: String): String {
    val time = raw.substringAfter('T', "").substringBefore('+').substringBefore('Z').take(5)
    return if (time.isBlank()) raw else "${shortChineseDate(raw)} $time"
}

internal fun List<ChinaUpcomingScheduleItem>.homeScheduleItems(): List<ChinaUpcomingScheduleItem> =
    take(MAX_SCHEDULE_ITEMS)

private const val MAX_SCHEDULE_ITEMS = 6
