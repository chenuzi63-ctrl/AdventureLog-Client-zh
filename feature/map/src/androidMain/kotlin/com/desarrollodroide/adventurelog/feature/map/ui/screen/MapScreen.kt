package com.desarrollodroide.adventurelog.feature.map.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.desarrollodroide.adventurelog.core.model.ChinaPoiItem
import com.desarrollodroide.adventurelog.core.model.Location
import com.desarrollodroide.adventurelog.feature.map.estimateZoomFromBounds
import com.desarrollodroide.adventurelog.feature.map.ui.components.DefaultChinaCenter
import com.desarrollodroide.adventurelog.feature.map.ui.components.DefaultChinaZoom
import com.desarrollodroide.adventurelog.feature.map.ui.components.ExpressivePin
import com.desarrollodroide.adventurelog.feature.map.ui.components.MapAuxiliaryControls
import com.desarrollodroide.adventurelog.feature.map.ui.components.MapContent
import com.desarrollodroide.adventurelog.feature.map.ui.components.MapFilterSheet
import com.desarrollodroide.adventurelog.feature.map.ui.components.MapInViewSheet
import com.desarrollodroide.adventurelog.feature.map.ui.components.MapLocationActionsSheet
import com.desarrollodroide.adventurelog.feature.map.ui.components.MapPlaceCard
import com.desarrollodroide.adventurelog.feature.map.ui.components.MapPoiDetailCard
import com.desarrollodroide.adventurelog.feature.map.ui.components.MapPoiSearchOverlay
import com.desarrollodroide.adventurelog.feature.map.ui.components.MapThemeHost
import com.desarrollodroide.adventurelog.feature.map.ui.components.MapVisibilityGroup
import com.desarrollodroide.adventurelog.feature.map.ui.components.mapVisibilityOf
import com.desarrollodroide.adventurelog.feature.map.ui.components.togglesFor
import com.desarrollodroide.adventurelog.feature.map.ui.state.mapMarkers
import com.desarrollodroide.adventurelog.feature.map.viewmodel.MapViewModel
import com.desarrollodroide.adventurelog.feature.ui.components.LocalShellTopOverlay
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import com.desarrollodroide.adventurelog.feature.ui.map.GeoBounds
import com.desarrollodroide.adventurelog.feature.ui.map.GeoPoint
import com.desarrollodroide.adventurelog.feature.ui.map.MapMarker
import com.desarrollodroide.adventurelog.feature.ui.map.rememberAppMapCamera
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun MapScreen(
    onAdventureClick: (adventureId: String) -> Unit,
    onAddAdventureClick: () -> Unit
) {
    MapThemeHost {
        val viewModel: MapViewModel = koinViewModel()
        val uiState by viewModel.uiState.collectAsStateWithLifecycle()
        val snackbarHostState = remember { SnackbarHostState() }
        val scope = rememberCoroutineScope()
        val clipboard = LocalClipboardManager.current

        var showFilterSheet by remember { mutableStateOf(false) }
        var showPoiSearch by rememberSaveable { mutableStateOf(false) }
        var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
        var selectedPoi by remember { mutableStateOf<ChinaPoiItem?>(null) }
        var directionsFor by remember { mutableStateOf<Location?>(null) }

        val camera = rememberAppMapCamera(center = DefaultChinaCenter, zoom = DefaultChinaZoom)
        var visibleBounds by remember { mutableStateOf<GeoBounds?>(null) }
        var contentBounds by remember { mutableStateOf<GeoBounds?>(null) }
        var currentZoom by remember { mutableFloatStateOf(DefaultChinaZoom) }

        val filteredAdventures = remember(uiState.locations, uiState.filters) {
            uiState.locations.mapMarkers(uiState.filters)
        }

        // 2 字起防抖触发国内 POI 搜索，兼容「故宫」「西湖」等中文短地标
        LaunchedEffect(showPoiSearch, uiState.poiQuery) {
            if (showPoiSearch && uiState.poiQuery.trim().length >= 2) {
                delay(450)
                viewModel.searchPoi(uiState.poiQuery)
            }
        }

        // 底图切换结果轻提示
        LaunchedEffect(uiState.mapStyleFeedback) {
            val feedback = uiState.mapStyleFeedback
            if (!feedback.isNullOrBlank()) {
                snackbarHostState.showSnackbar(feedback)
                viewModel.clearMapStyleFeedback()
            }
        }

        // 从后台返回且此前加载失败时自动重试
        LifecycleStartEffect(uiState.error) {
            if (uiState.error != null) viewModel.refresh()
            onStopOrDispose { }
        }

        val selected = uiState.locations.firstOrNull { it.id == selectedId }
        val poiMarkers = remember(selectedPoi) {
            val poi = selectedPoi ?: return@remember emptyList()
            listOf(
                MapMarker(
                    key = "poi-${poi.id}",
                    position = GeoPoint(poi.lat, poi.lon),
                    title = poi.name,
                    snippet = poi.displayName,
                    iconKey = "poi-selected-${poi.name}",
                    onClick = { selectedId = null },
                    content = {
                        ExpressivePin(
                            name = poi.name,
                            emoji = null,
                            visited = true,
                            selected = true,
                        )
                    },
                ),
            )
        }

        val topOverlay = LocalShellTopOverlay.current
        val density = LocalDensity.current
        val statusTop = with(density) { WindowInsets.statusBars.getTop(this).toDp() }
        val navBottom = with(density) { WindowInsets.navigationBars.getBottom(this).toDp() }
        val colors = MiuixTheme.colorScheme

        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(
                    state = snackbarHostState,
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(bottom = 96.dp),
                )
            },
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val sideSheet = maxWidth >= 840.dp
                val sheetTop = statusTop + topOverlay + 120.dp

                MapContent(
                    locations = filteredAdventures,
                    visitedRegions = uiState.visitedRegions,
                    showRegions = uiState.filters.showRegions,
                    visitedCities = uiState.visitedCities,
                    showCities = uiState.filters.showCities,
                    isLoading = uiState.isLoading,
                    error = uiState.error,
                    onRetry = viewModel::refresh,
                    onAdventureClick = {
                        selectedPoi = null
                        selectedId = it
                    },
                    modifier = Modifier.fillMaxSize(),
                    selectedId = selectedId,
                    contentPadding = PaddingValues(
                        top = statusTop + topOverlay + 76.dp,
                        bottom = navBottom + 96.dp,
                        start = if (sideSheet) SideSheetWidth + 32.dp else 0.dp,
                    ),
                    onVisibleBoundsChanged = { bounds ->
                        visibleBounds = bounds
                        currentZoom = estimateZoomFromBounds(
                            south = bounds.south,
                            west = bounds.west,
                            north = bounds.north,
                            east = bounds.east,
                        )
                    },
                    camera = camera,
                    extraMarkers = poiMarkers,
                    onBoundsComputed = { contentBounds = it },
                )

                if (sideSheet && !uiState.isLoading && uiState.error == null) {
                    val inView = remember(filteredAdventures, visibleBounds) {
                        val bounds = visibleBounds
                        filteredAdventures.filter { place ->
                            val lat = place.latitude?.toDoubleOrNull()
                            val lng = place.longitude?.toDoubleOrNull()
                            lat != null && lng != null && (bounds == null || bounds.contains(GeoPoint(lat, lng)))
                        }
                    }
                    MapInViewSheet(
                        places = inView,
                        total = filteredAdventures.size,
                        onOpen = { onAdventureClick(it.id) },
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(start = 16.dp, top = sheetTop, bottom = 16.dp)
                            .navigationBarsPadding()
                            .width(SideSheetWidth)
                    )
                }

                // 顶部悬浮控件区：全部/已去过/计划去筛选条 + POI 搜索入口 + 图层与底图切换按钮
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = topOverlay)
                        .statusBarsPadding()
                        .widthIn(max = 592.dp)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MapVisibilityGroup(
                            visitedCount = uiState.filters.visitedCount.takeUnless { uiState.isLoading || uiState.error != null },
                            plannedCount = uiState.filters.plannedCount.takeUnless { uiState.isLoading || uiState.error != null },
                            selected = mapVisibilityOf(uiState.filters.showVisited, uiState.filters.showPlanned),
                            onSelect = { target ->
                                val (flipVisited, flipPlanned) =
                                    togglesFor(uiState.filters.showVisited, uiState.filters.showPlanned, target)
                                if (flipVisited) viewModel.toggleVisitedFilter()
                                if (flipPlanned) viewModel.togglePlannedFilter()
                            },
                            modifier = Modifier.weight(1f),
                        )

                        MapFloatingActionIcon(
                            icon = ChinaIcons.Search,
                            contentDescription = "搜索国内 POI",
                            highlighted = showPoiSearch,
                            onClick = {
                                showPoiSearch = !showPoiSearch
                                if (!showPoiSearch) viewModel.clearPoiSearch()
                            },
                        )

                        MapFloatingActionIcon(
                            icon = ChinaIcons.Layers,
                            contentDescription = "地图图层",
                            highlighted = showFilterSheet,
                            onClick = { showFilterSheet = true },
                        )
                    }

                    MapPoiSearchOverlay(
                        visible = showPoiSearch,
                        query = uiState.poiQuery,
                        results = uiState.poiResults,
                        isSearching = uiState.isSearchingPoi,
                        degraded = uiState.poiDegraded,
                        degradedMessage = uiState.poiDegradedMessage,
                        errorMessage = uiState.poiSearchError,
                        onQueryChange = viewModel::onPoiQueryChange,
                        onSearch = { viewModel.searchPoi(uiState.poiQuery) },
                        onClear = {
                            viewModel.clearPoiSearch()
                            selectedPoi = null
                        },
                        onClose = {
                            showPoiSearch = false
                            viewModel.clearPoiSearch()
                        },
                        onSelectPoi = { poi ->
                            selectedId = null
                            selectedPoi = poi
                            showPoiSearch = false
                            scope.launch {
                                currentZoom = 14f
                                camera.moveTo(GeoPoint(poi.lat, poi.lon), zoom = 14f, animate = true)
                            }
                        },
                        onCopyPoiAddress = { poi ->
                            val text = poi.displayName.ifBlank { poi.name }
                            clipboard.setText(AnnotatedString(text))
                            scope.launch { snackbarHostState.showSnackbar("已复制地址：$text") }
                        },
                    )

                    val regions = uiState.filters.regionCount
                    val statusSummary = listOfNotNull(
                        if (uiState.isOfflineSnapshot) "离线快照" else null,
                        if (uiState.regionsLoaded) "已访问 $regions 个地区" else null,
                        "仅显示已设置坐标的地点",
                    ).joinToString(" \u00b7 ")

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = colors.surfaceContainer.copy(alpha = 0.92f),
                        border = BorderStroke(0.5.dp, colors.outline.copy(alpha = 0.2f)),
                        shadowElevation = 2.dp,
                    ) {
                        Text(
                            text = statusSummary,
                            style = MiuixTheme.textStyles.footnote2,
                            color = if (uiState.isOfflineSnapshot) colors.primary else colors.onSurfaceVariantSummary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        )
                    }
                }

                // 右侧悬浮辅助按钮组（缩放 / 复位全景 / 刷新）
                if (!uiState.isLoading && uiState.error == null) {
                    MapAuxiliaryControls(
                        onZoomIn = {
                            val center = visibleBounds?.centerPoint() ?: DefaultChinaCenter
                            val nextZoom = (currentZoom + 1f).coerceAtMost(18f)
                            currentZoom = nextZoom
                            scope.launch { camera.moveTo(center, zoom = nextZoom, animate = true) }
                        },
                        onZoomOut = {
                            val center = visibleBounds?.centerPoint() ?: DefaultChinaCenter
                            val nextZoom = (currentZoom - 1f).coerceAtLeast(2f)
                            currentZoom = nextZoom
                            scope.launch { camera.moveTo(center, zoom = nextZoom, animate = true) }
                        },
                        onRecenter = {
                            scope.launch {
                                val targetBounds = contentBounds
                                if (targetBounds != null) {
                                    camera.fit(targetBounds, padding = 38.dp, animate = true)
                                } else {
                                    currentZoom = DefaultChinaZoom
                                    camera.moveTo(DefaultChinaCenter, zoom = DefaultChinaZoom, animate = true)
                                }
                            }
                        },
                        onRefresh = viewModel::refresh,
                        isRefreshing = uiState.isLoading,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 12.dp),
                    )
                }

                // 底部悬浮标点详情卡片（已保存地点优先；否则展示搜索选中的 POI）
                selected?.let { place ->
                    val hasCoordinates = !place.latitude.isNullOrBlank() && !place.longitude.isNullOrBlank()
                    MapPlaceCard(
                        location = place,
                        onOpen = {
                            selectedId = null
                            onAdventureClick(place.id)
                        },
                        onDirections = if (hasCoordinates) ({ directionsFor = place }) else null,
                        onDismiss = { selectedId = null },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .widthIn(max = 560.dp)
                            .padding(start = 12.dp, end = 12.dp, bottom = 104.dp),
                    )
                } ?: selectedPoi?.let { poi ->
                    val addressText = poi.displayName.ifBlank { poi.name }
                    val coordsText = "${poi.lat}, ${poi.lon}"
                    MapPoiDetailCard(
                        poi = poi,
                        onCopyAddress = {
                            clipboard.setText(AnnotatedString(addressText))
                            scope.launch { snackbarHostState.showSnackbar("已复制地址") }
                        },
                        onCopyCoordinates = {
                            clipboard.setText(AnnotatedString(coordsText))
                            scope.launch { snackbarHostState.showSnackbar("已复制经纬度") }
                        },
                        onAddLocation = {
                            selectedPoi = null
                            onAddAdventureClick()
                        },
                        onDismiss = { selectedPoi = null },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .widthIn(max = 560.dp)
                            .padding(start = 12.dp, end = 12.dp, bottom = 104.dp),
                    )
                }

                // 纯 Miuix OverlayBottomSheet：位置复制操作面板（必须在 Miuix Scaffold 内部渲染）
                val actionPlace = directionsFor
                MapLocationActionsSheet(
                    show = actionPlace != null,
                    placeName = actionPlace?.name.orEmpty(),
                    latitude = actionPlace?.latitude.orEmpty(),
                    longitude = actionPlace?.longitude.orEmpty(),
                    address = actionPlace?.location,
                    onCopied = { message ->
                        scope.launch { snackbarHostState.showSnackbar(message) }
                    },
                    onDismiss = { directionsFor = null },
                )

                // 纯 Miuix OverlayBottomSheet：视图、底图样式与图层筛选面板
                MapFilterSheet(
                    show = showFilterSheet,
                    filters = uiState.filters,
                    categoryCounts = uiState.categoryCounts,
                    onToggleCategory = viewModel::toggleCategory,
                    onToggleVisited = viewModel::toggleVisitedFilter,
                    onTogglePlanned = viewModel::togglePlannedFilter,
                    onToggleShowRegions = viewModel::toggleShowRegions,
                    onToggleShowCities = viewModel::toggleShowCities,
                    activeMapStyleCode = uiState.activeMapStyleCode,
                    isUpdatingMapStyle = uiState.isUpdatingMapStyle,
                    onSelectMapStyle = viewModel::selectMapStyle,
                    onClearFilters = viewModel::clearFilters,
                    onDismiss = { showFilterSheet = false },
                )
            }
        }
    }
}

@Composable
private fun MapFloatingActionIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    highlighted: Boolean,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (highlighted) colors.primary else colors.surfaceContainer.copy(alpha = 0.96f),
        border = BorderStroke(
            0.75.dp,
            if (highlighted) colors.primary else colors.outline.copy(alpha = 0.25f),
        ),
        shadowElevation = 6.dp,
    ) {
        IconButton(
            onClick = onClick,
            minWidth = 48.dp,
            minHeight = 48.dp,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (highlighted) colors.onPrimary else colors.onSurfaceContainer,
                modifier = Modifier.size(21.dp),
            )
        }
    }
}

private fun GeoBounds.centerPoint(): GeoPoint {
    val centerLat = (south + north) / 2.0
    val centerLng = if (east >= west) {
        (west + east) / 2.0
    } else {
        val raw = (west + east + 360.0) / 2.0
        if (raw > 180.0) raw - 360.0 else raw
    }
    return GeoPoint(latitude = centerLat, longitude = centerLng)
}

/** The width of the "In view" list beside the map on a wide window. */
private val SideSheetWidth = 360.dp
