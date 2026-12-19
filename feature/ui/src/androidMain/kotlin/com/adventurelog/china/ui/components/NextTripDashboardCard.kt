// F6 首页下一趟行程倒计时卡
// 无状态纯展示组件：不依赖 ViewModel / Repository / Navigation / 网络。
// 依赖：Miuix 0.9.4（top.yukonga.miuix.kmp.*）+ com.adventurelog.china.contract 数据类。

package com.adventurelog.china.ui.components

import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.adventurelog.china.contract.NextTripCardUiModel
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.basic.ArrowRight
import top.yukonga.miuix.kmp.icon.extended.Location
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

/** 卡片圆角。 */
private val NextTripCardCornerRadius = 20.dp

/** 卡片左右内边距。 */
private val NextTripCardPadding = 18.dp

/** 等宽数字（倒计时 / 进度必须启用）。 */
private const val TabularFigures = "tnum"

/**
 * F6 首页下一趟行程卡。
 *
 * @param model 卡片数据（来自 [NextTripCardUiModel]）。
 * @param onOpenTrip 整卡点击回调（打开行程详情）。
 * @param modifier 外部传入的修饰符。
 */
@Composable
fun NextTripDashboardCard(
    model: NextTripCardUiModel,
    onOpenTrip: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colorScheme = MiuixTheme.colorScheme
    val isDark = colorScheme.surfaceContainer.luminance() < 0.5f
    val accent = colorScheme.primary
    val weatherSummary = model.weatherSummary?.takeIf { it.isNotBlank() }

    Card(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = NextTripCardCornerRadius,
        insideMargin = PaddingValues(0.dp),
        pressFeedbackType = PressFeedbackType.Sink,
        onClick = onOpenTrip,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = NextTripCardPadding,
                    end = NextTripCardPadding,
                    top = 16.dp,
                    bottom = 16.dp,
                ),
        ) {
            // ── 顶部：状态徽章 + 进入箭头 ──
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (model.statusBadge.isNotBlank()) {
                    StatusBadge(text = model.statusBadge, accent = accent, isDark = isDark)
                }
                Spacer(modifier = Modifier.weight(1f))
                Icon(
                    imageVector = MiuixIcons.Basic.ArrowRight,
                    contentDescription = null,
                    tint = colorScheme.onSurfaceVariantActions,
                    modifier = Modifier.size(12.dp),
                )
            }

            // ── 行程主标题 ──
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = model.title,
                style = MiuixTheme.textStyles.title3,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            // ── 目的地 + 日期区间 ──
            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = MiuixIcons.Location,
                    contentDescription = null,
                    tint = colorScheme.onSurfaceContainerVariant,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = model.destination,
                    style = MiuixTheme.textStyles.body2,
                    color = colorScheme.onSurfaceContainerVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = model.dateRangeText,
                    style = MiuixTheme.textStyles.body2.tabular(),
                    color = colorScheme.onSurfaceContainerVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // ── 底部分割线 ──
            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = colorScheme.dividerLine)
            Spacer(modifier = Modifier.height(12.dp))

            // ── 底部摘要：行前清单进度 + 目的地天气简报 ──
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                ChecklistSummary(
                    done = model.checklistDone,
                    total = model.checklistTotal,
                    modifier = Modifier.weight(1.2f),
                )
                if (weatherSummary != null) {
                    Spacer(modifier = Modifier.width(14.dp))
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(28.dp)
                            .background(colorScheme.dividerLine),
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "目的地天气",
                            style = MiuixTheme.textStyles.footnote2,
                            color = colorScheme.onSurfaceContainerVariant,
                            maxLines = 1,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = weatherSummary,
                            style = MiuixTheme.textStyles.footnote1,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

/** 状态徽章：圆点 + 文案，突出“还有 N 天 / 进行中 第 N 天”。 */
@Composable
private fun StatusBadge(text: String, accent: Color, isDark: Boolean) {
    Row(
        modifier = Modifier
            .squircleBackground(
                color = accent.copy(alpha = if (isDark) 0.24f else 0.12f),
                cornerRadius = 10.dp,
            )
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .squircleBackground(color = accent, cornerRadius = 3.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = text,
            style = MiuixTheme.textStyles.footnote1.tabular(),
            fontWeight = FontWeight.Medium,
            color = accent,
            maxLines = 1,
        )
    }
}

/** 行前清单进度：`清单 6/10` + 细进度条。 */
@Composable
private fun ChecklistSummary(done: Int, total: Int, modifier: Modifier = Modifier) {
    val colorScheme = MiuixTheme.colorScheme
    Column(modifier = modifier) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "行前清单",
                style = MiuixTheme.textStyles.footnote2,
                color = colorScheme.onSurfaceContainerVariant,
                maxLines = 1,
            )
            Spacer(modifier = Modifier.weight(1f))
            if (total > 0) {
                Text(
                    text = "${done.coerceIn(0, total)}/$total",
                    style = MiuixTheme.textStyles.footnote1.tabular(),
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                )
            } else {
                Text(
                    text = "未开始",
                    style = MiuixTheme.textStyles.footnote1,
                    color = colorScheme.onSurfaceContainerVariant,
                    maxLines = 1,
                )
            }
        }
        if (total > 0) {
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = (done.toFloat() / total.toFloat()).coerceIn(0f, 1f),
                height = 4.dp,
            )
        }
    }
}

/** 启用等宽数字。 */
private fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = TabularFigures)
