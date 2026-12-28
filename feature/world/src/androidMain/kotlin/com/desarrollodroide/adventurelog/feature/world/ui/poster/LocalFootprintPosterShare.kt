package com.desarrollodroide.adventurelog.feature.world.ui.poster

import android.content.Context
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.util.Log
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.adventurelog.china.ui.share.LocalShareCardExporter
import com.adventurelog.china.ui.share.SHARE_CARD_BRAND_FOOTER
import com.adventurelog.china.ui.share.ShareCardLayout
import com.adventurelog.china.ui.share.truncateShareText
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal const val FOOTPRINT_POSTER_FOOTER: String = SHARE_CARD_BRAND_FOOTER
internal const val FOOTPRINT_POSTER_CHOOSER_TITLE: String = "分享中国足迹长图"
internal const val FOOTPRINT_POSTER_BUSY_NOTICE: String = "正在生成足迹长图，请稍候…"
internal const val FOOTPRINT_POSTER_FAILED_NOTICE: String = "暂时无法生成足迹长图，请稍后重试"

private const val CHINA_CENTER_LAT_RAD = 35.0 * Math.PI / 180.0
private val CHINA_COS_LAT = cos(CHINA_CENTER_LAT_RAD)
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

private val foregroundAdcodes = setOf("110000", "120000", "310000", "500000", "810000", "820000")

internal fun provinceDrawOrder(
    polygons: List<ProvincePolygon>,
    litAdcodes: Set<String>,
): List<ProvincePolygon> = polygons.sortedBy { polygon ->
    when (polygon.province.adcode) {
        in foregroundAdcodes -> 2
        in litAdcodes -> 1
        else -> 0
    }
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
 * 主界面交互版图。与分享长图共用投影、边界和省份绘制顺序。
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
    val drawOrder = remember(polygons, litProvinceAdcodes) {
        provinceDrawOrder(polygons, litProvinceAdcodes)
    }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    val latestLit by rememberUpdatedState(litProvinceAdcodes)
    val latestOnTap by rememberUpdatedState(onProvinceTap)

    // 先与底色合成，避免下层河北的点亮色透过未点亮的京津区域。
    val litFill = colors.primary.copy(alpha = 0.82f).compositeOver(colors.background)
    val litSelectedFill = colors.primary
    val unlitFill = colors.dividerLine.copy(alpha = 0.22f).compositeOver(colors.background)
    val unlitStroke = colors.dividerLine.copy(alpha = 0.85f)
    val litStroke = colors.onPrimary.copy(alpha = 0.85f)
    val selectedStroke = colors.onSurfaceContainer

    val tapModifier = if (interactive && onProvinceTap != null) {
        Modifier.pointerInput(drawOrder, bounds, canvasSize) {
            detectTapGestures { offset ->
                val hit = hitTestChinaProvince(
                    tapX = offset.x,
                    tapY = offset.y,
                    polygons = drawOrder.asReversed(),
                    bounds = bounds,
                    paddingPx = 8.dp.toPx(),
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

        // 选中仅改变样式，不能把河北等省份移到直辖市上方。
        drawOrder.forEach { poly ->
            val code = poly.province.adcode
            val path = buildPolygonPath(poly)
            when {
                code == selectedProvinceAdcode -> {
                    drawPath(path, litSelectedFill, style = Fill)
                    drawPath(path, selectedStroke, style = selectedStrokeStyle)
                }
                code in litProvinceAdcodes -> {
                    drawPath(path, litFill, style = Fill)
                    drawPath(path, litStroke, style = litStrokeStyle)
                }
                else -> {
                    drawPath(path, unlitFill, style = Fill)
                    drawPath(path, unlitStroke, style = unlitStrokeStyle)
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

/** 纯图文年度/累计足迹长图海报渲染数据。 */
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
                title = truncateShareText(item.title, 44),
                regionText = truncateShareText(item.regionText, 32),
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

internal fun LocalFootprintStatsSummary.posterMetrics() = listOf(
    "省级" to "$provinceCount/$totalProvinces",
    "城市" to cityCount.toString(),
    "区县" to districtCount.toString(),
    "景区" to scenicCount.toString(),
    "轨道" to railCount.toString(),
    "国道" to highwayCount.toString(),
)

private fun AndroidCanvas.drawProvinceMap(
    polygons: List<ProvincePolygon>,
    lit: Set<String>,
    width: Float,
    height: Float,
) {
    val bounds = computeChinaMapBounds(polygons)
    val viewport = computeChinaMapViewport(bounds, width, height, paddingPx = 26f)
    val path = AndroidPath().apply { fillType = AndroidPath.FillType.EVEN_ODD }
    val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeWidth = 1.6f
    }

    fun addRing(ring: List<Wgs84Point>) {
        if (ring.size < 3) return
        ring.forEachIndexed { index, point ->
            val (x, y) = projectChinaPoint(point, bounds, viewport)
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
    }

    for (polygon in provinceDrawOrder(polygons, lit)) {
        path.rewind()
        addRing(polygon.outer)
        polygon.holes.forEach(::addRing)
        // 不透明填色保证未点亮的京津不会透出下层河北的点亮色。
        val active = polygon.province.adcode in lit
        fill.color = if (active) 0xFF287BEB.toInt() else 0xFFD7E4F3.toInt()
        border.color = if (active) 0xFFFFFFFF.toInt() else 0xFF9EB7D4.toInt()
        drawPath(path, fill)
        drawPath(path, border)
    }
}

private fun ShareCardLayout.footprintPoster(
    data: LocalFootprintPosterData,
    polygons: List<ProvincePolygon>,
) {
    heading("累计足迹 · ${data.generatedDateLabel}", data.title)
    paragraph(data.subtitle)
    metrics(data.stats.posterMetrics())
    if (polygons.isNotEmpty()) {
        section("34 省点亮中国版图 · ${data.coveragePercent}%")
        panel(height = 684) { width, height ->
            drawProvinceMap(polygons, data.litProvinceAdcodes, width, height)
        }
    }
    if (data.litProvinceNames.isNotEmpty()) {
        section("已点亮省份")
        badges(data.litProvinceNames)
    }
    if (data.featuredCheckins.isNotEmpty()) {
        section("精选打卡")
        data.featuredCheckins.forEachIndexed { index, row ->
            val details = listOf(row.dateLabel, row.categoryLabel, row.regionText)
                .filter { it.isNotBlank() }.joinToString(" · ")
            entry(index + 1, row.title, details)
        }
    }
}

@Stable
class LocalFootprintPosterLauncher internal constructor(
    private val context: Context,
    private val scope: CoroutineScope,
    private val onMessage: (String) -> Unit,
) {
    var isExporting by mutableStateOf(false)
        private set

    fun sharePoster(state: LocalFootprintsUiState) {
        if (isExporting) {
            onMessage(FOOTPRINT_POSTER_BUSY_NOTICE)
            return
        }
        isExporting = true
        scope.launch {
            try {
                val now = System.currentTimeMillis()
                val data = withContext(Dispatchers.Default) { buildLocalFootprintPosterData(state, now) }
                val resolution = LocalShareCardExporter.shareCanvasCard(
                    context = context,
                    subject = data.title,
                    shareText = buildLocalFootprintPosterShareText(data),
                    chooserTitle = FOOTPRINT_POSTER_CHOOSER_TITLE,
                    fileName = localFootprintPosterFileName(now),
                ) { footprintPoster(data, state.provincePolygons) }
                resolution.fallbackMessage?.let(onMessage)
            } catch (ce: CancellationException) {
                throw ce
            } catch (failure: Exception) {
                Log.w("LocalShare", "准备足迹长图失败", failure)
                onMessage(FOOTPRINT_POSTER_FAILED_NOTICE)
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
    val scope = rememberCoroutineScope()
    val currentOnMessage by rememberUpdatedState(onMessage)
    return remember(context, scope) {
        LocalFootprintPosterLauncher(context, scope) { currentOnMessage(it) }
    }
}
