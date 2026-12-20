// F4 行程预算总览与超支预警卡
// 无状态纯展示组件：不依赖 ViewModel / Repository / Navigation / 网络 / 协程。
// 依赖：Miuix 0.9.4（top.yukonga.miuix.kmp.*）+ com.adventurelog.china.contract 数据类。

package com.adventurelog.china.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.adventurelog.china.contract.BudgetCategorySlice
import com.adventurelog.china.contract.TripBudgetSummaryUiModel
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.ProgressIndicatorDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.basic.ArrowRight
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import kotlin.math.roundToInt

/** 卡片圆角。 */
private val BudgetCardCornerRadius = 20.dp

/** 卡片左右内边距。 */
private val BudgetCardPadding = 18.dp

/** 金额列竖向分隔线两侧的水平留白，避免竖线紧贴文字与金额。 */
private val BudgetDividerSpacing = 11.dp

/** 预算进度条高度。 */
private val BudgetProgressHeight = 6.dp

/** 分类占比条高度。 */
private val ShareBarHeight = 6.dp

/** 分类占比条分段间隙。 */
private val ShareBarGap = 2.dp

/** 图例色点尺寸。 */
private val LegendDotSize = 8.dp

/** 图例最多展示的分类数量。 */
private const val MaxLegendItems = 4

/** 进入「接近预算」提醒的阈值（80%）。 */
private const val WarningThreshold = 0.8f

/** 暖橙提醒色（浅色模式）。 */
private val WarningOrangeLight = Color(0xFFFF8A1F)

/** 暖橙提醒色（深色模式）。 */
private val WarningOrangeDark = Color(0xFFFFB057)

/** 等宽数字。 */
private const val TabularFigures = "tnum"

/** 预算使用状态。 */
private enum class BudgetState { Normal, Warning, Over }

/**
 * F4 行程预算总览与超支预警卡。
 *
 * @param model 卡片数据（来自 [TripBudgetSummaryUiModel]，金额单位为「分」）。
 * @param onClick 整卡点击回调（进入预算明细）。
 * @param modifier 外部传入的修饰符。
 */
@Composable
fun TripBudgetSummaryCard(
    model: TripBudgetSummaryUiModel,
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colorScheme = MiuixTheme.colorScheme
    val isDark = colorScheme.surfaceContainer.luminance() < 0.5f

    val budget = model.totalBudgetCents
    val spent = model.totalSpentCents
    val remaining = budget - spent
    val overspent = remaining < 0L
    val ratio = if (budget > 0L) spent.toFloat() / budget.toFloat() else 0f
    val state = when {
        overspent || ratio > 1f -> BudgetState.Over
        ratio >= WarningThreshold -> BudgetState.Warning
        else -> BudgetState.Normal
    }
    val stateColor = when (state) {
        BudgetState.Over -> colorScheme.error
        BudgetState.Warning -> if (isDark) WarningOrangeDark else WarningOrangeLight
        BudgetState.Normal -> colorScheme.primary
    }
    val stateLabel = when (state) {
        BudgetState.Over -> "已超支"
        BudgetState.Warning -> "接近预算"
        BudgetState.Normal -> "预算正常"
    }

    val slices = model.slices.filter { it.spentCents > 0L }
    val slicesTotal = slices.sumOf { it.spentCents }

    Card(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = BudgetCardCornerRadius,
        insideMargin = PaddingValues(0.dp),
        pressFeedbackType = PressFeedbackType.Sink,
        onClick = onClick,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = BudgetCardPadding,
                    end = BudgetCardPadding,
                    top = 16.dp,
                    bottom = 16.dp,
                ),
        ) {
            // ── 顶部：标题 + 状态徽章 + 进入箭头 ──
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "行程预算",
                    style = MiuixTheme.textStyles.title4,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
                Spacer(modifier = Modifier.width(8.dp))
                StateBadge(text = stateLabel, color = stateColor, isDark = isDark)
                Spacer(modifier = Modifier.weight(1f))
                Icon(
                    imageVector = MiuixIcons.Basic.ArrowRight,
                    contentDescription = null,
                    tint = colorScheme.onSurfaceVariantActions,
                    modifier = Modifier.size(12.dp),
                )
            }

            // ── 中部：总预算 / 已花费 / 剩余（超支时文案切换为「已超支 ¥xxx」） ──
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AmountCell(
                    label = "总预算",
                    value = formatCents(budget),
                    valueColor = colorScheme.onSurfaceContainer,
                    modifier = Modifier.weight(1f),
                )
                VerticalHairline()
                AmountCell(
                    label = "已花费",
                    value = formatCents(spent),
                    valueColor = colorScheme.onSurfaceContainer,
                    modifier = Modifier.weight(1f),
                )
                VerticalHairline()
                AmountCell(
                    label = if (overspent) "已超支" else "剩余",
                    value = formatCents(if (overspent) -remaining else remaining),
                    valueColor = if (overspent) colorScheme.error else colorScheme.onSurfaceContainer,
                    modifier = Modifier.weight(1f),
                )
            }

            // ── 预算进度条：正常强调蓝 / 80%–100% 暖橙 / 超支警示红 ──
            Spacer(modifier = Modifier.height(14.dp))
            if (budget > 0L) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "预算使用进度",
                        style = MiuixTheme.textStyles.footnote2,
                        color = colorScheme.onSurfaceContainerVariant,
                        maxLines = 1,
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = "已用 ${(ratio * 100f).roundToInt()}%",
                        style = MiuixTheme.textStyles.footnote1.tabular(),
                        fontWeight = FontWeight.Medium,
                        color = stateColor,
                        maxLines = 1,
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    progress = ratio.coerceIn(0f, 1f),
                    colors = ProgressIndicatorDefaults.progressIndicatorColors(
                        foregroundColor = stateColor,
                        backgroundColor = colorScheme.secondaryContainer,
                    ),
                    height = BudgetProgressHeight,
                )
            } else {
                Text(
                    text = "未设置预算，仅记录花费",
                    style = MiuixTheme.textStyles.footnote1,
                    color = colorScheme.onSurfaceContainerVariant,
                    maxLines = 1,
                )
            }

            // ── 下半区：分类占比条 + 最多 4 项图例 ──
            if (slices.isNotEmpty() && slicesTotal > 0L) {
                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = colorScheme.dividerLine)
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "支出构成",
                        style = MiuixTheme.textStyles.footnote2,
                        color = colorScheme.onSurfaceContainerVariant,
                        maxLines = 1,
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = if (slices.size > MaxLegendItems) {
                            "共 ${slices.size} 类 · 图例展示占比前 $MaxLegendItems 类"
                        } else {
                            "共 ${slices.size} 类"
                        },
                        style = MiuixTheme.textStyles.footnote2,
                        color = colorScheme.onSurfaceContainerVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                CategoryShareBar(slices = slices, total = slicesTotal)
                Spacer(modifier = Modifier.height(10.dp))
                CategoryLegend(slices = slices, total = slicesTotal)
            }
        }
    }
}

/** 状态徽章：圆点 + 文案，随预算状态切换语义色。 */
@Composable
private fun StateBadge(text: String, color: Color, isDark: Boolean) {
    Row(
        modifier = Modifier
            .squircleBackground(
                color = color.copy(alpha = if (isDark) 0.24f else 0.12f),
                cornerRadius = 10.dp,
            )
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .squircleBackground(color = color, cornerRadius = 3.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = text,
            style = MiuixTheme.textStyles.footnote1,
            fontWeight = FontWeight.Medium,
            color = color,
            maxLines = 1,
        )
    }
}

/** 金额单元：上标签 + 下等宽金额。 */
@Composable
private fun AmountCell(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MiuixTheme.textStyles.footnote2,
            color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
            maxLines = 1,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MiuixTheme.textStyles.body1.tabular(),
            fontWeight = FontWeight.SemiBold,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** 金额列之间的 1dp 竖向细分隔线，左右各留 [BudgetDividerSpacing] 水平间距。 */
@Composable
private fun VerticalHairline() {
    Box(
        modifier = Modifier
            .padding(horizontal = BudgetDividerSpacing)
            .width(1.dp)
            .height(30.dp)
            .background(MiuixTheme.colorScheme.dividerLine),
    )
}

/** 紧凑分段彩色占比条：按各分类已花费占比分段，段间留 2dp 间隙。 */
@Composable
private fun CategoryShareBar(slices: List<BudgetCategorySlice>, total: Long) {
    val trackColor = MiuixTheme.colorScheme.secondaryContainer
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(ShareBarHeight),
    ) {
        val fullRadius = size.height / 2f
        drawRoundRect(
            color = trackColor,
            size = size,
            cornerRadius = CornerRadius(fullRadius),
        )
        val gap = ShareBarGap.toPx()
        var cursor = 0f
        slices.forEach { slice ->
            val rawWidth = size.width * (slice.spentCents.toFloat() / total.toFloat())
            val segmentWidth = rawWidth - gap
            if (segmentWidth > 0f) {
                val radius = minOf(fullRadius, segmentWidth / 2f)
                drawRoundRect(
                    color = sliceColor(slice.colorHex),
                    topLeft = Offset(cursor, 0f),
                    size = Size(segmentWidth, size.height),
                    cornerRadius = CornerRadius(radius),
                )
            }
            cursor += rawWidth
        }
    }
}

/** 分类图例：两列排布，最多 4 项，按已花费从高到低。 */
@Composable
private fun CategoryLegend(slices: List<BudgetCategorySlice>, total: Long) {
    val topSlices = slices.sortedByDescending { it.spentCents }.take(MaxLegendItems)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        topSlices.chunked(2).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                rowItems.forEach { slice ->
                    CategoryLegendItem(
                        slice = slice,
                        total = total,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (rowItems.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

/** 单个图例项：色点 + 分类名 + 占比。 */
@Composable
private fun CategoryLegendItem(
    slice: BudgetCategorySlice,
    total: Long,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MiuixTheme.colorScheme
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(LegendDotSize)
                .squircleBackground(
                    color = sliceColor(slice.colorHex),
                    cornerRadius = LegendDotSize / 2,
                ),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = slice.categoryLabel,
            modifier = Modifier.weight(1f),
            style = MiuixTheme.textStyles.footnote1,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "${percentOf(slice.spentCents, total)}%",
            style = MiuixTheme.textStyles.footnote1.tabular(),
            color = colorScheme.onSurfaceContainerVariant,
            maxLines = 1,
        )
    }
}

/** 把 `Long`（分）格式化为人民币：`¥1,280.50`；负数为 `-¥1,280.50`。 */
private fun formatCents(cents: Long): String {
    val negative = cents < 0L
    val absolute = if (negative) -cents else cents
    val yuan = absolute / 100L
    val fen = absolute % 100L
    val prefix = if (negative) "-¥" else "¥"
    return prefix + groupThousands(yuan) + "." + fen.toString().padStart(2, '0')
}

/** 千分位分组：1280 → `1,280`。 */
private fun groupThousands(value: Long): String {
    val digits = value.toString()
    return buildString {
        for (index in digits.indices) {
            if (index > 0 && (digits.length - index) % 3 == 0) append(',')
            append(digits[index])
        }
    }
}

/** 占比百分比（四舍五入）。 */
private fun percentOf(part: Long, total: Long): Int {
    if (total <= 0L) return 0
    return (part.toDouble() / total.toDouble() * 100.0).roundToInt()
}

/** `colorHex` 兼容 `0xFF3482FF`（ARGB）与 `0x3482FF`（RGB，缺省补满不透明度）。 */
private fun sliceColor(colorHex: Long): Color {
    val argb = if (colorHex in 0L..0xFFFFFFL) 0xFF000000L or colorHex else colorHex
    return Color(argb)
}

/** 启用等宽数字。 */
private fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = TabularFigures)
