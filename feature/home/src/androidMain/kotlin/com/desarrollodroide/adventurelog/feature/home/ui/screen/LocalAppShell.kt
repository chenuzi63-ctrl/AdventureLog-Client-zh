package com.desarrollodroide.adventurelog.feature.home.ui.screen

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.desarrollodroide.adventurelog.core.data.LocalLocationRepository
import com.desarrollodroide.adventurelog.core.data.local.LocalAmapConfigRepository
import com.desarrollodroide.adventurelog.core.data.local.LocalHomeDashboardRepository
import com.desarrollodroide.adventurelog.core.data.local.LocalWeatherForecastDay
import com.desarrollodroide.adventurelog.core.data.local.LocalWeatherRepository
import com.desarrollodroide.adventurelog.feature.collections.ui.LocalTripsTab
import com.desarrollodroide.adventurelog.feature.home.ui.components.MainToolbarDefaults
import com.desarrollodroide.adventurelog.feature.home.ui.components.WithShellMiuixTheme
import com.desarrollodroide.adventurelog.feature.locations.local.LocalPlacesViewModel
import com.desarrollodroide.adventurelog.feature.locations.ui.local.LocalPlacesTab
import com.desarrollodroide.adventurelog.feature.settings.ui.screen.LocalSettingsTab
import com.desarrollodroide.adventurelog.feature.ui.components.LvjiBrandIcon
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import com.desarrollodroide.adventurelog.feature.world.ui.screen.LocalFootprintsTab
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import org.koin.compose.getKoin
import org.koin.compose.koinInject
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.FloatingToolbar
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.roundToInt

private val LocalCountdownPillLightBg = Color(0xFFDCEBFF)
private val LocalCountdownPillLightFg = Color(0xFF1D6CE0)

/** 悬浮胶囊底栏与底部安全区之间的视觉留白。 */
private val LocalFloatingBarBottomGap: Dp = 14.dp

/** 为底部可滚动列表预留的安全内容内边距（64dp 悬浮条 + 14dp 底边距 + 26dp 缓冲）。 */
internal val LocalFloatingBarContentClearance: Dp = 104.dp

/** 为不接收外部 contentPadding 的 Tab 容器统一预留的底部安全边距。 */
private val LocalFloatingBarContainerClearance: Dp = 86.dp

@Composable
fun StorageStatus(onRetry: (() -> Unit)? = null) {
    WithShellMiuixTheme {
        Column(
            Modifier.fillMaxSize().background(MiuixTheme.colorScheme.surface).safeDrawingPadding().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        ) {
            Text("旅迹", fontSize = 30.sp, fontWeight = FontWeight.Bold)
            if (onRetry == null) {
                CircularProgressIndicator()
                Text("正在打开本地记录…")
            } else {
                Text("无法打开本地记录，请检查设备存储空间后重试。")
                TextButton(text = "重试", onClick = onRetry)
            }
        }
    }
}

enum class LocalTab(val title: String) {
    Home("首页"), Places("地点"), Trips("行程"), Footprints("足迹"), Settings("设置")
}

private fun LocalTab.icon(selected: Boolean): ImageVector = when (this) {
    LocalTab.Home -> ChinaIcons.Home
    LocalTab.Places -> ChinaIcons.Location
    LocalTab.Trips -> if (selected) ChinaIcons.FolderFill else ChinaIcons.Folder
    LocalTab.Footprints -> ChinaIcons.World
    LocalTab.Settings -> ChinaIcons.Settings
}

typealias LocalPage = @Composable (navigate: (LocalTab) -> Unit) -> Unit

/** Each replacement page owns its title, scrolling and nested back handling. */
@Composable
fun LocalAppShell(
    places: LocalPage = {
        val koin = getKoin()
        val placesViewModel = viewModel(initializer = { koin.get<LocalPlacesViewModel>() })
        LocalPlacesTab(
            modifier = Modifier.fillMaxSize(),
            viewModel = placesViewModel,
            bottomContentPadding = LocalFloatingBarContentClearance,
        )
    },
    trips: LocalPage = { LocalTripsTab(modifier = Modifier.fillMaxSize()) },
    footprints: LocalPage = {
        LocalFootprintsTab(
            modifier = Modifier.fillMaxSize(),
            bottomContentPadding = LocalFloatingBarContentClearance,
        )
    },
    settings: LocalPage = { LocalSettingsTab(modifier = Modifier.fillMaxSize()) },
) {
    WithShellMiuixTheme {
        var tab by rememberSaveable { mutableStateOf(LocalTab.Home) }
        val navigate: (LocalTab) -> Unit = { tab = it }
        BackHandler(enabled = tab != LocalTab.Home) { navigate(LocalTab.Home) }
        val colors = MiuixTheme.colorScheme

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.surface)
                .safeDrawingPadding(),
        ) {
            when (tab) {
                LocalTab.Home -> HomeOverview(
                    navigate = navigate,
                    bottomContentPadding = LocalFloatingBarContentClearance,
                )

                LocalTab.Places -> Box(Modifier.fillMaxSize()) { places(navigate) }

                LocalTab.Trips -> Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = LocalFloatingBarContainerClearance),
                ) {
                    trips(navigate)
                }

                LocalTab.Footprints -> Box(Modifier.fillMaxSize()) { footprints(navigate) }

                LocalTab.Settings -> Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = LocalFloatingBarContainerClearance),
                ) {
                    settings(navigate)
                }
            }

            LocalFloatingCapsuleBottomBar(
                current = tab,
                onSelect = navigate,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = MainToolbarDefaults.SideMargin)
                    .padding(bottom = LocalFloatingBarBottomGap),
            )
        }
    }
}

@Composable
private fun LocalFloatingCapsuleBottomBar(
    current: LocalTab,
    onSelect: (LocalTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    val density = LocalDensity.current
    val labelStyle = MiuixTheme.textStyles.body2.copy(fontWeight = FontWeight.SemiBold)
    val measurer = rememberTextMeasurer()

    BoxWithConstraints(modifier = modifier) {
        val labelWidth = with(density) { measurer.measure(current.title, labelStyle).size.width.toDp() }
        val needed = MainToolbarDefaults.toolbarWidth(labelWidth)
        val showLabel = needed <= maxWidth

        FloatingToolbar(
            modifier = Modifier.height(MainToolbarDefaults.Height),
            color = colors.surfaceContainer,
            cornerRadius = MainToolbarDefaults.CornerRadius,
            outSidePadding = PaddingValues(0.dp),
            shadowElevation = MainToolbarDefaults.ShadowElevation,
            showDivider = true,
        ) {
            Box(
                modifier = Modifier.height(MainToolbarDefaults.Height - MainToolbarDefaults.DividerWidth * 2),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    modifier = Modifier
                        .selectableGroup()
                        .padding(horizontal = MainToolbarDefaults.ContentPadding),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LocalTab.entries.forEach { item ->
                        if (item == current) {
                            LocalSelectedCapsuleItem(tab = item, showLabel = showLabel)
                        } else {
                            IconButton(
                                onClick = { onSelect(item) },
                                modifier = Modifier.size(MainToolbarDefaults.ItemSize),
                                cornerRadius = MainToolbarDefaults.ItemCornerRadius,
                                minWidth = MainToolbarDefaults.ItemSize,
                                minHeight = MainToolbarDefaults.ItemSize,
                            ) {
                                Icon(
                                    imageVector = item.icon(selected = false),
                                    contentDescription = item.title,
                                    tint = colors.onSurfaceVariantSummary,
                                    modifier = Modifier.size(MainToolbarDefaults.ItemIconSize),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LocalSelectedCapsuleItem(
    tab: LocalTab,
    showLabel: Boolean,
) {
    val colors = MiuixTheme.colorScheme
    val labelStyle = MiuixTheme.textStyles.body2.copy(fontWeight = FontWeight.SemiBold)
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .height(MainToolbarDefaults.ItemSize)
            .widthIn(max = MainToolbarDefaults.MaxPillWidth)
            .squircleSurface(
                color = colors.tertiaryContainer,
                cornerRadius = MainToolbarDefaults.SelectedPillCornerRadius,
            )
            .selectable(
                selected = true,
                role = Role.Tab,
                interactionSource = interactionSource,
                indication = null,
                onClick = {},
            )
            .then(if (showLabel) Modifier else Modifier.semantics { contentDescription = tab.title })
            .padding(
                start = MainToolbarDefaults.PillStart,
                end = if (showLabel) MainToolbarDefaults.PillEnd else MainToolbarDefaults.PillStart,
            )
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = 0.85f,
                    stiffness = Spring.StiffnessMedium,
                ),
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = tab.icon(selected = true),
            contentDescription = null,
            tint = colors.onTertiaryContainer,
            modifier = Modifier.size(MainToolbarDefaults.PillIcon),
        )
        if (showLabel) {
            Spacer(Modifier.width(MainToolbarDefaults.PillGap))
            Text(
                text = tab.title,
                color = colors.onTertiaryContainer,
                style = labelStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun HomeOverview(
    navigate: (LocalTab) -> Unit,
    bottomContentPadding: Dp,
) {
    val repository = koinInject<LocalHomeDashboardRepository>()
    val weatherRepository = koinInject<LocalWeatherRepository>()
    val amapConfigRepository = koinInject<LocalAmapConfigRepository>()
    val locationRepository = koinInject<LocalLocationRepository>()

    var attempt by remember { mutableIntStateOf(0) }
    val flow = remember(repository, attempt) { repository.observeDashboard().dashboardStates() }
    val state by key(attempt) { flow.collectAsStateWithLifecycle(DashboardState.Loading) }

    val hasAmapKeyFlow = remember(amapConfigRepository) {
        amapConfigRepository.observeHasKey().catch { emit(false) }
    }
    val hasAmapKey by hasAmapKeyFlow.collectAsStateWithLifecycle(initialValue = false)

    var showMapHint by rememberSaveable { mutableStateOf(false) }
    var weatherRequest by remember { mutableStateOf(HomeWeatherRequest(triggerId = 0, forceRefresh = false)) }
    val weatherFlow = remember(weatherRepository, locationRepository, weatherRequest) {
        flowOf(weatherRequest).homeWeatherStates(
            ioDispatcher = Dispatchers.IO,
            resolveTarget = {
                val candidates = locationRepository.search(limit = 50, offset = 0).map { location ->
                    LocalWeatherCoordinateCandidate(
                        name = location.name,
                        latitude = location.latitude,
                        longitude = location.longitude,
                        adcode = location.adcode,
                    )
                }
                resolveHomeWeatherTarget(candidates)
            },
            fetchCurrent = { target, forceRefresh ->
                weatherRepository.getCurrentWeather(
                    latitude = target.latitude,
                    longitude = target.longitude,
                    adcode = target.adcode,
                    forceRefresh = forceRefresh,
                )
            },
            fetchForecast = { target, forceRefresh ->
                weatherRepository.getForecast(
                    latitude = target.latitude,
                    longitude = target.longitude,
                    adcode = target.adcode,
                    forceRefresh = forceRefresh,
                )
            },
        )
    }
    val weatherState by key(weatherRequest) {
        weatherFlow.collectAsStateWithLifecycle(HomeWeatherState.Loading)
    }

    val colors = MiuixTheme.colorScheme
    val atmosphereTop = homeAtmosphereTopColor(
        surface = colors.surface,
        primary = colors.primary,
    )
    val nowMillis = remember { System.currentTimeMillis() }
    val contentData = state as? DashboardState.Content
    val featuredTrip = remember(contentData?.recentTrips, nowMillis) {
        contentData?.recentTrips?.let { selectFeaturedHomeTrip(it, nowMillis) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.surface)
            .clipToBounds(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .background(
                    Brush.verticalGradient(
                        0f to atmosphereTop,
                        0.55f to lerp(atmosphereTop, colors.surface, 0.55f),
                        1f to colors.surface,
                    ),
                ),
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = bottomContentPadding + 20.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "brand_bar") {
                LocalHomeBrandBar(
                    mapHintExpanded = showMapHint,
                    onMapClick = { showMapHint = !showMapHint },
                )
            }

            if (showMapHint) {
                item(key = "map_hint") {
                    LocalMapHintBanner(
                        onOpenFootprints = {
                            showMapHint = false
                            navigate(LocalTab.Footprints)
                        },
                        onDismiss = { showMapHint = false },
                    )
                }
            }

            item(key = "greeting_header") {
                LocalHomeGreetingHeader(
                    featuredTrip = featuredTrip,
                    nowMillis = nowMillis,
                    onTripClick = { navigate(LocalTab.Trips) },
                )
            }

            item(key = "next_trip_card") {
                when (val data = state) {
                    DashboardState.Loading -> {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 20.dp,
                            insideMargin = PaddingValues(20.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                CircularProgressIndicator(size = 22.dp, strokeWidth = 2.5.dp)
                                Text(
                                    text = "正在整理本地行程与足迹…",
                                    style = MiuixTheme.textStyles.body2,
                                    color = colors.onSurfaceVariantSummary,
                                )
                            }
                        }
                    }

                    DashboardState.Failed -> {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 20.dp,
                            insideMargin = PaddingValues(18.dp),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "暂时无法读取本地行程与统计。",
                                    style = MiuixTheme.textStyles.body2,
                                    color = colors.onSurface,
                                )
                                TextButton(text = "重试", onClick = { attempt++ })
                            }
                        }
                    }

                    is DashboardState.Content -> {
                        if (featuredTrip != null) {
                            LocalNextTripHeroCard(
                                trip = featuredTrip,
                                moreTripNames = data.recentTrips
                                    .filterNot { it.id == featuredTrip.id }
                                    .take(2)
                                    .map { it.name },
                                totalTrips = data.trips,
                                nowMillis = nowMillis,
                                onOpenTrips = { navigate(LocalTab.Trips) },
                            )
                        } else {
                            LocalEmptyTripHeroCard(
                                onCreateTrip = { navigate(LocalTab.Trips) },
                                onBrowsePlaces = { navigate(LocalTab.Places) },
                            )
                        }
                    }
                }
            }

            item(key = "weather_card") {
                HomeWeatherCard(
                    state = weatherState,
                    showAmapEnhancePill = !hasAmapKey,
                    onRefresh = {
                        weatherRequest = HomeWeatherRequest(
                            triggerId = weatherRequest.triggerId + 1,
                            forceRefresh = true,
                        )
                    },
                    onOpenAmapSettings = { navigate(LocalTab.Settings) },
                )
            }

            if (contentData != null) {
                item(key = "overview_grid") {
                    LocalOverviewStatsCard(
                        data = contentData,
                        onOpenPlaces = { navigate(LocalTab.Places) },
                        onOpenTrips = { navigate(LocalTab.Trips) },
                        onOpenFootprints = { navigate(LocalTab.Footprints) },
                    )
                }
            }
        }
    }
}

@Composable
private fun LocalHomeBrandBar(
    mapHintExpanded: Boolean,
    onMapClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            LvjiBrandIcon(
                size = 36.dp,
                cornerRadius = 10.dp,
                contentDescription = null,
            )
            Text(
                text = "旅迹",
                style = MiuixTheme.textStyles.title2,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface,
                maxLines = 1,
            )
        }

        Surface(
            onClick = onMapClick,
            shape = CircleShape,
            color = if (mapHintExpanded) colors.primary.copy(alpha = 0.14f) else colors.surfaceContainer,
            contentColor = if (mapHintExpanded) colors.primary else colors.onSurface,
            border = BorderStroke(
                width = 0.6.dp,
                color = if (mapHintExpanded) colors.primary.copy(alpha = 0.32f) else colors.dividerLine.copy(alpha = 0.6f),
            ),
            modifier = Modifier.size(40.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = ChinaIcons.Map,
                    contentDescription = "地图",
                    tint = if (mapHintExpanded) colors.primary else colors.onSurface,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun LocalMapHintBanner(
    onOpenFootprints: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 16.dp,
        insideMargin = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = ChinaIcons.Map,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = "离线地图视图即将开放，目前可在足迹中查看省市统计。",
                style = MiuixTheme.textStyles.footnote1,
                color = colors.onSurfaceVariantSummary,
                modifier = Modifier.weight(1f),
            )
            TextButton(text = "看足迹", onClick = onOpenFootprints)
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(30.dp),
            ) {
                Icon(
                    imageVector = ChinaIcons.Close,
                    contentDescription = "关闭提示",
                    tint = colors.onSurfaceVariantSummary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun LocalHomeGreetingHeader(
    featuredTrip: LocalHomeTripSummary?,
    nowMillis: Long,
    onTripClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val isDark = colors.surface.luminance() < 0.5f
    val pillBg = if (isDark) colors.primary.copy(alpha = 0.22f) else LocalCountdownPillLightBg
    val pillFg = if (isDark) colors.primary else LocalCountdownPillLightFg

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "你好，旅行者",
            style = MiuixTheme.textStyles.title1.copy(
                fontSize = 29.sp,
                lineHeight = 36.sp,
                letterSpacing = (-0.3).sp,
            ),
            fontWeight = FontWeight.Bold,
            color = colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        if (featuredTrip != null) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(pillBg)
                    .clickable(role = Role.Button, onClick = onTripClick)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = ChinaIcons.Calendar,
                    contentDescription = null,
                    tint = pillFg,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = formatLocalTripCountdownPill(featuredTrip, nowMillis),
                    style = MiuixTheme.textStyles.footnote1.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.SemiBold,
                    color = pillFg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else {
            Text(
                text = "每一次出发，都值得记录",
                style = MiuixTheme.textStyles.body2,
                color = colors.onSurfaceVariantSummary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun LocalNextTripHeroCard(
    trip: LocalHomeTripSummary,
    moreTripNames: List<String>,
    totalTrips: Long,
    nowMillis: Long,
    onOpenTrips: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val statusBadge = remember(trip, nowMillis) { formatLocalTripStatusBadge(trip, nowMillis) }
    val dateRange = remember(trip) { formatLocalTripDateRange(trip.startDateMillis, trip.endDateMillis) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
        insideMargin = PaddingValues(18.dp),
        colors = CardDefaults.defaultColors(
            color = colors.primaryContainer.copy(alpha = 0.52f),
            contentColor = colors.onSurfaceContainer,
        ),
        onClick = onOpenTrips,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(colors.primary.copy(alpha = 0.16f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = statusBadge,
                        style = MiuixTheme.textStyles.footnote2.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.SemiBold,
                        color = colors.primary,
                    )
                }
                Text(
                    text = "共 $totalTrips 个行程",
                    style = MiuixTheme.textStyles.footnote2,
                    color = colors.onSurfaceVariantSummary,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = trip.name,
                    style = MiuixTheme.textStyles.title2,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = ChinaIcons.Calendar,
                        contentDescription = null,
                        tint = colors.onSurfaceVariantSummary,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = dateRange,
                        style = MiuixTheme.textStyles.footnote1.copy(fontFeatureSettings = "tnum"),
                        color = colors.onSurfaceVariantSummary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                trip.description?.let { desc ->
                    Text(
                        text = desc,
                        style = MiuixTheme.textStyles.body2,
                        color = colors.onSurfaceVariantSummary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (moreTripNames.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "其他近期：",
                        style = MiuixTheme.textStyles.footnote2,
                        color = colors.onSurfaceVariantSummary,
                    )
                    Text(
                        text = moreTripNames.joinToString(" · "),
                        style = MiuixTheme.textStyles.footnote2,
                        color = colors.onSurfaceContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "进入行程查看安排与预算",
                    style = MiuixTheme.textStyles.footnote1,
                    fontWeight = FontWeight.Medium,
                    color = colors.primary,
                )
                Icon(
                    imageVector = ChinaIcons.ChevronForward,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun LocalEmptyTripHeroCard(
    onCreateTrip: () -> Unit,
    onBrowsePlaces: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
        insideMargin = PaddingValues(20.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .squircleBackground(
                            color = colors.primary.copy(alpha = 0.14f),
                            cornerRadius = 11.dp,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = ChinaIcons.FolderFill,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "还没有下一趟行程",
                        style = MiuixTheme.textStyles.title4,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                    )
                    Text(
                        text = "规划一次离线旅程，或先收藏想去的地方。",
                        style = MiuixTheme.textStyles.footnote1,
                        color = colors.onSurfaceVariantSummary,
                    )
                }
            }

            Spacer(Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onCreateTrip,
                    colors = ButtonDefaults.buttonColorsPrimary(),
                    modifier = Modifier.weight(1f),
                    insideMargin = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = "创建行程",
                        style = MiuixTheme.textStyles.button,
                        color = colors.onPrimary,
                    )
                }
                TextButton(
                    text = "添加地点",
                    onClick = onBrowsePlaces,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun HomeWeatherCard(
    state: HomeWeatherState,
    showAmapEnhancePill: Boolean,
    onRefresh: () -> Unit,
    onOpenAmapSettings: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
        insideMargin = PaddingValues(18.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val headerText = when (state) {
                    HomeWeatherState.Loading -> "实时天气"
                    is HomeWeatherState.Content -> formatWeatherLocationHeader(state.target, state.current.city)
                    is HomeWeatherState.Offline -> formatWeatherLocationHeader(state.target)
                }
                Row(
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = ChinaIcons.Location,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = headerText,
                        style = MiuixTheme.textStyles.footnote1,
                        fontWeight = FontWeight.Medium,
                        color = colors.onSurfaceVariantSummary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (showAmapEnhancePill) {
                        AmapEnhancePill(onClick = onOpenAmapSettings)
                    }
                    if (state is HomeWeatherState.Content) {
                        IconButton(
                            onClick = onRefresh,
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(
                                imageVector = ChinaIcons.Refresh,
                                contentDescription = "刷新天气",
                                tint = colors.onSurfaceVariantSummary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }

            when (state) {
                HomeWeatherState.Loading -> {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(size = 20.dp, strokeWidth = 2.dp)
                        Text(
                            text = "正在获取实时天气…",
                            style = MiuixTheme.textStyles.body2,
                            color = colors.onSurfaceVariantSummary,
                        )
                    }
                }

                is HomeWeatherState.Offline -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surfaceContainerHigh.copy(alpha = 0.55f))
                            .clickable(role = Role.Button, onClick = onRefresh)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = ChinaIcons.Refresh,
                            contentDescription = null,
                            tint = colors.onSurfaceVariantSummary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = OFFLINE_WEATHER_MESSAGE,
                            style = MiuixTheme.textStyles.footnote1,
                            color = colors.onSurfaceVariantSummary,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                is HomeWeatherState.Content -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            Text(
                                text = formatTemperatureC(state.current.temperatureC),
                                style = MiuixTheme.textStyles.title1.copy(
                                    fontSize = 38.sp,
                                    lineHeight = 42.sp,
                                    fontFeatureSettings = "tnum",
                                ),
                                fontWeight = FontWeight.Bold,
                                color = colors.onSurface,
                            )
                            Column(
                                modifier = Modifier.padding(bottom = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = state.current.conditionText,
                                    style = MiuixTheme.textStyles.body1,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.onSurface,
                                )
                                val detailParts = buildList {
                                    state.current.humidityPercent?.let { add("湿度 $it%") }
                                    state.current.windDirection?.takeIf { it.isNotBlank() }?.let { add("${it}风") }
                                }
                                if (detailParts.isNotEmpty()) {
                                    Text(
                                        text = detailParts.joinToString(" · "),
                                        style = MiuixTheme.textStyles.footnote2,
                                        color = colors.onSurfaceVariantSummary,
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(colors.onSurfaceVariantSummary.copy(alpha = 0.10f))
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        ) {
                            Text(
                                text = weatherSourceLabel(state.current.source),
                                style = MiuixTheme.textStyles.footnote2,
                                color = colors.onSurfaceVariantSummary,
                                maxLines = 1,
                            )
                        }
                    }

                    if (state.forecastDays.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            state.forecastDays.take(4).forEach { day ->
                                WeatherForecastDayTile(
                                    day = day,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeatherForecastDayTile(
    day: LocalWeatherForecastDay,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    val dateShort = if (day.date.length >= 10) day.date.substring(5, 10) else day.date
    val min = day.tempMinC?.roundToInt()
    val max = day.tempMaxC?.roundToInt()
    val tempRange = when {
        min != null && max != null -> "${min}° / ${max}°"
        max != null -> "${max}°"
        min != null -> "${min}°"
        else -> "--"
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surfaceContainerHigh.copy(alpha = 0.52f))
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            text = dateShort,
            style = MiuixTheme.textStyles.footnote2.copy(fontFeatureSettings = "tnum"),
            color = colors.onSurfaceVariantSummary,
            maxLines = 1,
        )
        Text(
            text = day.conditionText,
            style = MiuixTheme.textStyles.footnote1,
            fontWeight = FontWeight.Medium,
            color = colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = tempRange,
            style = MiuixTheme.textStyles.footnote2.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.SemiBold,
            color = colors.onSurfaceContainer,
            maxLines = 1,
        )
    }
}

@Composable
private fun AmapEnhancePill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(colors.primary.copy(alpha = 0.12f))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "高德增强",
            color = colors.primary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
    }
}

@Composable
private fun LocalOverviewStatsCard(
    data: DashboardState.Content,
    onOpenPlaces: () -> Unit,
    onOpenTrips: () -> Unit,
    onOpenFootprints: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
        insideMargin = PaddingValues(18.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "足迹与数据概览",
                        style = MiuixTheme.textStyles.title4,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                    )
                    Text(
                        text = "已点亮 ${data.provinces} 个省级行政区 · ${data.cities} 座城市",
                        style = MiuixTheme.textStyles.footnote2,
                        color = colors.onSurfaceVariantSummary,
                    )
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(role = Role.Button, onClick = onOpenFootprints)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "全部足迹",
                        style = MiuixTheme.textStyles.footnote1,
                        fontWeight = FontWeight.Medium,
                        color = colors.primary,
                    )
                    Icon(
                        imageVector = ChinaIcons.ChevronForward,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OverviewMetricTile(
                    label = "旅行地点",
                    value = data.locations.toString(),
                    subtitle = "点击查看清单",
                    icon = ChinaIcons.Location,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenPlaces,
                )
                OverviewMetricTile(
                    label = "已到访",
                    value = data.visited.toString(),
                    subtitle = "行程 ${data.trips} 个",
                    icon = ChinaIcons.Ok,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenPlaces,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OverviewMetricTile(
                    label = "省级足迹",
                    value = data.provinces.toString(),
                    subtitle = "全国 34 省级",
                    icon = ChinaIcons.World,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenFootprints,
                )
                OverviewMetricTile(
                    label = "城市足迹",
                    value = data.cities.toString(),
                    subtitle = "点击管理打卡",
                    icon = ChinaIcons.Map,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenFootprints,
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surfaceContainerHigh.copy(alpha = 0.45f))
                    .clickable(role = Role.Button, onClick = onOpenTrips)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = ChinaIcons.Folder,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "累计行程 ${data.trips} 趟",
                        style = MiuixTheme.textStyles.footnote1,
                        fontWeight = FontWeight.Medium,
                        color = colors.onSurface,
                    )
                }
                Text(
                    text = "查看行程",
                    style = MiuixTheme.textStyles.footnote2,
                    color = colors.primary,
                )
            }
        }
    }
}

@Composable
private fun OverviewMetricTile(
    label: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surfaceContainerHigh.copy(alpha = 0.55f))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MiuixTheme.textStyles.footnote1,
                color = colors.onSurfaceVariantSummary,
            )
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(15.dp),
            )
        }
        Text(
            text = value,
            style = MiuixTheme.textStyles.title2.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.Bold,
            color = colors.onSurface,
        )
        Text(
            text = subtitle,
            style = MiuixTheme.textStyles.footnote2,
            color = colors.onSurfaceVariantSummary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
