package com.desarrollodroide.adventurelog.feature.world.ui.poster

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionContext
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCompositionContext
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.adventurelog.china.ui.share.LocalShareCardExporter
import com.adventurelog.china.ui.share.LocalShareMode
import com.adventurelog.china.ui.share.LocalShareResolution
import com.adventurelog.china.ui.share.buildLocalTextFallbackIntentSpec
import com.adventurelog.china.ui.share.resolveLocalSharePlan
import com.desarrollodroide.adventurelog.core.data.local.ChinaRegionSeed
import com.desarrollodroide.adventurelog.core.data.local.ProvinceMatch
import com.desarrollodroide.adventurelog.core.data.local.ProvincePolygon
import com.desarrollodroide.adventurelog.core.data.local.Wgs84Point
import com.desarrollodroide.adventurelog.feature.world.viewmodel.LocalFootprintCheckinItem
import com.desarrollodroide.adventurelog.feature.world.viewmodel.LocalFootprintStatsSummary
import com.desarrollodroide.adventurelog.feature.world.viewmodel.LocalFootprintsUiState
import com.desarrollodroide.adventurelog.feature.world.viewmodel.LocalFootprintsViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.theme.Colors
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.TextStyles

internal const val FOOTPRINT_POSTER_FOOTER: String = "旅迹 · 本地记录"
internal const val FOOTPRINT_POSTER_CHOOSER_TITLE: String = "分享中国足迹长图"
internal const val FOOTPRINT_POSTER_BUSY_NOTICE: String = "正在生成足迹长图，请稍候…"
internal const val FOOTPRINT_POSTER_FAILED_NOTICE: String = "暂时无法生成足迹长图，请稍后重试"
internal const val FOOTPRINT_POSTER_FALLBACK_NOTICE: String = "足迹长图生成失败，已切换为纯文本分享"

private const val CHINA_CENTER_LAT_RAD = 35.0 * Math.PI / 180.0
private val CHINA_COS_LAT = cos(CHINA_CENTER_LAT_RAD)
private const val POSTER_RENDER_WIDTH_DP = 390
private const val POSTER_MIN_WIDTH_PX = 1080
private const val POSTER_FEATURED_CHECKIN_LIMIT = 6

/** 中国 34 省离线版图投影边界（WGS-84 经纬度）。 */
internal data class ChinaMapBounds(
    val minLng: Double,
    val maxLng: Double,
    val minLat: Double,
    val maxLat: Double,
) {
    val spanX: Double get() = ((maxLng - minLng) * CHINA_COS_LAT).coerceAtLeast(1e-6)
    val spanY: Double get() = (maxLat - minLat).coerceAtLeast(1e-6)
}

internal fun computeChinaMapBounds(polygons: List<ProvincePolygon>): ChinaMapBounds {
    if (polygons.isEmpty()) {
        return ChinaMapBounds(minLng = 73.0, maxLng = 135.5, minLat = 17.8, maxLat = 53.8)
    }
    var minLng = Double.POSITIVE_INFINITY
    var maxLng = Double.NEGATIVE_INFINITY
    var minLat = Double.POSITIVE_INFINITY
    var maxLat = Double.NEGATIVE_INFINITY
    for (polygon in polygons) {
        for (pt in polygon.outer) {
            if (pt.lng < minLng) minLng = pt.lng
            if (pt.lng > maxLng) maxLng = pt.lng
            if (pt.lat < minLat) minLat = pt.lat
            if (pt.lat > maxLat) maxLat = pt.lat
        }
    }
    if (!minLng.isFinite() || !maxLng.isFinite() || !minLat.isFinite() || !maxLat.isFinite()) {
        return ChinaMapBounds(minLng = 73.0, maxLng = 135.5, minLat = 17.8, maxLat = 53.8)
    }
    return ChinaMapBounds(minLng = minLng, maxLng = maxLng, minLat = minLat, maxLat = maxLat)
}

internal data class ChinaMapViewport(
    val scale: Double,
    val offsetX: Double,
    val offsetY: Double,
)

internal fun computeChinaMapViewport(
    bounds: ChinaMapBounds,
    widthPx: Float,
    heightPx: Float,
    paddingPx: Float,
): ChinaMapViewport {
    val usableW = (widthPx - paddingPx * 2f).coerceAtLeast(1f).toDouble()
    val usableH = (heightPx - paddingPx * 2f).coerceAtLeast(1f).toDouble()
    val scale = min(usableW / bounds.spanX, usableH / bounds.spanY)
    val drawnW = bounds.spanX * scale
    val drawnH = bounds.spanY * scale
    val offsetX = paddingPx + (usableW - drawnW) / 2.0
    val offsetY = paddingPx + (usableH - drawnH) / 2.0
    return ChinaMapViewport(scale = scale, offsetX = offsetX, offsetY = offsetY)
}

internal fun projectChinaPoint(
    point: Wgs84Point,
    bounds: ChinaMapBounds,
    viewport: ChinaMapViewport,
): Pair<Float, Float> {
    val x = viewport.offsetX + (point.lng - bounds.minLng) * CHINA_COS_LAT * viewport.scale
    val y = viewport.offsetY + (bounds.maxLat - point.lat) * viewport.scale
    return x.toFloat() to y.toFloat()
}

internal fun unprojectChinaPoint(
    x: Float,
    y: Float,
    bounds: ChinaMapBounds,
    viewport: ChinaMapViewport,
): Wgs84Point {
    val lng = bounds.minLng + ((x - viewport.offsetX) / viewport.scale) / CHINA_COS_LAT
    val lat = bounds.maxLat - (y - viewport.offsetY) / viewport.scale
    return Wgs84Point(lng = lng, lat = lat)
}

internal fun hitTestChinaProvince(
    tapX: Float,
    tapY: Float,
    polygons: List<ProvincePolygon>,
    bounds: ChinaMapBounds,
    widthPx: Float,
    heightPx: Float,
    paddingPx: Float = 8f,
): ProvinceMatch? {
    if (polygons.isEmpty() || widthPx <= 0f || heightPx <= 0f) return null
    val viewport = computeChinaMapViewport(bounds, widthPx, heightPx, paddingPx)
    val geo = unprojectChinaPoint(tapX, tapY, bounds, viewport)
    return polygons.firstOrNull { poly ->
        ringContainsPoint(poly.outer, geo.lat, geo.lng) &&
            poly.holes.none { hole -> ringContainsPoint(hole, geo.lat, geo.lng) }
    }?.province
}

private fun ringContainsPoint(ring: List<Wgs84Point>, lat: Double, lng: Double): Boolean {
    if (ring.size < 3) return false
    var inside = false
    var j = ring.lastIndex
    for (i in ring.indices) {
        val pi = ring[i]
        val pj = ring[j]
        val intersects = ((pi.lat > lat) != (pj.lat > lat)) &&
            (lng < (pj.lng - pi.lng) * (lat - pi.lat) / ((pj.lat - pi.lat).takeIf { it != 0.0 } ?: 1e-12) + pi.lng)
        if (intersects) inside = !inside
        j = i
    }
    return inside
}

/**
 * 纯本地离线「34 省点亮中国版图」Canvas，复用于主界面版图卡片与离屏足迹长图海报。
 */
@Composable
fun ChinaProvinceMapCanvas(
    polygons: List<ProvincePolygon>,
    litProvinceAdcodes: Set<String>,
    selectedProvinceAdcode: String? = null,
    interactive: Boolean = true,
    onProvinceTap: ((String?) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    val bounds = remember(polygons) { computeChinaMapBounds(polygons) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    val latestLit by rememberUpdatedState(litProvinceAdcodes)
    val latestOnTap by rememberUpdatedState(onProvinceTap)

    val litFill = colors.primary
    val litSelectedFill = colors.primary
    val unlitFill = colors.dividerLine.copy(alpha = 0.22f)
    val unlitStroke = colors.dividerLine.copy(alpha = 0.85f)
    val litStroke = colors.onPrimary.copy(alpha = 0.85f)
    val selectedStroke = colors.onSurfaceContainer

    val tapModifier = if (interactive && onProvinceTap != null) {
        Modifier.pointerInput(polygons, bounds, canvasSize) {
            detectTapGestures { offset ->
                val hit = hitTestChinaProvince(
                    tapX = offset.x,
                    tapY = offset.y,
                    polygons = polygons,
                    bounds = bounds,
                    widthPx = canvasSize.width.toFloat(),
                    heightPx = canvasSize.height.toFloat(),
                )
                if (hit != null && hit.adcode in latestLit) {
                    latestOnTap?.invoke(hit.adcode)
                } else {
                    latestOnTap?.invoke(null)
                }
            }
        }
    } else {
        Modifier
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1.32f)
            .onSizeChanged { canvasSize = it }
            .then(tapModifier),
    ) {
        if (polygons.isEmpty() || size.width <= 0f || size.height <= 0f) return@Canvas
        val paddingPx = 8.dp.toPx()
        val viewport = computeChinaMapViewport(
            bounds = bounds,
            widthPx = size.width,
            heightPx = size.height,
            paddingPx = paddingPx,
        )
        val unlitStrokeStyle = Stroke(
            width = 0.8.dp.toPx(),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        )
        val litStrokeStyle = Stroke(
            width = 1.1.dp.toPx(),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        )
        val selectedStrokeStyle = Stroke(
            width = 1.8.dp.toPx(),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        )

        fun buildPolygonPath(poly: ProvincePolygon): Path = Path().apply {
            fillType = PathFillType.EvenOdd
            appendRing(poly.outer, bounds, viewport)
            poly.holes.forEach { hole -> appendRing(hole, bounds, viewport) }
        }

        // 先绘未点亮省份，再绘已点亮省份，最后绘选中省份以保证边界层次清晰。
        polygons.forEach { poly ->
            if (poly.province.adcode !in litProvinceAdcodes) {
                val path = buildPolygonPath(poly)
                drawPath(path = path, color = unlitFill, style = Fill)
                drawPath(path = path, color = unlitStroke, style = unlitStrokeStyle)
            }
        }
        polygons.forEach { poly ->
            val code = poly.province.adcode
            if (code in litProvinceAdcodes && code != selectedProvinceAdcode) {
                val path = buildPolygonPath(poly)
                drawPath(path = path, color = litFill.copy(alpha = 0.82f), style = Fill)
                drawPath(path = path, color = litStroke, style = litStrokeStyle)
            }
        }
        if (selectedProvinceAdcode != null) {
            polygons.forEach { poly ->
                if (poly.province.adcode == selectedProvinceAdcode) {
                    val path = buildPolygonPath(poly)
                    drawPath(path = path, color = litSelectedFill, style = Fill)
                    drawPath(path = path, color = selectedStroke, style = selectedStrokeStyle)
                }
            }
        }
    }
}

private fun Path.appendRing(
    ring: List<Wgs84Point>,
    bounds: ChinaMapBounds,
    viewport: ChinaMapViewport,
) {
    if (ring.size < 3) return
    val (sx, sy) = projectChinaPoint(ring.first(), bounds, viewport)
    moveTo(sx, sy)
    for (index in 1 until ring.size) {
        val (x, y) = projectChinaPoint(ring[index], bounds, viewport)
        lineTo(x, y)
    }
    close()
}

/**
 * 嵌入 [LocalFootprintsTab] 顶部进度卡下方的离线「34 省点亮中国版图」卡片（纯 Miuix 0.9.4）。
 */
@Composable
fun ChinaFootprintMapCard(
    polygons: List<ProvincePolygon>,
    litProvinceAdcodes: Set<String>,
    selectedProvinceAdcode: String?,
    provinceCheckinCounts: Map<String, Int>,
    stats: LocalFootprintStatsSummary,
    regions: List<ChinaRegionSeed>,
    checkins: List<LocalFootprintCheckinItem>,
    onSelectProvince: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    val coveragePercent = remember(litProvinceAdcodes.size, stats.totalProvinces) {
        if (stats.totalProvinces <= 0) 0
        else ((litProvinceAdcodes.size * 100.0) / stats.totalProvinces).roundToInt().coerceIn(0, 100)
    }
    val provinceNameByCode = remember(regions, polygons) {
        buildMap {
            polygons.forEach { put(it.province.adcode, it.province.name) }
            regions.filter { it.level == "province" }.forEach { put(it.adcode, it.name) }
        }
    }
    val selectedProvinceName = selectedProvinceAdcode?.let { provinceNameByCode[it] ?: it }
    val selectedProvinceCheckins = remember(selectedProvinceAdcode, checkins) {
        if (selectedProvinceAdcode == null) {
            emptyList()
        } else {
            checkins.filter { LocalFootprintsViewModel.resolveProvinceAdcode(it.record) == selectedProvinceAdcode }
        }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
        insideMargin = PaddingValues(16.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "34 省点亮中国版图",
                        style = MiuixTheme.textStyles.title4,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurfaceContainer,
                    )
                    Text(
                        text = "纯本地离线渲染 · 覆盖率 $coveragePercent%",
                        style = MiuixTheme.textStyles.footnote2,
                        color = colors.onSurfaceVariantSummary,
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MapLegendDot(color = colors.primary, label = "已点亮")
                    MapLegendDot(color = colors.dividerLine.copy(alpha = 0.6f), label = "未点亮")
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .squircleBackground(
                        color = colors.background.copy(alpha = 0.7f),
                        cornerRadius = 14.dp,
                    )
                    .padding(horizontal = 6.dp, vertical = 8.dp),
            ) {
                ChinaProvinceMapCanvas(
                    polygons = polygons,
                    litProvinceAdcodes = litProvinceAdcodes,
                    selectedProvinceAdcode = selectedProvinceAdcode,
                    interactive = true,
                    onProvinceTap = onSelectProvince,
                )
            }

            if (selectedProvinceAdcode != null && selectedProvinceName != null) {
                val count = provinceCheckinCounts[selectedProvinceAdcode] ?: selectedProvinceCheckins.size
                val previewTitles = selectedProvinceCheckins.take(2).joinToString("、") { it.title }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .squircleBackground(
                            color = colors.primaryContainer.copy(alpha = 0.5f),
                            cornerRadius = 12.dp,
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "$selectedProvinceName · $count 条打卡",
                            style = MiuixTheme.textStyles.body2,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurfaceContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (previewTitles.isNotEmpty()) {
                            Text(
                                text = "最近：$previewTitles",
                                style = MiuixTheme.textStyles.footnote2,
                                color = colors.onSurfaceVariantSummary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Surface(
                        onClick = { onSelectProvince(null) },
                        shape = CircleShape,
                        color = colors.surfaceContainer,
                        contentColor = colors.onSurfaceContainer,
                    ) {
                        Text(
                            text = "全部省份",
                            style = MiuixTheme.textStyles.footnote2,
                            color = colors.onSurfaceContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
            } else {
                Text(
                    text = if (litProvinceAdcodes.isNotEmpty()) {
                        "点击地图中已点亮的省份，可筛选查看该省打卡概览"
                    } else {
                        "新增省/市/区县、经纬度或景区打卡后，对应省份将自动点亮"
                    },
                    style = MiuixTheme.textStyles.footnote2,
                    color = colors.onSurfaceVariantSummary,
                )
            }
        }
    }
}

@Composable
private fun MapLegendDot(
    color: Color,
    label: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color = color, shape = CircleShape),
        )
        Text(
            text = label,
            style = MiuixTheme.textStyles.footnote2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
    }
}

/** 纯图文年度/累计足迹长图海报精选打卡条目。 */
data class LocalFootprintPosterCheckinRow(
    val title: String,
    val regionText: String,
    val dateLabel: String,
    val categoryLabel: String,
)

/** 纯图文年度/累计足迹长图海报渲染数据（无二维码、无 PDF）。 */
data class LocalFootprintPosterData(
    val title: String,
    val subtitle: String,
    val yearLabel: String,
    val generatedDateLabel: String,
    val coveragePercent: Int,
    val stats: LocalFootprintStatsSummary,
    val litProvinceAdcodes: Set<String>,
    val litProvinceNames: List<String>,
    val featuredCheckins: List<LocalFootprintPosterCheckinRow>,
    val footerText: String = FOOTPRINT_POSTER_FOOTER,
)

/**
 * 基于本地 `footprint_checkins` 实时状态拼装纯图文年度/累计足迹长图海报数据。
 */
fun buildLocalFootprintPosterData(
    state: LocalFootprintsUiState,
    nowMillis: Long = System.currentTimeMillis(),
): LocalFootprintPosterData {
    val calendar = Calendar.getInstance(Locale.CHINA).apply { timeInMillis = nowMillis }
    val year = calendar.get(Calendar.YEAR)
    val dateFormatter = SimpleDateFormat("yyyy.MM.dd", Locale.CHINA)
    val generatedDate = dateFormatter.format(Date(nowMillis))

    val provinceNamesByCode = buildMap {
        state.provincePolygons.forEach { put(it.province.adcode, it.province.name) }
        state.regions.filter { it.level == "province" }.forEach { put(it.adcode, it.name) }
    }
    val litNames = state.litProvinceAdcodes
        .sorted()
        .map { code -> provinceNamesByCode[code] ?: code }

    val totalProvinces = state.stats.totalProvinces.coerceAtLeast(1)
    val coveragePercent = ((state.litProvinceAdcodes.size * 100.0) / totalProvinces)
        .roundToInt()
        .coerceIn(0, 100)

    val featured = state.checkins
        .take(POSTER_FEATURED_CHECKIN_LIMIT)
        .map { item ->
            LocalFootprintPosterCheckinRow(
                title = item.title,
                regionText = item.regionText,
                dateLabel = dateFormatter.format(Date(item.checkedAt)),
                categoryLabel = item.category.label,
            )
        }

    return LocalFootprintPosterData(
        title = "$year 中国足迹长图",
        subtitle = "已点亮 ${state.stats.provinceCount} / ${state.stats.totalProvinces} 省 · 累计 ${state.stats.totalCheckins} 条本地打卡",
        yearLabel = "${year} 年度 · 累计足迹",
        generatedDateLabel = generatedDate,
        coveragePercent = coveragePercent,
        stats = state.stats,
        litProvinceAdcodes = state.litProvinceAdcodes,
        litProvinceNames = litNames,
        featuredCheckins = featured,
        footerText = FOOTPRINT_POSTER_FOOTER,
    )
}

fun buildLocalFootprintPosterShareText(data: LocalFootprintPosterData): String = buildString {
    appendLine(data.title)
    appendLine(data.subtitle)
    appendLine(
        "省级 ${data.stats.provinceCount}/${data.stats.totalProvinces} · " +
            "城市 ${data.stats.cityCount} · 区县 ${data.stats.districtCount} · " +
            "景区 ${data.stats.scenicCount} · 轨道 ${data.stats.railCount} · 国道 ${data.stats.highwayCount}",
    )
    if (data.litProvinceNames.isNotEmpty()) {
        appendLine("已点亮省份：${data.litProvinceNames.joinToString("、")}")
    }
    append(data.footerText)
}

fun localFootprintPosterFileName(timestampMillis: Long): String {
    val safeTs = timestampMillis.coerceAtLeast(0L)
    return "footprint_poster_$safeTs.png"
}

/**
 * 纯图文年度/累计足迹长图海报 Composable（纯 Miuix 0.9.4，无二维码、无 PDF）。
 */
@Composable
fun LocalFootprintLongPoster(
    data: LocalFootprintPosterData,
    polygons: List<ProvincePolygon>,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    Card(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 24.dp,
        insideMargin = PaddingValues(20.dp),
        colors = CardDefaults.defaultColors(
            color = colors.surfaceContainer,
            contentColor = colors.onSurfaceContainer,
        ),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // 1. 顶部标题区
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = data.yearLabel,
                    style = MiuixTheme.textStyles.footnote1,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.primary,
                )
                Text(
                    text = data.title,
                    style = MiuixTheme.textStyles.title3,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurfaceContainer,
                )
                Text(
                    text = "${data.subtitle} · 版图覆盖 ${data.coveragePercent}%",
                    style = MiuixTheme.textStyles.footnote1,
                    color = colors.onSurfaceVariantSummary,
                )
            }

            // 2. 34 省点亮缩略版图
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .squircleBackground(
                        color = colors.background,
                        cornerRadius = 16.dp,
                    )
                    .padding(horizontal = 8.dp, vertical = 10.dp),
            ) {
                ChinaProvinceMapCanvas(
                    polygons = polygons,
                    litProvinceAdcodes = data.litProvinceAdcodes,
                    selectedProvinceAdcode = null,
                    interactive = false,
                )
            }

            // 3. 六维足迹数据概览
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PosterMetricBox(
                        label = "省级",
                        value = "${data.stats.provinceCount}/${data.stats.totalProvinces}",
                        modifier = Modifier.weight(1f),
                    )
                    PosterMetricBox(
                        label = "城市",
                        value = "${data.stats.cityCount}",
                        modifier = Modifier.weight(1f),
                    )
                    PosterMetricBox(
                        label = "区县",
                        value = "${data.stats.districtCount}",
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PosterMetricBox(
                        label = "景区",
                        value = "${data.stats.scenicCount}",
                        modifier = Modifier.weight(1f),
                    )
                    PosterMetricBox(
                        label = "轨道",
                        value = "${data.stats.railCount}",
                        modifier = Modifier.weight(1f),
                    )
                    PosterMetricBox(
                        label = "国道",
                        value = "${data.stats.highwayCount}",
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // 4. 已点亮省份清单
            if (data.litProvinceNames.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "已点亮省份（${data.litProvinceNames.size}）",
                        style = MiuixTheme.textStyles.footnote1,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurfaceContainer,
                    )
                    Text(
                        text = data.litProvinceNames.joinToString(" · "),
                        style = MiuixTheme.textStyles.footnote2,
                        color = colors.onSurfaceVariantSummary,
                    )
                }
            }

            // 5. 精选打卡列表
            if (data.featuredCheckins.isNotEmpty()) {
                HorizontalDivider(color = colors.dividerLine.copy(alpha = 0.6f))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "精选足迹打卡",
                        style = MiuixTheme.textStyles.footnote1,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurfaceContainer,
                    )
                    data.featuredCheckins.forEach { row ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .squircleBackground(
                                    color = colors.background.copy(alpha = 0.7f),
                                    cornerRadius = 12.dp,
                                )
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = row.title,
                                    style = MiuixTheme.textStyles.body2,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.onSurfaceContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${row.categoryLabel} · ${row.regionText}",
                                    style = MiuixTheme.textStyles.footnote2,
                                    color = colors.onSurfaceVariantSummary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(Modifier.size(8.dp))
                            Text(
                                text = row.dateLabel,
                                style = MiuixTheme.textStyles.footnote2,
                                color = colors.onSurfaceVariantSummary,
                            )
                        }
                    }
                }
            }

            // 6. 底部纯图文落款（无二维码、无 PDF）
            HorizontalDivider(color = colors.dividerLine.copy(alpha = 0.6f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = data.footerText,
                    style = MiuixTheme.textStyles.footnote1,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurfaceContainer,
                )
                Text(
                    text = data.generatedDateLabel,
                    style = MiuixTheme.textStyles.footnote2,
                    color = colors.onSurfaceVariantSummary,
                )
            }
        }
    }
}

@Composable
private fun PosterMetricBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    Column(
        modifier = modifier
            .squircleBackground(
                color = colors.background.copy(alpha = 0.85f),
                cornerRadius = 12.dp,
            )
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label,
            style = MiuixTheme.textStyles.footnote2,
            color = colors.onSurfaceVariantSummary,
        )
        Text(
            text = value,
            style = MiuixTheme.textStyles.title4,
            fontWeight = FontWeight.Bold,
            color = colors.onSurfaceContainer,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * 离屏导出 PNG 至 `cacheDir/share_cards/` 并调起系统分享；严格 `try/finally` 回收 [Bitmap]。
 */
internal suspend fun shareLocalFootprintPosterBitmap(
    context: Context,
    data: LocalFootprintPosterData,
    timestampMillis: Long = System.currentTimeMillis(),
    captureBitmap: suspend () -> Bitmap,
    ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
): LocalShareResolution {
    var exportedUri: Uri? = null
    val fileName = localFootprintPosterFileName(timestampMillis)
    val shareText = buildLocalFootprintPosterShareText(data)
    val resolution = resolveLocalSharePlan(
        subject = data.title,
        text = shareText,
        chooserTitle = FOOTPRINT_POSTER_CHOOSER_TITLE,
    ) {
        val bitmap = captureBitmap()
        try {
            val uri = LocalShareCardExporter.exportToFileProviderUri(
                context = context,
                bitmap = bitmap,
                fileName = fileName,
                ioDispatcher = ioDispatcher,
            )
            exportedUri = uri
            uri.toString()
        } finally {
            if (!bitmap.isRecycled) {
                bitmap.recycle()
            }
        }
    }

    val finalResolution = if (resolution.fallbackMessage != null) {
        resolution.copy(fallbackMessage = FOOTPRINT_POSTER_FALLBACK_NOTICE)
    } else {
        resolution
    }
    finalResolution.fallbackMessage?.let { showPosterToast(context, it) }

    val chooser = LocalShareCardExporter.buildShareChooserIntent(
        context = context,
        spec = finalResolution.intentSpec,
        streamUri = exportedUri.takeIf { finalResolution.intentSpec.mode == LocalShareMode.IMAGE_PNG },
    )
    val launched = runCatching { context.startActivity(chooser) }.isSuccess
    if (!launched && finalResolution.intentSpec.mode == LocalShareMode.IMAGE_PNG) {
        val fallbackSpec = buildLocalTextFallbackIntentSpec(
            subject = data.title,
            text = shareText,
            chooserTitle = FOOTPRINT_POSTER_CHOOSER_TITLE,
        )
        val fallbackChooser = LocalShareCardExporter.buildShareChooserIntent(
            context = context,
            spec = fallbackSpec,
            streamUri = null,
        )
        showPosterToast(context, FOOTPRINT_POSTER_FALLBACK_NOTICE)
        runCatching { context.startActivity(fallbackChooser) }
        return LocalShareResolution(
            intentSpec = fallbackSpec,
            fallbackMessage = FOOTPRINT_POSTER_FALLBACK_NOTICE,
        )
    }
    return finalResolution
}

/**
 * 封装中国足迹长图海报的离屏渲染、防重复点击与系统分享调起。
 */
@Stable
class LocalFootprintPosterLauncher internal constructor(
    private val context: Context,
    private val hostView: View,
    private val composition: CompositionContext,
    private val scope: CoroutineScope,
    private val renderWidthPx: Int,
    private val colorsProvider: () -> Colors,
    private val textStylesProvider: () -> TextStyles,
    private val onMessageProvider: () -> (String) -> Unit,
) {
    var isExporting by mutableStateOf(false)
        private set

    fun sharePoster(state: LocalFootprintsUiState) {
        if (isExporting) {
            onMessageProvider()(FOOTPRINT_POSTER_BUSY_NOTICE)
            return
        }
        val posterData = buildLocalFootprintPosterData(state)
        val polygons = state.provincePolygons
        val colors = colorsProvider()
        val textStyles = textStylesProvider()
        isExporting = true
        scope.launch {
            try {
                val resolution = shareLocalFootprintPosterBitmap(
                    context = context,
                    data = posterData,
                    captureBitmap = {
                        withContext(Dispatchers.Main.immediate) {
                            val host = resolvePosterHostViewGroup(hostView, context)
                                ?: throw IllegalStateException("找不到离屏渲染宿主视图")
                            LocalShareCardExporter.renderOffscreenBitmap(
                                host = host,
                                composition = composition,
                                widthPx = renderWidthPx,
                            ) {
                                MiuixTheme(colors = colors, textStyles = textStyles) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(colors.background)
                                            .padding(18.dp),
                                    ) {
                                        LocalFootprintLongPoster(
                                            data = posterData,
                                            polygons = polygons,
                                        )
                                    }
                                }
                            }
                        }
                    },
                )
                resolution.fallbackMessage?.let { onMessageProvider()(it) }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                onMessageProvider()(FOOTPRINT_POSTER_FAILED_NOTICE)
            } finally {
                isExporting = false
            }
        }
    }
}

@Composable
fun rememberLocalFootprintPosterLauncher(
    onMessage: (String) -> Unit,
): LocalFootprintPosterLauncher {
    val context = LocalContext.current
    val hostView = LocalView.current
    val density = LocalDensity.current
    val composition = rememberCompositionContext()
    val scope = rememberCoroutineScope()
    val currentColors by rememberUpdatedState(MiuixTheme.colorScheme)
    val currentTextStyles by rememberUpdatedState(MiuixTheme.textStyles)
    val currentOnMessage by rememberUpdatedState(onMessage)
    val renderWidthPx = remember(density) {
        with(density) { POSTER_RENDER_WIDTH_DP.dp.toPx() }
            .roundToInt()
            .coerceAtLeast(POSTER_MIN_WIDTH_PX)
    }

    return remember(context, hostView, composition, scope, renderWidthPx) {
        LocalFootprintPosterLauncher(
            context = context,
            hostView = hostView,
            composition = composition,
            scope = scope,
            renderWidthPx = renderWidthPx,
            colorsProvider = { currentColors },
            textStylesProvider = { currentTextStyles },
            onMessageProvider = { currentOnMessage },
        )
    }
}

private fun resolvePosterHostViewGroup(view: View, context: Context): ViewGroup? {
    (view.rootView as? ViewGroup)?.let { return it }
    return context.findPosterActivity()?.window?.decorView as? ViewGroup
}

private tailrec fun Context.findPosterActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findPosterActivity()
    else -> null
}

private fun showPosterToast(context: Context, message: String) {
    runCatching { Toast.makeText(context, message, Toast.LENGTH_SHORT).show() }
}
