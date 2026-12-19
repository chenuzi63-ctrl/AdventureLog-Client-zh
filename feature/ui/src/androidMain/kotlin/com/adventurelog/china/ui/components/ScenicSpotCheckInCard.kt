// F3 5A / 4A 景区打卡卡片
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.adventurelog.china.contract.ScenicSpotItemUiModel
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

/** 卡片圆角。 */
private val ScenicCardCornerRadius = 20.dp

/** 卡片左右内边距。 */
private val ScenicCardPadding = 16.dp

/** 等级徽章最小宽度（保证 `5A` / `4A` 视觉等宽）。 */
private val LevelBadgeMinWidth = 46.dp

/** 等级徽章高度。 */
private val LevelBadgeHeight = 30.dp

/** 等级徽章圆角。 */
private val LevelBadgeCornerRadius = 9.dp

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

/** 5A 暖金（浅色 / 深色）。 */
private val Level5AGoldLight = Color(0xFFC8871A)
private val Level5AGoldDark = Color(0xFFE8B04A)

/** 4A 柔和蓝（浅色 / 深色）。 */
private val Level4ABlueLight = Color(0xFF4C7DF0)
private val Level4ABlueDark = Color(0xFF7FA6FF)

/**
 * F3 5A / 4A 景区打卡卡片。
 *
 * 打卡态完全由 [ScenicSpotItemUiModel.checkedIn] 决定，组件内部不持有任何状态；
 * 点击右侧按钮只回调 [onToggleCheckIn]，由宿主翻转状态后回传。
 *
 * @param model 卡片数据（来自 [ScenicSpotItemUiModel]）。
 * @param onToggleCheckIn 打卡 / 取消打卡切换回调。
 * @param modifier 外部传入的修饰符。
 */
@Composable
fun ScenicSpotCheckInCard(
    model: ScenicSpotItemUiModel,
    onToggleCheckIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MiuixTheme.colorScheme
    val isDark = colorScheme.surfaceContainer.luminance() < 0.5f
    val is5A = model.levelLabel.trim().uppercase().startsWith("5")
    val levelColor = when {
        is5A -> if (isDark) Level5AGoldDark else Level5AGoldLight
        else -> if (isDark) Level4ABlueDark else Level4ABlueLight
    }
    val checkInDate = model.checkInDateText?.takeIf { it.isNotBlank() }

    Card(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = ScenicCardCornerRadius,
        insideMargin = PaddingValues(0.dp),
        pressFeedbackType = PressFeedbackType.None,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = ScenicCardPadding,
                    end = ScenicCardPadding,
                    top = 14.dp,
                    bottom = 14.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // ── 左侧：等级徽章（5A 暖金 / 4A 柔和蓝） ──
            LevelBadge(label = model.levelLabel, accent = levelColor, isDark = isDark)

            Spacer(modifier = Modifier.width(12.dp))

            // ── 中部：景区名称 + 省市归属 + 打卡日期（已打卡时展示） ──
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
                    text = model.regionText,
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
                            style = MiuixTheme.textStyles.footnote2,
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

/** 等级徽章：`5A` 暖金 / `4A` 柔和蓝，柔和底色 + 等级色文案。 */
@Composable
private fun LevelBadge(label: String, accent: Color, isDark: Boolean) {
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = LevelBadgeMinWidth)
            .height(LevelBadgeHeight)
            .squircleBackground(
                color = accent.copy(alpha = if (isDark) 0.24f else 0.14f),
                cornerRadius = LevelBadgeCornerRadius,
            )
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MiuixTheme.textStyles.footnote1,
            fontWeight = FontWeight.Bold,
            color = accent,
            maxLines = 1,
        )
    }
}
