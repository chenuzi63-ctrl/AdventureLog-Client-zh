// F4 行程费用明细行
// 无状态纯展示组件：不依赖 ViewModel / Repository / Navigation / 网络 / 协程。
// 依赖：Miuix 0.9.4（top.yukonga.miuix.kmp.*）+ com.adventurelog.china.contract 数据类。

package com.adventurelog.china.ui.components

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.adventurelog.china.contract.TripExpenseItemUiModel
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

/** 列表行圆角。 */
private val ExpenseRowCornerRadius = 16.dp

/** 行内左右内边距。 */
private val ExpenseRowPadding = 14.dp

/** 左侧分类小徽章边长。 */
private val CategoryBadgeSize = 44.dp

/** 分类小徽章圆角。 */
private val CategoryBadgeCornerRadius = 12.dp

/** 徽章内圆点直径。 */
private val CategoryDotSize = 12.dp

/** 徽章内圆点圆角（取半边长即为正圆）。 */
private val CategoryDotCornerRadius = CategoryDotSize / 2

/** 分类标签圆角。 */
private val CategoryTagCornerRadius = 6.dp

/** 等宽数字（金额必须启用）。 */
private const val TabularFigures = "tnum"

/**
 * F4 行程费用明细行。
 *
 * 整行可点（[onClick]），右侧展示等宽数字人民币金额。
 * 备注为空时摘要行只展示日期，备注行自动隐藏。
 *
 * @param model 行数据（来自 [TripExpenseItemUiModel]，金额单位为「分」）。
 * @param onClick 整行点击回调（进入费用详情 / 编辑）。
 * @param modifier 外部传入的修饰符。
 */
@Composable
fun TripExpenseListItem(
    model: TripExpenseItemUiModel,
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colorScheme = MiuixTheme.colorScheme
    val accent = categoryColor(model.categoryColorHex)
    val note = model.note?.takeIf { it.isNotBlank() }

    Card(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = ExpenseRowCornerRadius,
        insideMargin = PaddingValues(0.dp),
        pressFeedbackType = PressFeedbackType.Sink,
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = ExpenseRowPadding,
                    end = ExpenseRowPadding,
                    top = 12.dp,
                    bottom = 12.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // ── 左侧：分类彩色小徽章（柔和底 + 实心圆点） ──
            Box(
                modifier = Modifier
                    .size(CategoryBadgeSize)
                    .squircleBackground(
                        color = accent.copy(alpha = 0.12f),
                        cornerRadius = CategoryBadgeCornerRadius,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(CategoryDotSize)
                        .squircleBackground(
                            color = accent,
                            cornerRadius = CategoryDotCornerRadius,
                        ),
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // ── 中部：标题 + 日期摘要（备注为空自动隐藏） ──
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = model.title,
                    style = MiuixTheme.textStyles.body1,
                    fontWeight = FontWeight.Medium,
                    color = colorScheme.onSurfaceContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CategoryTag(label = model.categoryLabel, accent = accent)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = model.dateText,
                        style = MiuixTheme.textStyles.footnote2,
                        color = colorScheme.onSurfaceContainerVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (note != null) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = note,
                        style = MiuixTheme.textStyles.footnote2,
                        color = colorScheme.onSurfaceContainerVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            // ── 右侧：等宽数字人民币金额 ──
            Text(
                text = formatCents(model.amountCents),
                style = MiuixTheme.textStyles.body1.tabular(),
                fontWeight = FontWeight.SemiBold,
                color = colorScheme.onSurfaceContainer,
                maxLines = 1,
            )
        }
    }
}

/** 分类小标签：分类色 12% 底 + 分类色文案。 */
@Composable
private fun CategoryTag(label: String, accent: Color) {
    Box(
        modifier = Modifier
            .squircleBackground(
                color = accent.copy(alpha = 0.12f),
                cornerRadius = CategoryTagCornerRadius,
            )
            .padding(horizontal = 6.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MiuixTheme.textStyles.footnote2,
            color = accent,
            maxLines = 1,
        )
    }
}

/** 把 `Long`（分）格式化为人民币：`¥1,280.50`；负数为 `-¥1,280.50`。与第 2 批 `TripBudgetSummaryCard` 一致。 */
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

/** `categoryColorHex` 兼容 `0xFF3482FF`（ARGB）与 `0x3482FF`（RGB，缺省补满不透明度）。 */
private fun categoryColor(colorHex: Long): Color {
    val argb = if (colorHex in 0L..0xFFFFFFL) 0xFF000000L or colorHex else colorHex
    return Color(argb)
}

/** 启用等宽数字。 */
private fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = TabularFigures)
