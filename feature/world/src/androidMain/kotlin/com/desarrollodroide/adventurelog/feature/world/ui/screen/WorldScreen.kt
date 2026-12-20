package com.desarrollodroide.adventurelog.feature.world.ui.screen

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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adventurelog.china.contract.AnnualFootprintPosterUiModel
import com.adventurelog.china.contract.FootprintSummaryUiModel
import com.adventurelog.china.contract.ScenicSpotItemUiModel
import com.adventurelog.china.contract.TransportLineItemUiModel
import com.adventurelog.china.ui.components.AnnualFootprintPosterCard
import com.adventurelog.china.ui.components.FootprintSummaryCard
import com.adventurelog.china.ui.components.ScenicSpotCheckInCard
import com.adventurelog.china.ui.components.TransportLineCheckInItem
import com.desarrollodroide.adventurelog.core.common.utils.formatDateForDisplay
import com.desarrollodroide.adventurelog.core.model.AnnualFootprintReport
import com.desarrollodroide.adventurelog.core.model.FootprintSummary
import com.desarrollodroide.adventurelog.core.model.ScenicSpotRecord
import com.desarrollodroide.adventurelog.core.model.TransportLineRecord
import com.desarrollodroide.adventurelog.feature.ui.components.ContentColumn
import com.desarrollodroide.adventurelog.feature.ui.theme.ChinaMiuixTheme
import com.desarrollodroide.adventurelog.feature.world.ui.poster.saveAnnualFootprintPosterToGallery
import com.desarrollodroide.adventurelog.feature.world.ui.poster.shareAnnualFootprintPoster
import com.desarrollodroide.adventurelog.feature.world.ui.state.FootprintSection
import com.desarrollodroide.adventurelog.feature.world.ui.state.ScenicFilter
import com.desarrollodroide.adventurelog.feature.world.ui.state.WorldUiState
import com.desarrollodroide.adventurelog.feature.world.viewmodel.WorldViewModel
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.TabRow
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Download
import top.yukonga.miuix.kmp.icon.extended.Location
import top.yukonga.miuix.kmp.icon.extended.Refresh
import top.yukonga.miuix.kmp.icon.extended.Share
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * F3 中国式足迹打卡中心。
 *
 * 入口签名与此前的国家列表保持一致，供 `WorldPane` 与 `worldGraph` 直接调用；
 * 页面内部整体切换为 `ChinaRepository` 的 F3 足迹接口与 Miuix 0.9.4 组件。
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun WorldScreen(
    onCountryClick: (String) -> Unit,
    onMapClick: () -> Unit,
    modifier: Modifier = Modifier,
    /** 兼容旧入口：足迹中心不再展示国家列表，保留参数避免破坏调用方。 */
    selectedCountryCode: String? = null,
    /** 兼容旧入口：足迹中心没有国家列表可自动打开。 */
    onFirstLoaded: ((String) -> Unit)? = null,
    viewModel: WorldViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ChinaMiuixTheme {
        WorldFootprintContent(
            uiState = uiState,
            viewModel = viewModel,
            onMapClick = onMapClick,
            modifier = modifier,
        )
    }
}

@Composable
private fun WorldFootprintContent(
    uiState: WorldUiState,
    viewModel: WorldViewModel,
    onMapClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ContentColumn(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            FootprintHeaderRow(
                onMapClick = onMapClick,
                onRefresh = viewModel::onRefresh,
            )
            SummaryHeader(
                uiState = uiState,
                onOpenAllFootprints = viewModel::onOpenAllFootprints,
                onRetry = viewModel::onRefresh,
            )
            SectionTabs(
                selectedSection = uiState.selectedSection,
                onSelect = viewModel::onSectionSelected,
            )
            NoticeBanner(
                notice = uiState.notice,
                onDismiss = viewModel::onDismissNotice,
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                PullToRefresh(
                    isRefreshing = uiState.isRefreshing,
                    onRefresh = viewModel::onRefresh,
                    modifier = Modifier.fillMaxSize(),
                    color = MiuixTheme.colorScheme.primary,
                    refreshTexts = listOf("下拉刷新", "松开刷新", "正在刷新…", "刷新成功"),
                ) {
                    when (uiState.selectedSection) {
                        FootprintSection.SCENIC -> ScenicSection(
                            uiState = uiState,
                            onFilterSelected = viewModel::onScenicFilterSelected,
                            onToggleCheckIn = viewModel::onToggleScenicCheckIn,
                            onRetry = viewModel::onRetryCurrentSection,
                        )
                        FootprintSection.RAIL -> TransportSection(
                            title = "高铁线路",
                            subtitle = transportSubtitle(
                                records = uiState.railLines,
                                emptyHint = "记录你乘坐过的高铁线路",
                            ),
                            records = uiState.railLines,
                            isHighSpeedRail = true,
                            isLoading = uiState.railLoading,
                            error = uiState.railError,
                            loadingMessage = "正在加载高铁线路…",
                            emptyMessage = "暂无高铁线路数据",
                            onToggleCheckIn = viewModel::onToggleRailLine,
                            onRetry = viewModel::onRetryCurrentSection,
                        )
                        FootprintSection.ROAD -> TransportSection(
                            title = "旅行国道",
                            subtitle = transportSubtitle(
                                records = uiState.nationalRoads,
                                emptyHint = "记录你自驾走过的旅行国道",
                            ),
                            records = uiState.nationalRoads,
                            isHighSpeedRail = false,
                            isLoading = uiState.nationalRoadsLoading,
                            error = uiState.nationalRoadsError,
                            loadingMessage = "正在加载旅行国道…",
                            emptyMessage = "暂无旅行国道数据",
                            onToggleCheckIn = viewModel::onToggleNationalRoad,
                            onRetry = viewModel::onRetryCurrentSection,
                        )
                        FootprintSection.ANNUAL -> AnnualSection(
                            uiState = uiState,
                            onPreviousYear = viewModel::onPreviousYear,
                            onNextYear = viewModel::onNextYear,
                            onRetry = viewModel::onRetryCurrentSection,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FootprintHeaderRow(
    onMapClick: () -> Unit,
    onRefresh: () -> Unit,
) {
    val colorScheme = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 8.dp, top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "足迹打卡中心",
                style = MiuixTheme.textStyles.title4,
                fontWeight = FontWeight.Bold,
                color = colorScheme.onSurface,
                maxLines = 1,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "点亮省市区县、5A/4A 景区与高铁国道",
                style = MiuixTheme.textStyles.footnote2,
                color = colorScheme.onSurfaceContainerVariant,
                maxLines = 1,
            )
        }
        IconButton(onClick = onMapClick) {
            Icon(
                imageVector = MiuixIcons.Location,
                contentDescription = "打开地图",
                tint = colorScheme.onSurfaceVariantActions,
                modifier = Modifier.size(22.dp),
            )
        }
        IconButton(onClick = onRefresh) {
            Icon(
                imageVector = MiuixIcons.Refresh,
                contentDescription = "刷新足迹",
                tint = colorScheme.onSurfaceVariantActions,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun SummaryHeader(
    uiState: WorldUiState,
    onOpenAllFootprints: () -> Unit,
    onRetry: () -> Unit,
) {
    val summary = uiState.summary
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        if (summary == null && uiState.summaryLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(184.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        } else {
            FootprintSummaryCard(
                model = summary.orEmptySummary().toUiModel(),
                onOpenFootprints = onOpenAllFootprints,
                showAllAction = false,
            )
        }
        if (uiState.summaryError != null) {
            InlineMessage(
                text = uiState.summaryError,
                actionLabel = "重试",
                onAction = onRetry,
            )
        }
    }
}

@Composable
private fun SectionTabs(
    selectedSection: FootprintSection,
    onSelect: (FootprintSection) -> Unit,
) {
    TabRow(
        tabs = FootprintSection.entries.map { it.label },
        selectedTabIndex = selectedSection.ordinal,
        onTabSelected = { index -> onSelect(FootprintSection.entries[index]) },
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        minWidth = 64.dp,
        height = 40.dp,
        cornerRadius = 14.dp,
        itemSpacing = 8.dp,
    )
}

@Composable
private fun NoticeBanner(
    notice: String?,
    onDismiss: () -> Unit,
) {
    if (notice.isNullOrBlank()) return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = notice,
            modifier = Modifier.weight(1f),
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.error,
        )
        TextButton(
            text = "知道了",
            onClick = onDismiss,
            minHeight = 36.dp,
            minWidth = 56.dp,
        )
    }
}

@Composable
private fun ScenicSection(
    uiState: WorldUiState,
    onFilterSelected: (ScenicFilter) -> Unit,
    onToggleCheckIn: (ScenicSpotRecord) -> Unit,
    onRetry: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "scenic-filters") {
            TabRow(
                tabs = ScenicFilter.entries.map { it.label },
                selectedTabIndex = uiState.scenicFilter.ordinal,
                onTabSelected = { index -> onFilterSelected(ScenicFilter.entries[index]) },
                modifier = Modifier.fillMaxWidth(),
                minWidth = 64.dp,
                height = 38.dp,
                cornerRadius = 13.dp,
                itemSpacing = 8.dp,
            )
        }

        if (uiState.scenicError != null && uiState.scenicSpots.isNotEmpty()) {
            item(key = "scenic-error-banner") {
                InlineMessage(
                    text = uiState.scenicError,
                    actionLabel = "重试",
                    onAction = onRetry,
                )
            }
        }

        when {
            uiState.scenicLoading && uiState.scenicSpots.isEmpty() -> {
                item(key = "scenic-loading") { LoadingRow("正在加载景区足迹…") }
            }
            uiState.scenicError != null && uiState.scenicSpots.isEmpty() -> {
                item(key = "scenic-error") { ErrorRow(uiState.scenicError, onRetry) }
            }
            uiState.scenicSpots.isEmpty() -> {
                item(key = "scenic-empty") { EmptyRow(scenicEmptyMessage(uiState.scenicFilter)) }
            }
            else -> {
                items(
                    items = uiState.scenicSpots,
                    key = { spot -> spot.id },
                ) { spot ->
                    ScenicSpotCheckInCard(
                        model = spot.toUiModel(),
                        onToggleCheckIn = { onToggleCheckIn(spot) },
                    )
                }
            }
        }
    }
}

@Composable
private fun TransportSection(
    title: String,
    subtitle: String,
    records: List<TransportLineRecord>,
    isHighSpeedRail: Boolean,
    isLoading: Boolean,
    error: String?,
    loadingMessage: String,
    emptyMessage: String,
    onToggleCheckIn: (TransportLineRecord) -> Unit,
    onRetry: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "transport-header") {
            Column {
                Text(
                    text = title,
                    style = MiuixTheme.textStyles.title4,
                    fontWeight = FontWeight.Bold,
                    color = MiuixTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                )
            }
        }

        if (error != null && records.isNotEmpty()) {
            item(key = "transport-error-banner") {
                InlineMessage(text = error, actionLabel = "重试", onAction = onRetry)
            }
        }

        when {
            isLoading && records.isEmpty() -> {
                item(key = "transport-loading") { LoadingRow(loadingMessage) }
            }
            error != null && records.isEmpty() -> {
                item(key = "transport-error") { ErrorRow(error, onRetry) }
            }
            records.isEmpty() -> {
                item(key = "transport-empty") { EmptyRow(emptyMessage) }
            }
            else -> {
                items(
                    items = records,
                    key = { line -> line.code },
                ) { line ->
                    TransportLineCheckInItem(
                        model = line.toUiModel(isHighSpeedRail),
                        onToggleCheckIn = { onToggleCheckIn(line) },
                    )
                }
            }
        }
    }
}

private enum class PosterExportAction {
    SHARE,
    SAVE,
}

@Composable
private fun AnnualSection(
    uiState: WorldUiState,
    onPreviousYear: () -> Unit,
    onNextYear: () -> Unit,
    onRetry: () -> Unit,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val posterGraphicsLayer = rememberGraphicsLayer()
    val posterBackdropColor = MiuixTheme.colorScheme.surface
    var exportingAction by remember { mutableStateOf<PosterExportAction?>(null) }
    val report = uiState.annualReport
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "year-selector") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TextButton(
                    text = "上一年",
                    onClick = onPreviousYear,
                    enabled = uiState.reportYear > WorldUiState.MIN_REPORT_YEAR,
                )
                Text(
                    text = "${uiState.reportYear} 年",
                    style = MiuixTheme.textStyles.title3,
                    fontWeight = FontWeight.Bold,
                    color = MiuixTheme.colorScheme.onSurface,
                )
                TextButton(
                    text = "下一年",
                    onClick = onNextYear,
                    enabled = uiState.reportYear < uiState.currentYear,
                )
            }
        }

        when {
            report != null -> {
                item(key = "annual-poster") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .drawWithContent {
                                posterGraphicsLayer.record {
                                    // 填充当前主题底色，确保导出的圆角海报在深/浅色模式下均无透明黑角
                                    drawRect(color = posterBackdropColor)
                                    this@drawWithContent.drawContent()
                                }
                                drawLayer(posterGraphicsLayer)
                            },
                    ) {
                        AnnualFootprintPosterCard(model = report.toUiModel())
                    }
                }
                item(key = "annual-share") {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = {
                                if (exportingAction != null) return@Button
                                exportingAction = PosterExportAction.SHARE
                                coroutineScope.launch {
                                    try {
                                        shareAnnualFootprintPoster(
                                            context = context,
                                            report = report,
                                            captureBitmap = {
                                                check(
                                                    posterGraphicsLayer.size.width > 0 &&
                                                        posterGraphicsLayer.size.height > 0
                                                ) { "海报尚未完成绘制" }
                                                posterGraphicsLayer.toImageBitmap().asAndroidBitmap()
                                            },
                                        )
                                    } finally {
                                        exportingAction = null
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = exportingAction == null,
                            colors = ButtonDefaults.buttonColorsPrimary(),
                        ) {
                            Icon(
                                imageVector = MiuixIcons.Share,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (exportingAction == PosterExportAction.SHARE) {
                                    "正在生成海报…"
                                } else {
                                    "分享年度足迹"
                                },
                                style = MiuixTheme.textStyles.button,
                            )
                        }
                        Button(
                            onClick = {
                                if (exportingAction != null) return@Button
                                exportingAction = PosterExportAction.SAVE
                                coroutineScope.launch {
                                    try {
                                        saveAnnualFootprintPosterToGallery(
                                            context = context,
                                            year = report.year,
                                            captureBitmap = {
                                                check(
                                                    posterGraphicsLayer.size.width > 0 &&
                                                        posterGraphicsLayer.size.height > 0
                                                ) { "海报尚未完成绘制" }
                                                posterGraphicsLayer.toImageBitmap().asAndroidBitmap()
                                            },
                                        )
                                    } finally {
                                        exportingAction = null
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = exportingAction == null,
                            colors = ButtonDefaults.buttonColors(),
                        ) {
                            Icon(
                                imageVector = MiuixIcons.Download,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (exportingAction == PosterExportAction.SAVE) {
                                    "正在保存海报…"
                                } else {
                                    "保存海报到相册"
                                },
                                style = MiuixTheme.textStyles.button,
                            )
                        }
                    }
                }
                item(key = "annual-privacy") {
                    Text(
                        text = "分享内容仅包含年度聚合统计与省份名称，默认不含家庭住址等隐私信息。",
                        modifier = Modifier.fillMaxWidth(),
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            uiState.annualLoading -> {
                item(key = "annual-loading") { LoadingRow("正在加载 ${uiState.reportYear} 年足迹…") }
            }
            uiState.annualError != null -> {
                item(key = "annual-error") { ErrorRow(uiState.annualError, onRetry) }
            }
            else -> {
                item(key = "annual-empty") { EmptyRow("${uiState.reportYear} 年暂无足迹数据") }
            }
        }
    }
}

@Composable
private fun LoadingRow(message: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CircularProgressIndicator()
        Text(
            text = message,
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun ErrorRow(
    message: String,
    onRetry: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 40.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = message,
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.error,
            textAlign = TextAlign.Center,
        )
        Button(
            onClick = onRetry,
            colors = ButtonDefaults.buttonColorsPrimary(),
        ) {
            Text(text = "重试", style = MiuixTheme.textStyles.button)
        }
    }
}

@Composable
private fun EmptyRow(message: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 56.dp, horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = message,
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun InlineMessage(
    text: String,
    actionLabel: String,
    onAction: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = text,
            modifier = Modifier.weight(1f),
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.error,
        )
        TextButton(
            text = actionLabel,
            onClick = onAction,
            minHeight = 36.dp,
            minWidth = 56.dp,
        )
    }
}

// ── UI 模型映射 ──

private fun FootprintSummary?.orEmptySummary(): FootprintSummary = this ?: FootprintSummary()

private fun FootprintSummary.toUiModel(): FootprintSummaryUiModel = FootprintSummaryUiModel(
    provincesCount = provincesCount,
    provincesTotal = provincesTotal,
    citiesCount = citiesCount,
    districtsCount = districtsCount,
    scenic5ACount = scenic5aCount,
)

private fun ScenicSpotRecord.toUiModel(): ScenicSpotItemUiModel = ScenicSpotItemUiModel(
    id = id,
    name = name,
    levelLabel = level.trim().uppercase().ifBlank { "景区" },
    regionText = regionText.trim().ifBlank { "中国" },
    checkedIn = checkedIn,
    checkInDateText = checkInDate.toDisplayDate(),
)

private fun TransportLineRecord.toUiModel(isHighSpeedRail: Boolean): TransportLineItemUiModel {
    val route = listOfNotNull(
        startCity?.trim()?.takeIf { it.isNotEmpty() },
        endCity?.trim()?.takeIf { it.isNotEmpty() },
    ).joinToString(" → ")
    val hint = regionHint?.trim()?.takeIf { it.isNotEmpty() }
    val subtitle = if (isHighSpeedRail) {
        route.ifBlank { hint ?: "高铁线路" }
    } else {
        hint ?: route.ifBlank { "旅行国道" }
    }
    return TransportLineItemUiModel(
        code = code,
        name = name,
        isHighSpeedRail = isHighSpeedRail,
        subtitle = subtitle,
        checkedIn = checkedIn,
        checkInDateText = checkInDate.toDisplayDate(),
    )
}

private fun AnnualFootprintReport.toUiModel(): AnnualFootprintPosterUiModel = AnnualFootprintPosterUiModel(
    year = year,
    newProvincesCount = newProvincesCount,
    newCitiesCount = newCitiesCount,
    newScenicCount = newScenicCount,
    newLinesCount = newLinesCount,
    travelDays = travelDays,
    topProvinces = topProvinces.map { it.name },
)

private fun String?.toDisplayDate(): String? =
    this?.trim()?.takeIf { it.isNotEmpty() }?.let(::formatDateForDisplay)

private fun transportSubtitle(
    records: List<TransportLineRecord>,
    emptyHint: String,
): String = if (records.isEmpty()) {
    emptyHint
} else {
    "已打卡 ${records.count { it.checkedIn }} / ${records.size} 条，点击右侧按钮记录或取消"
}

private fun scenicEmptyMessage(filter: ScenicFilter): String = when (filter) {
    ScenicFilter.ALL -> "暂无景区数据"
    ScenicFilter.LEVEL_5A -> "暂无 5A 景区数据"
    ScenicFilter.LEVEL_4A -> "暂无 4A 景区数据"
    ScenicFilter.CHECKED_IN -> "还没有已打卡的景区，点击景区卡片右侧的“打卡”按钮点亮你去过的 5A / 4A 景区"
}
