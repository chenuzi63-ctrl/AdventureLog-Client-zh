// F2 行程交通卡（仿登机牌 / 高铁票）
// 无状态纯展示组件：不依赖 ViewModel / Repository / Navigation / 网络。
// 依赖：Miuix 0.9.4（top.yukonga.miuix.kmp.*）+ com.adventurelog.china.contract 数据类。

package com.adventurelog.china.ui.components

import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.adventurelog.china.contract.BoardingCardUiModel
import com.adventurelog.china.contract.ChinaTransportMode
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.basic.ArrowRight
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

/** 卡片圆角：HyperOS 大卡常用 20dp 连续平滑圆角。 */
private val BoardingCardCornerRadius = 20.dp

/** 卡片左右内边距。 */
private val BoardingCardPadding = 18.dp

/** 等宽数字（金额 / 车次 / 时间 / 倒计时必须启用）。 */
private const val TabularFigures = "tnum"

/**
 * F2 行程交通卡。
 *
 * @param model 卡片数据（来自 [BoardingCardUiModel]）。
 * @param onClick 整卡点击回调（进入行程详情）。
 * @param modifier 外部传入的修饰符。
 */
@Composable
fun BoardingTransportCard(
    model: BoardingCardUiModel,
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colorScheme = MiuixTheme.colorScheme
    // 用卡片底色亮度判断深浅，兼容 Monet 动态色与 ThemeController 六种模式。
    val isDark = colorScheme.surfaceContainer.luminance() < 0.5f
    val accent = transportAccent(model.mode, isDark)

    val stubFields = buildList {
        model.waitingArea.orNotBlank()?.let { add(waitingAreaLabel(model.mode) to it) }
        model.gate.orNotBlank()?.let { add(gateLabel(model.mode) to it) }
        model.seat.orNotBlank()?.let { add("座位号" to it) }
    }
    val noteText = model.note.orNotBlank()

    Card(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = BoardingCardCornerRadius,
        insideMargin = PaddingValues(0.dp),
        pressFeedbackType = PressFeedbackType.Sink,
        onClick = onClick,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // ── 顶部：交通方式徽章 + 车次/航班号 + 日期 ──
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = BoardingCardPadding,
                        end = BoardingCardPadding,
                        top = 16.dp,
                        bottom = 14.dp,
                    ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TransportBadge(label = model.mode.label, accent = accent, isDark = isDark)
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = model.code,
                    modifier = Modifier.weight(1f),
                    style = MiuixTheme.textStyles.title3.tabular(),
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (model.dateText.isNotBlank()) {
                    Text(
                        text = model.dateText,
                        style = MiuixTheme.textStyles.footnote1,
                        color = colorScheme.onSurfaceContainerVariant,
                        maxLines = 1,
                    )
                }
            }

            // ── 中部：出发 ↔ 轨迹 ↔ 到达 ──
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = BoardingCardPadding),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                EndpointColumn(
                    time = model.departureTimeText,
                    name = model.fromName,
                    alignEnd = false,
                    modifier = Modifier.weight(1f),
                )
                TrajectoryTrack(accent = accent)
                EndpointColumn(
                    time = model.arrivalTimeText,
                    name = model.toName,
                    alignEnd = true,
                    modifier = Modifier.weight(1f),
                )
            }

            // ── 底部：票根信息区（空字段自动隐藏，整区为空时整块隐藏） ──
            if (stubFields.isNotEmpty() || noteText != null) {
                Spacer(modifier = Modifier.height(16.dp))
                DashedHorizontalDivider(
                    color = colorScheme.dividerLine,
                    modifier = Modifier.padding(horizontal = BoardingCardPadding),
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .squircleBackground(
                            color = colorScheme.secondaryContainer,
                            topStart = 0.dp,
                            topEnd = 0.dp,
                            bottomEnd = BoardingCardCornerRadius,
                            bottomStart = BoardingCardCornerRadius,
                        )
                        .padding(
                            start = BoardingCardPadding,
                            end = BoardingCardPadding,
                            top = 14.dp,
                            bottom = 16.dp,
                        ),
                ) {
                    if (stubFields.isNotEmpty()) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            stubFields.forEach { (label, value) ->
                                StubField(
                                    label = label,
                                    value = value,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                    if (noteText != null) {
                        if (stubFields.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                        StubNote(text = noteText)
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

/** 交通方式徽章：柔和色底 + 同色系文字，区分度靠色相而不是饱和度。 */
@Composable
private fun TransportBadge(label: String, accent: Color, isDark: Boolean) {
    Box(
        modifier = Modifier
            .squircleBackground(
                color = accent.copy(alpha = if (isDark) 0.24f else 0.12f),
                cornerRadius = 8.dp,
            )
            .padding(horizontal = 8.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MiuixTheme.textStyles.footnote1,
            fontWeight = FontWeight.Medium,
            color = accent,
            maxLines = 1,
        )
    }
}

/** 出发 / 到达端点列：大号等宽时间 + 站名。 */
@Composable
private fun EndpointColumn(
    time: String,
    name: String,
    alignEnd: Boolean,
    modifier: Modifier = Modifier,
) {
    val textAlign = if (alignEnd) TextAlign.End else TextAlign.Start
    Column(
        modifier = modifier,
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start,
    ) {
        Text(
            text = time,
            style = MiuixTheme.textStyles.title2.tabular(),
            fontWeight = FontWeight.SemiBold,
            textAlign = textAlign,
            maxLines = 1,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = name,
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
            textAlign = textAlign,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** 中部轨迹：细虚线 + 居中箭头。 */
@Composable
private fun TrajectoryTrack(accent: Color, modifier: Modifier = Modifier) {
    val lineColor = MiuixTheme.colorScheme.outline
    val maskColor = MiuixTheme.colorScheme.surfaceContainer
    Box(
        modifier = modifier
            .width(84.dp)
            .height(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp)
                .height(1.dp),
        ) {
            drawLine(
                color = lineColor,
                start = Offset(0f, size.height / 2f),
                end = Offset(size.width, size.height / 2f),
                strokeWidth = size.height,
                pathEffect = PathEffect.dashPathEffect(
                    intervals = floatArrayOf(4.dp.toPx(), 4.dp.toPx()),
                    phase = 0f,
                ),
            )
        }
        Box(
            modifier = Modifier
                .size(22.dp)
                .squircleBackground(color = maskColor, cornerRadius = 11.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = MiuixIcons.Basic.ArrowRight,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(11.dp),
            )
        }
    }
}

/** 票根字段：标签 + 值（等宽）。 */
@Composable
private fun StubField(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MiuixTheme.textStyles.footnote2,
            color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
            maxLines = 1,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MiuixTheme.textStyles.body2.tabular(),
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** 票根备注摘要：最多两行。 */
@Composable
private fun StubNote(text: String) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Text(
            text = "备注",
            style = MiuixTheme.textStyles.footnote2,
            color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
            maxLines = 1,
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = text,
            modifier = Modifier.weight(1f),
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** 细虚线分割线（票根撕线）。 */
@Composable
private fun DashedHorizontalDivider(
    color: Color,
    modifier: Modifier = Modifier,
    thickness: Dp = 1.dp,
    dash: Dp = 5.dp,
    gap: Dp = 4.dp,
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(thickness),
    ) {
        drawLine(
            color = color,
            start = Offset(0f, size.height / 2f),
            end = Offset(size.width, size.height / 2f),
            strokeWidth = size.height,
            pathEffect = PathEffect.dashPathEffect(
                intervals = floatArrayOf(dash.toPx(), gap.toPx()),
                phase = 0f,
            ),
        )
    }
}

/** 候车区字段名：按交通方式给出地道中文说法。 */
private fun waitingAreaLabel(mode: ChinaTransportMode): String = when (mode) {
    ChinaTransportMode.FLIGHT -> "航站楼"
    ChinaTransportMode.METRO -> "站厅"
    ChinaTransportMode.BUS -> "站点"
    ChinaTransportMode.SELF_DRIVE, ChinaTransportMode.WALK -> "集合点"
    ChinaTransportMode.HIGH_SPEED_RAIL, ChinaTransportMode.TRAIN, ChinaTransportMode.OTHER -> "候车区"
}

/** 检票口字段名：飞机叫登机口。 */
private fun gateLabel(mode: ChinaTransportMode): String = when (mode) {
    ChinaTransportMode.FLIGHT -> "登机口"
    else -> "检票口"
}

/** 交通方式强调色：浅色模式用标准色，深色模式整体提亮保证对比度。 */
private fun transportAccent(mode: ChinaTransportMode, isDark: Boolean): Color = when (mode) {
    ChinaTransportMode.HIGH_SPEED_RAIL -> if (isDark) Color(0xFF6EB5FF) else Color(0xFF3482FF)
    ChinaTransportMode.TRAIN -> if (isDark) Color(0xFF6FD3C6) else Color(0xFF129C8E)
    ChinaTransportMode.FLIGHT -> if (isDark) Color(0xFFBBA6FF) else Color(0xFF7A5CFF)
    ChinaTransportMode.METRO -> if (isDark) Color(0xFF7FDEA3) else Color(0xFF1FA85A)
    ChinaTransportMode.BUS -> if (isDark) Color(0xFFFFBE73) else Color(0xFFE8821A)
    ChinaTransportMode.SELF_DRIVE -> if (isDark) Color(0xFFA6BACF) else Color(0xFF5B7083)
    ChinaTransportMode.WALK -> if (isDark) Color(0xFF8EDBB8) else Color(0xFF2E9E74)
    ChinaTransportMode.OTHER -> if (isDark) Color(0xFFB5B5B5) else Color(0xFF8A8A8A)
}

/** 空白字符串按 null 处理，用于字段自动隐藏。 */
private fun String?.orNotBlank(): String? = this?.takeIf { it.isNotBlank() }

/** 启用等宽数字。 */
private fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = TabularFigures)
