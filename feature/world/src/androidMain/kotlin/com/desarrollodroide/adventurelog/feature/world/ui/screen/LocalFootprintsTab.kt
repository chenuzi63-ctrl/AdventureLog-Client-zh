package com.desarrollodroide.adventurelog.feature.world.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.desarrollodroide.adventurelog.core.data.local.ChinaNationalRoad
import com.desarrollodroide.adventurelog.core.data.local.ChinaRailLine
import com.desarrollodroide.adventurelog.core.data.local.ChinaRegionSeed
import com.desarrollodroide.adventurelog.core.data.local.ChinaScenicSpot
import com.desarrollodroide.adventurelog.feature.ui.components.ContentColumn
import com.desarrollodroide.adventurelog.feature.ui.components.FloatingBottomBarSnackbarHost
import com.desarrollodroide.adventurelog.feature.ui.components.MaxContentWidth
import com.desarrollodroide.adventurelog.feature.ui.components.TopLevelBottomSheet
import com.desarrollodroide.adventurelog.feature.ui.components.TopLevelDialog
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import com.desarrollodroide.adventurelog.feature.world.ui.poster.ChinaFootprintMapCard
import com.desarrollodroide.adventurelog.feature.world.ui.poster.rememberLocalFootprintPosterLauncher
import com.desarrollodroide.adventurelog.feature.world.viewmodel.LocalFootprintCategory
import com.desarrollodroide.adventurelog.feature.world.viewmodel.LocalFootprintCheckinItem
import com.desarrollodroide.adventurelog.feature.world.viewmodel.LocalFootprintStatsSummary
import com.desarrollodroide.adventurelog.feature.world.viewmodel.LocalFootprintsUiState
import com.desarrollodroide.adventurelog.feature.world.viewmodel.LocalFootprintsViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import org.koin.compose.getKoin
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical

private enum class CheckinInputMode(val label: String) {
    REGION("省/市/区县"),
    COORDINATE("经纬度匹配"),
    SCENIC("景区"),
    RAIL("轨道"),
    HIGHWAY("国道"),
}

@Composable
private fun rememberLocalFootprintsViewModel(): LocalFootprintsViewModel {
    val koin = getKoin()
    return viewModel(
        initializer = {
            koin.getOrNull<LocalFootprintsViewModel>() ?: LocalFootprintsViewModel(
                footprintService = koin.get(),
                chinaExtRepository = koin.get(),
                catalogLoader = koin.get(),
            )
        },
    )
}

/**
 * 纯本地中国足迹打卡中心主入口（纯 Miuix 0.9.4，断网完全可用）。
 */
@Composable
fun LocalFootprintsTab(
    modifier: Modifier = Modifier,
    viewModel: LocalFootprintsViewModel = rememberLocalFootprintsViewModel(),
    bottomContentPadding: Dp = 104.dp,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var posterNotice by remember { mutableStateOf<String?>(null) }
    val posterLauncher = rememberLocalFootprintPosterLauncher(
        onMessage = { posterNotice = it },
    )
    LocalFootprintsContent(
        state = uiState,
        onSelectCategory = viewModel::selectCategory,
        onSelectProvince = viewModel::selectProvince,
        onAddRegionCheckin = viewModel::addRegionCheckin,
        onAddCoordinateCheckin = viewModel::addCoordinateCheckin,
        onAddScenicCheckin = viewModel::addScenicCheckin,
        onAddRailCheckin = viewModel::addRailCheckin,
        onAddHighwayCheckin = viewModel::addHighwayCheckin,
        onDeleteCheckin = viewModel::deleteCheckin,
        onClearNotice = viewModel::clearNotice,
        onClearFormError = viewModel::clearFormError,
        onRetryObserve = viewModel::retryObserveCheckins,
        isExportingPoster = posterLauncher.isExporting,
        posterNotice = posterNotice,
        onClearPosterNotice = { posterNotice = null },
        onGeneratePoster = { posterLauncher.sharePoster(uiState) },
        modifier = modifier,
        bottomContentPadding = bottomContentPadding,
    )
}

@Composable
fun LocalFootprintsContent(
    state: LocalFootprintsUiState,
    onSelectCategory: (LocalFootprintCategory) -> Unit,
    onAddRegionCheckin: (String, () -> Unit) -> Unit,
    onAddCoordinateCheckin: (String, String, () -> Unit) -> Unit,
    onAddScenicCheckin: (ChinaScenicSpot, () -> Unit) -> Unit,
    onAddRailCheckin: (ChinaRailLine, () -> Unit) -> Unit,
    onAddHighwayCheckin: (ChinaNationalRoad, () -> Unit) -> Unit,
    onDeleteCheckin: (String) -> Unit,
    onClearNotice: () -> Unit,
    onClearFormError: () -> Unit,
    modifier: Modifier = Modifier,
    bottomContentPadding: Dp = 104.dp,
    onSelectProvince: (String?) -> Unit = {},
    onRetryObserve: () -> Unit = {},
    isExportingPoster: Boolean = false,
    posterNotice: String? = null,
    onClearPosterNotice: () -> Unit = {},
    onGeneratePoster: () -> Unit = {},
) {
    val scrollBehavior = MiuixScrollBehavior()
    val snackbarHostState = remember { SnackbarHostState() }
    var addSheetOpen by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<LocalFootprintCheckinItem?>(null) }

    LaunchedEffect(state.notice) {
        val message = state.notice
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            onClearNotice()
        }
    }

    LaunchedEffect(posterNotice) {
        val message = posterNotice
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            onClearPosterNotice()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = {
            FloatingBottomBarSnackbarHost(
                state = snackbarHostState,
                bottomBarClearance = bottomContentPadding,
            )
        },
        topBar = {
            TopAppBar(
                title = "中国足迹",
                largeTitle = "中国足迹",
                subtitle = "离线空间匹配 · 本机持久保存",
                scrollBehavior = scrollBehavior,
                defaultWindowInsetsPadding = false,
            )
        },
    ) { innerPadding ->
        ContentColumn(maxWidth = MaxContentWidth) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(scrollBehavior.nestedScrollConnection)
                    .overScrollVertical(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = innerPadding.calculateTopPadding() + 8.dp,
                    bottom = innerPadding.calculateBottomPadding() + bottomContentPadding,
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item(key = "overview") {
                    FootprintOverviewCard(
                        stats = state.stats,
                        isExportingPoster = isExportingPoster,
                        onAddClick = {
                            onClearFormError()
                            addSheetOpen = true
                        },
                        onGeneratePosterClick = onGeneratePoster,
                    )
                }

                item(key = "chinaMap") {
                    ChinaFootprintMapCard(
                        polygons = state.provincePolygons,
                        litProvinceAdcodes = state.litProvinceAdcodes,
                        selectedProvinceAdcode = state.selectedProvinceAdcode,
                        provinceCheckinCounts = state.provinceCheckinCounts,
                        stats = state.stats,
                        regions = state.regions,
                        checkins = state.checkins,
                        onSelectProvince = onSelectProvince,
                    )
                }

                item(key = "metrics") {
                    FootprintMetricsGrid(stats = state.stats)
                }

                item(key = "filterRow") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SmallTitle(
                            text = "打卡记录（${state.filteredCheckins.size}）",
                            insideMargin = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            LocalFootprintCategory.entries.forEach { category ->
                                val selected = state.selectedCategory == category
                                CategoryPill(
                                    label = category.label,
                                    selected = selected,
                                    onClick = { onSelectCategory(category) },
                                )
                            }
                        }
                    }
                }

                state.observeError?.let { observeError ->
                    item(key = "observeError") {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 16.dp,
                            insideMargin = PaddingValues(16.dp),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = observeError,
                                    style = MiuixTheme.textStyles.body2,
                                    color = MiuixTheme.colorScheme.error,
                                )
                                TextButton(
                                    text = "重新加载",
                                    onClick = onRetryObserve,
                                )
                            }
                        }
                    }
                }

                if (state.isLoading) {
                    item(key = "loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(size = 24.dp, strokeWidth = 2.5.dp)
                        }
                    }
                } else if (state.filteredCheckins.isEmpty()) {
                    item(key = "empty") {
                        EmptyFootprintsCard()
                    }
                } else {
                    items(
                        items = state.filteredCheckins,
                        key = { it.id },
                    ) { item ->
                        FootprintCheckinRowCard(
                            item = item,
                            onDeleteClick = { pendingDelete = item },
                        )
                    }
                }

                item(key = "footer") {
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
    }

    AddFootprintCheckinSheet(
        show = addSheetOpen,
        state = state,
        onDismiss = {
            if (!state.isSubmitting) {
                addSheetOpen = false
                onClearFormError()
            }
        },
        onClearError = onClearFormError,
        onSubmitRegion = { query ->
            onAddRegionCheckin(query) { addSheetOpen = false }
        },
        onSubmitCoordinate = { lat, lng ->
            onAddCoordinateCheckin(lat, lng) { addSheetOpen = false }
        },
        onSubmitScenic = { spot ->
            onAddScenicCheckin(spot) { addSheetOpen = false }
        },
        onSubmitRail = { line ->
            onAddRailCheckin(line) { addSheetOpen = false }
        },
        onSubmitHighway = { road ->
            onAddHighwayCheckin(road) { addSheetOpen = false }
        },
    )

    val deleteTarget = pendingDelete
    TopLevelDialog(
        show = deleteTarget != null,
        title = "删除这条打卡记录？",
        summary = deleteTarget?.let { "将从本机移除「${it.title}」，足迹统计会立即同步更新。" }.orEmpty(),
        onDismissRequest = { pendingDelete = null },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TextButton(
                text = "取消",
                onClick = { pendingDelete = null },
                modifier = Modifier.weight(1f),
            )
            TextButton(
                text = "确认删除",
                onClick = {
                    val targetId = deleteTarget?.id
                    pendingDelete = null
                    if (targetId != null) onDeleteCheckin(targetId)
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.textButtonColorsPrimary(
                    color = MiuixTheme.colorScheme.error,
                    textColor = MiuixTheme.colorScheme.onError,
                ),
            )
        }
    }
}

@Composable
private fun FootprintOverviewCard(
    stats: LocalFootprintStatsSummary,
    isExportingPoster: Boolean,
    onAddClick: () -> Unit,
    onGeneratePosterClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
        insideMargin = PaddingValues(18.dp),
        colors = CardDefaults.defaultColors(
            color = colors.primaryContainer.copy(alpha = 0.55f),
            contentColor = colors.onSurfaceContainer,
        ),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .squircleBackground(
                            color = colors.primary.copy(alpha = 0.18f),
                            cornerRadius = 12.dp,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = ChinaIcons.Map,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "已点亮 ${stats.provinceCount} / ${stats.totalProvinces} 个省级行政区",
                        style = MiuixTheme.textStyles.title4,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurfaceContainer,
                    )
                    Text(
                        text = "累计 ${stats.totalCheckins} 条本地打卡 · 离线空间匹配可用",
                        style = MiuixTheme.textStyles.footnote1,
                        color = colors.onSurfaceVariantSummary,
                    )
                }
            }

            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val gap = 10.dp
                val inset = 6.dp
                val labelWidth = (maxWidth - gap) / 2 - inset * 2
                val buttonStyle = MiuixTheme.textStyles.button
                // 为四个汉字和字距预留空间。优先隐藏图标，再按剩余宽度限制字号。
                val density = LocalDensity.current
                val textWidth = with(density) { buttonStyle.fontSize.toDp() * 4.4f }
                val showIcons = textWidth + 20.dp <= labelWidth
                val labelStyle = if (textWidth > labelWidth) {
                    buttonStyle.copy(fontSize = with(density) { (labelWidth / 4.4f).toSp() })
                } else {
                    buttonStyle
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                ) {
                    Button(
                        onClick = onAddClick,
                        colors = ButtonDefaults.buttonColorsPrimary(),
                        modifier = Modifier.weight(1f),
                        insideMargin = PaddingValues(horizontal = inset, vertical = 11.dp),
                    ) {
                        if (showIcons) {
                            Icon(
                                imageVector = ChinaIcons.Add,
                                contentDescription = null,
                                tint = colors.onPrimary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.size(4.dp))
                        }
                        Text(
                            text = "新增打卡",
                            style = labelStyle,
                            color = colors.onPrimary,
                            maxLines = 1,
                        )
                    }
                    Button(
                        onClick = onGeneratePosterClick,
                        enabled = !isExportingPoster,
                        colors = ButtonDefaults.buttonColors(),
                        modifier = Modifier.weight(1f),
                        insideMargin = PaddingValues(horizontal = inset, vertical = 11.dp),
                    ) {
                        if (showIcons) {
                            Icon(
                                imageVector = ChinaIcons.Layers,
                                contentDescription = null,
                                tint = colors.onSurfaceContainer,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.size(4.dp))
                        }
                        Text(
                            text = if (isExportingPoster) "生成中" else "足迹长图",
                            style = labelStyle,
                            color = colors.onSurfaceContainer,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FootprintMetricsGrid(stats: LocalFootprintStatsSummary) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            MetricTile(
                label = "省级",
                value = "${stats.provinceCount}",
                subtitle = "共 ${stats.totalProvinces}",
                modifier = Modifier.weight(1f),
            )
            MetricTile(
                label = "城市",
                value = "${stats.cityCount}",
                subtitle = "已归并",
                modifier = Modifier.weight(1f),
            )
            MetricTile(
                label = "区县",
                value = "${stats.districtCount}",
                subtitle = "已点亮",
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            MetricTile(
                label = "景区",
                value = "${stats.scenicCount}",
                subtitle = "目录 ${stats.totalScenicSpots}",
                modifier = Modifier.weight(1f),
            )
            MetricTile(
                label = "轨道",
                value = "${stats.railCount}",
                subtitle = "目录 ${stats.totalRailLines}",
                modifier = Modifier.weight(1f),
            )
            MetricTile(
                label = "国道",
                value = "${stats.highwayCount}",
                subtitle = "目录 ${stats.totalNationalRoads}",
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    Card(
        modifier = modifier,
        cornerRadius = 16.dp,
        insideMargin = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = label,
                style = MiuixTheme.textStyles.footnote1,
                color = colors.onSurfaceVariantSummary,
            )
            Text(
                text = value,
                style = MiuixTheme.textStyles.title3,
                fontWeight = FontWeight.Bold,
                color = colors.onSurfaceContainer,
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
}

@Composable
private fun CategoryPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) colors.primary else colors.surfaceContainer,
        contentColor = if (selected) colors.onPrimary else colors.onSurfaceContainer,
        border = if (selected) null else BorderStroke(0.5.dp, colors.dividerLine.copy(alpha = 0.6f)),
        modifier = Modifier.heightIn(min = 32.dp),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MiuixTheme.textStyles.footnote1,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (selected) colors.onPrimary else colors.onSurfaceContainer,
            )
        }
    }
}

@Composable
private fun EmptyFootprintsCard() {
    val colors = MiuixTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        insideMargin = PaddingValues(20.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = ChinaIcons.Location,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(28.dp),
            )
            Text(
                text = "还没有足迹打卡记录",
                style = MiuixTheme.textStyles.title4,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurfaceContainer,
            )
            Text(
                text = "点击上方「新增打卡」，支持输入省/市/区县、6 位 adcode 或 WGS-84 经纬度离线点亮中国版图。",
                style = MiuixTheme.textStyles.footnote1,
                color = colors.onSurfaceVariantSummary,
            )
        }
    }
}

@Composable
private fun FootprintCheckinRowCard(
    item: LocalFootprintCheckinItem,
    onDeleteClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val formattedTime = remember(item.checkedAt) {
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA).format(Date(item.checkedAt))
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 16.dp,
        insideMargin = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .squircleBackground(
                        color = colors.primary.copy(alpha = 0.14f),
                        cornerRadius = 10.dp,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = when (item.category) {
                        LocalFootprintCategory.SCENIC -> ChinaIcons.Pin
                        LocalFootprintCategory.RAIL,
                        LocalFootprintCategory.HIGHWAY,
                        -> ChinaIcons.Layers
                        else -> ChinaIcons.Location
                    },
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = item.title,
                    style = MiuixTheme.textStyles.body2,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurfaceContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = buildString {
                        append(item.regionText)
                        item.adcode?.let { append(" · $it") }
                    },
                    style = MiuixTheme.textStyles.footnote1,
                    color = colors.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${item.sourceLabel} · $formattedTime",
                    style = MiuixTheme.textStyles.footnote2,
                    color = colors.onSurfaceVariantSummary,
                )
            }
            IconButton(
                onClick = onDeleteClick,
                modifier = Modifier.size(36.dp),
            ) {
                Icon(
                    imageVector = ChinaIcons.Delete,
                    contentDescription = "删除打卡",
                    tint = colors.error,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun AddFootprintCheckinSheet(
    show: Boolean,
    state: LocalFootprintsUiState,
    onDismiss: () -> Unit,
    onClearError: () -> Unit,
    onSubmitRegion: (String) -> Unit,
    onSubmitCoordinate: (String, String) -> Unit,
    onSubmitScenic: (ChinaScenicSpot) -> Unit,
    onSubmitRail: (ChinaRailLine) -> Unit,
    onSubmitHighway: (ChinaNationalRoad) -> Unit,
) {
    var mode by remember { mutableStateOf(CheckinInputMode.REGION) }
    var regionInput by remember { mutableStateOf("") }
    var latInput by remember { mutableStateOf("") }
    var lngInput by remember { mutableStateOf("") }
    var catalogQuery by remember { mutableStateOf("") }

    LaunchedEffect(show) {
        if (show) {
            regionInput = ""
            latInput = ""
            lngInput = ""
            catalogQuery = ""
        }
    }

    val colors = MiuixTheme.colorScheme

    TopLevelBottomSheet(
        show = show,
        title = "新增离线足迹打卡",
        onDismissRequest = onDismiss,
        insideMargin = DpSize(16.dp, 0.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CheckinInputMode.entries.forEach { entry ->
                    CategoryPill(
                        label = entry.label,
                        selected = mode == entry,
                        onClick = {
                            mode = entry
                            catalogQuery = ""
                            onClearError()
                        },
                    )
                }
            }

            if (!state.formError.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .squircleBackground(
                            color = colors.errorContainer.copy(alpha = 0.65f),
                            cornerRadius = 12.dp,
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = state.formError,
                        style = MiuixTheme.textStyles.footnote1,
                        color = colors.onErrorContainer,
                    )
                }
            }

            when (mode) {
                CheckinInputMode.REGION -> {
                    Text(
                        text = "输入省/市/区县名称或 6 位 adcode（如「成都市」「武侯区」「510107」），系统将自动向上归并省/市/区县层级。",
                        style = MiuixTheme.textStyles.footnote1,
                        color = colors.onSurfaceVariantSummary,
                    )
                    TextField(
                        value = regionInput,
                        onValueChange = {
                            regionInput = it
                            onClearError()
                        },
                        label = "输入省/市/区县名称或 6 位 adcode",
                        useLabelAsPlaceholder = true,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    val suggestions = remember(regionInput, state.regions) {
                        val q = regionInput.trim()
                        if (q.isEmpty()) {
                            state.regions.take(8)
                        } else {
                            state.regions.filter {
                                it.name.contains(q, ignoreCase = true) || it.adcode.startsWith(q)
                            }.take(8)
                        }
                    }
                    if (suggestions.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "快捷选择",
                                style = MiuixTheme.textStyles.footnote2,
                                color = colors.onSurfaceVariantSummary,
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                suggestions.forEach { region: ChinaRegionSeed ->
                                    CategoryPill(
                                        label = "${region.name} (${region.adcode})",
                                        selected = regionInput.trim() == region.adcode || regionInput.trim() == region.name,
                                        onClick = {
                                            regionInput = region.adcode
                                            onClearError()
                                        },
                                    )
                                }
                            }
                        }
                    }
                    Button(
                        onClick = { onSubmitRegion(regionInput) },
                        enabled = regionInput.isNotBlank() && !state.isSubmitting,
                        colors = ButtonDefaults.buttonColorsPrimary(),
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 11.dp),
                    ) {
                        Text(
                            text = if (state.isSubmitting) "写入中…" else "确认打卡",
                            style = MiuixTheme.textStyles.button,
                            color = colors.onPrimary,
                        )
                    }
                }

                CheckinInputMode.COORDINATE -> {
                    Text(
                        text = "输入 WGS-84 经纬度，完全离线调用本地边界数据匹配省级行政区并写入足迹。",
                        style = MiuixTheme.textStyles.footnote1,
                        color = colors.onSurfaceVariantSummary,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        TextField(
                            value = latInput,
                            onValueChange = {
                                latInput = it
                                onClearError()
                            },
                            label = "纬度（如 39.9042）",
                            useLabelAsPlaceholder = true,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Next,
                            ),
                            modifier = Modifier.weight(1f),
                        )
                        TextField(
                            value = lngInput,
                            onValueChange = {
                                lngInput = it
                                onClearError()
                            },
                            label = "经度（如 116.4074）",
                            useLabelAsPlaceholder = true,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Done,
                            ),
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Button(
                        onClick = { onSubmitCoordinate(latInput, lngInput) },
                        enabled = latInput.isNotBlank() && lngInput.isNotBlank() && !state.isSubmitting,
                        colors = ButtonDefaults.buttonColorsPrimary(),
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 11.dp),
                    ) {
                        Text(
                            text = if (state.isSubmitting) "空间匹配中…" else "匹配并打卡",
                            style = MiuixTheme.textStyles.button,
                            color = colors.onPrimary,
                        )
                    }
                }

                CheckinInputMode.SCENIC -> {
                    TextField(
                        value = catalogQuery,
                        onValueChange = { catalogQuery = it },
                        label = "搜索本地景区名称或地区",
                        useLabelAsPlaceholder = true,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    val matched = remember(catalogQuery, state.scenicSpots) {
                        val q = catalogQuery.trim()
                        if (q.isEmpty()) {
                            state.scenicSpots.take(10)
                        } else {
                            state.scenicSpots.filter {
                                it.name.contains(q, ignoreCase = true) ||
                                    it.regionText.contains(q, ignoreCase = true)
                            }.take(10)
                        }
                    }
                    matched.forEach { spot ->
                        CatalogPickRow(
                            title = "${spot.name}（${spot.level}）",
                            subtitle = spot.regionText,
                            enabled = !state.isSubmitting,
                            onClick = { onSubmitScenic(spot) },
                        )
                        HorizontalDivider(color = colors.dividerLine.copy(alpha = 0.4f))
                    }
                }

                CheckinInputMode.RAIL -> {
                    TextField(
                        value = catalogQuery,
                        onValueChange = { catalogQuery = it },
                        label = "搜索高铁/轨道线路",
                        useLabelAsPlaceholder = true,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    val matched = remember(catalogQuery, state.railLines) {
                        val q = catalogQuery.trim()
                        if (q.isEmpty()) {
                            state.railLines.take(10)
                        } else {
                            state.railLines.filter {
                                it.name.contains(q, ignoreCase = true) ||
                                    it.startCity.contains(q, ignoreCase = true) ||
                                    it.endCity.contains(q, ignoreCase = true)
                            }.take(10)
                        }
                    }
                    matched.forEach { line ->
                        CatalogPickRow(
                            title = line.name,
                            subtitle = "${line.startCity} — ${line.endCity}",
                            enabled = !state.isSubmitting,
                            onClick = { onSubmitRail(line) },
                        )
                        HorizontalDivider(color = colors.dividerLine.copy(alpha = 0.4f))
                    }
                }

                CheckinInputMode.HIGHWAY -> {
                    TextField(
                        value = catalogQuery,
                        onValueChange = { catalogQuery = it },
                        label = "搜索国道编号或名称（如 G318）",
                        useLabelAsPlaceholder = true,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    val matched = remember(catalogQuery, state.nationalRoads) {
                        val q = catalogQuery.trim()
                        if (q.isEmpty()) {
                            state.nationalRoads.take(10)
                        } else {
                            state.nationalRoads.filter {
                                it.code.contains(q, ignoreCase = true) ||
                                    it.name.contains(q, ignoreCase = true) ||
                                    it.regionHint.contains(q, ignoreCase = true)
                            }.take(10)
                        }
                    }
                    matched.forEach { road ->
                        CatalogPickRow(
                            title = "${road.code} ${road.name}",
                            subtitle = road.regionHint,
                            enabled = !state.isSubmitting,
                            onClick = { onSubmitHighway(road) },
                        )
                        HorizontalDivider(color = colors.dividerLine.copy(alpha = 0.4f))
                    }
                }
            }
        }
    }
}

@Composable
private fun CatalogPickRow(
    title: String,
    subtitle: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MiuixTheme.textStyles.body2,
                fontWeight = FontWeight.Medium,
                color = colors.onSurfaceContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MiuixTheme.textStyles.footnote2,
                color = colors.onSurfaceVariantSummary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        TextButton(
            text = "打卡",
            enabled = enabled,
            onClick = onClick,
            colors = ButtonDefaults.textButtonColorsPrimary(),
        )
    }
}
