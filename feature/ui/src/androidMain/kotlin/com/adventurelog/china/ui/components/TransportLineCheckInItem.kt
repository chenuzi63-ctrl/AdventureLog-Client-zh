// F3 高铁线路 / 国道打卡行
// 无状态纯展示组件：不依赖 ViewModel / Repository / Navigation / 网络 / 协程。
// 依赖：Miuix 0.9.4（top.yukonga.miuix.kmp.*）+ com.adventurelog.china.contract 数据类。

package com.adventurelog.china.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import com.adventurelog.china.contract.TransportLineItemUiModel
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.basic.Check
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.squircle.squircleBorder
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

/** 行圆角（与 F3 景区打卡卡一致）。 */
private val LineRowCornerRadius = 20.dp

/** 行内左右内边距。 */
private val LineRowPadding = 16.dp

/** 线路徽章最小宽度（保证「高铁」与 `G318` 等编号视觉等宽）。 */
private val LineBadgeMinWidth = 52.dp

/** 线路徽章高度。 */
private val LineBadgeHeight = 30.dp

/** 线路徽章圆角。 */
private val LineBadgeCornerRadius = 9.dp

/** 打卡按钮最小触控热区（≥ 44dp）。 */
private val MinTouchTarget = 44.dp

/** 打卡按钮圆角。 */
private val CheckInButtonCornerRadius = 12.dp

/** 打卡按钮左右内边距。 */
private val CheckInButtonPadding = 12.dp

/** 对勾图标尺寸。 */
private val CheckIconSize = 14.dp

/** 未打卡态描边宽度。 */
private val OutlineWidth = 1.dp

/** 等宽数字（`G318` 等线路编号与日期启用）。 */
private const val TabularFigures = "tnum"

// ── 线路语义色（Miuix 0.9.4 的 Colors 无对应语义色，沿用前几批的浅 / 深各一套固定值） ──

/** 高铁：柔和青绿。 */
private val HighSpeedRailTealLight = Color(0xFF129C8E)
private val HighSpeedRailTealDark = Color(0xFF3FC2B0)

/** 国道：暖琥珀。 */
private val NationalRoadAmberLight = Color(0xFFE8821A)
private val NationalRoadAmberDark = Color(0xFFF5A654)

/**
 * F3 高铁线路 / 国道打卡行。
 *
 * 打卡态完全由 [TransportLineItemUiModel.checkedIn] 决定，组件内部不持有任何状态；
 * 点击右侧按钮只回调 [onToggleCheckIn]，由宿主翻转状态后回传。
 *
 * @param model 行数据（来自 [TransportLineItemUiModel]）。
 * @param onToggleCheckIn 打卡 / 取消打卡切换回调。
 * @param modifier 外部传入的修饰符。
 */
@Composable
fun TransportLineCheckInItem(
    model: TransportLineItemUiModel,
    onToggleCheckIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MiuixTheme.colorScheme
    val isDark = colorScheme.surfaceContainer.luminance() < 0.5f
    val accent = if (model.isHighSpeedRail) {
        if (isDark) HighSpeedRailTealDark else HighSpeedRailTealLight
    } else {
        if (isDark) NationalRoadAmberDark else NationalRoadAmberLight
    }
    // 高铁徽章固定展示「高铁」；国道徽章展示 G318 等编号，编号缺失时回退「国道」
    val badgeLabel = if (model.isHighSpeedRail) "高铁" else model.code.trim().ifBlank { "国道" }
    val checkInDate = model.checkInDateText?.takeIf { it.isNotBlank() }

    Card(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = LineRowCornerRadius,
        insideMargin = PaddingValues(0.dp),
        pressFeedbackType = PressFeedbackType.None,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = LineRowPadding,
                    end = LineRowPadding,
                    top = 14.dp,
                    bottom = 14.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // ── 左侧：线路徽章（高铁青绿 / 国道暖琥珀 + 编号） ──
            LineBadge(label = badgeLabel, accent = accent, isDark = isDark)

            Spacer(modifier = Modifier.width(12.dp))

            // ── 中部：线路名称 + 起终点 / 区域说明 + 打卡日期（已打卡时展示） ──
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = model.name,
                    style = MiuixTheme.textStyles.body1,
                    fontWeight = FontWeight.SemiBold,
                    color = colorScheme.onSurfaceContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = model.subtitle,
                    style = MiuixTheme.textStyles.footnote1,
                    color = colorScheme.onSurfaceContainerVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (model.checkedIn && checkInDate != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = MiuixIcons.Basic.Check,
                            contentDescription = null,
                            tint = colorScheme.primary,
                            modifier = Modifier.size(CheckIconSize),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "已打卡 · $checkInDate",
                            style = MiuixTheme.textStyles.footnote2.tabular(),
                            color = colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            // ── 右侧：打卡切换按钮（已打卡 = 强调蓝实心对勾态；未打卡 = 轻描边「打卡」态） ──
            if (model.checkedIn) {
                IconButton(
                    onClick = onToggleCheckIn,
                    backgroundColor = colorScheme.primary,
                    cornerRadius = CheckInButtonCornerRadius,
                    minWidth = MinTouchTarget,
                    minHeight = MinTouchTarget,
                ) {
                    Icon(
                        imageVector = MiuixIcons.Basic.Check,
                        contentDescription = "取消打卡",
                        tint = colorScheme.onPrimary,
                        modifier = Modifier.size(CheckIconSize + 4.dp),
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = MinTouchTarget, minHeight = MinTouchTarget)
                        .squircleBorder(
                            width = OutlineWidth,
                            color = colorScheme.outline,
                            cornerRadius = CheckInButtonCornerRadius,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    IconButton(
                        onClick = onToggleCheckIn,
                        minWidth = MinTouchTarget,
                        minHeight = MinTouchTarget,
                    ) {
                        Text(
                            text = "打卡",
                            modifier = Modifier.padding(horizontal = CheckInButtonPadding),
                            style = MiuixTheme.textStyles.footnote1,
                            fontWeight = FontWeight.Medium,
                            color = colorScheme.primary,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

/** 线路徽章：柔和底色 + 线路色文案，高铁展示「高铁」、国道展示编号（如 `G318`）。 */
@Composable
private fun LineBadge(label: String, accent: Color, isDark: Boolean) {
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = LineBadgeMinWidth)
            .height(LineBadgeHeight)
            .squircleBackground(
                color = accent.copy(alpha = if (isDark) 0.24f else 0.14f),
                cornerRadius = LineBadgeCornerRadius,
            )
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MiuixTheme.textStyles.footnote1.tabular(),
            fontWeight = FontWeight.Bold,
            color = accent,
            maxLines = 1,
        )
    }
}

/** 启用等宽数字。 */
private fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = TabularFigures)
