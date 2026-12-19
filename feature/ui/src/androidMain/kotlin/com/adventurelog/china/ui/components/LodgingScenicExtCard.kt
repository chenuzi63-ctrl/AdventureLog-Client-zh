// F2 住宿 / 景区预约中国化扩展详情卡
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
import com.adventurelog.china.contract.LodgingScenicExtUiModel
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Info
import top.yukonga.miuix.kmp.icon.extended.Phone
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.squircle.squircleBorder
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

/** 卡片圆角（与第 1 / 2 / 3 批大卡一致）。 */
private val ExtCardCornerRadius = 20.dp

/** 卡片左右内边距。 */
private val ExtCardPadding = 16.dp

/** 顶部类型标签圆角。 */
private val TypeTagCornerRadius = 8.dp

/** 「需提前预约」徽章圆角。 */
private val ReservationBadgeCornerRadius = 8.dp

/** 轻操作按钮圆角。 */
private val ActionButtonCornerRadius = 12.dp

/** 轻操作按钮最小触控热区（≥ 44dp）。 */
private val MinTouchTarget = 44.dp

/** 轻操作按钮图标尺寸。 */
private val ActionIconSize = 16.dp

/** 轻操作按钮描边宽度。 */
private val OutlineWidth = 1.dp

/** 键值行标签列固定宽度（保证多行标签左对齐等宽）。 */
private val KeyLabelWidth = 68.dp

/** 键值行上下内边距。 */
private val FieldRowVerticalPadding = 4.dp

/** 等宽数字（电话、开放时间等数值型字段启用）。 */
private const val TabularFigures = "tnum"

// ── 语义色（Miuix 0.9.4 的 Colors 无对应语义色，沿用前几批的浅 / 深各一套固定值） ──

/** 住宿：紫（与第 3 批 POI 分类「住宿」同值）。 */
private val LodgingPurpleLight = Color(0xFF7A5CFF)
private val LodgingPurpleDark = Color(0xFFA08EFF)

/** 景区 / 停靠点：青绿（与第 3 批 POI 分类「景区」同值）。 */
private val ScenicTealLight = Color(0xFF129C8E)
private val ScenicTealDark = Color(0xFF3FC2B0)

/** 预约提示：暖琥珀（柔和提示，不使用 error 语义色避免过度警示）。 */
private val ReservationAmberLight = Color(0xFFE8821A)
private val ReservationAmberDark = Color(0xFFF5A654)

/**
 * F2 住宿 / 景区预约中国化扩展详情卡。
 *
 * 组件本身不持有任何状态：字段是否展示完全由入参决定，空字段（`null` / 空串 / 纯空白）
 * 一律自动隐藏；唯一交互入口是住宿场景下的「复制 / 拨号」轻操作按钮，点击只回调 [onActionClick]。
 *
 * @param model 卡片数据（来自 [LodgingScenicExtUiModel]）。
 * @param onActionClick 「复制 / 拨号」轻操作回调（仅住宿且电话非空时才会被触发）。
 * @param modifier 外部传入的修饰符。
 */
@Composable
fun LodgingScenicExtCard(
    model: LodgingScenicExtUiModel,
    onActionClick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colorScheme = MiuixTheme.colorScheme
    val isDark = colorScheme.surfaceContainer.luminance() < 0.5f
    val typeAccent = if (model.isLodging) {
        if (isDark) LodgingPurpleDark else LodgingPurpleLight
    } else {
        if (isDark) ScenicTealDark else ScenicTealLight
    }
    val typeLabel = if (model.isLodging) "住宿信息" else "预约与游览"
    // 「需提前预约」徽章只对景区 / 停靠点突出，住宿场景不展示
    val showReservationBadge = !model.isLodging && model.reservationRequired

    val roomTypeOrHours = model.roomTypeOrHours.orNotBlank()
    val phoneOrPlatform = model.phoneOrPlatform.orNotBlank()
    val nearbyOrTicketNote = model.nearbyOrTicketNote.orNotBlank()
    val reservationTimeText = model.reservationTimeText.orNotBlank()
    val extraNote = model.extraNote.orNotBlank()
    // 「复制 / 拨号」只在住宿且电话非空时提供
    val showAction = model.isLodging && phoneOrPlatform != null
    val hasFields = roomTypeOrHours != null ||
        phoneOrPlatform != null ||
        nearbyOrTicketNote != null ||
        reservationTimeText != null ||
        extraNote != null

    Card(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = ExtCardCornerRadius,
        insideMargin = PaddingValues(0.dp),
        pressFeedbackType = PressFeedbackType.None,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = ExtCardPadding,
                    end = ExtCardPadding,
                    top = 16.dp,
                    bottom = 16.dp,
                ),
        ) {
            // ── 顶部：类型标签（住宿信息 / 预约与游览）+ 「需提前预约」徽章 ──
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TypeTag(label = typeLabel, accent = typeAccent, isDark = isDark)
                Spacer(modifier = Modifier.weight(1f))
                if (showReservationBadge) {
                    ReservationBadge(isDark = isDark)
                }
            }

            // ── 标题 ──
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = model.title,
                style = MiuixTheme.textStyles.body1,
                fontWeight = FontWeight.SemiBold,
                color = colorScheme.onSurfaceContainer,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            // ── 中部：紧凑键值行（空字段自动隐藏） ──
            if (hasFields) {
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = colorScheme.dividerLine)
                Spacer(modifier = Modifier.height(6.dp))
            }

            if (roomTypeOrHours != null) {
                KeyValueRow(
                    label = if (model.isLodging) "房型" else "开放时间",
                    value = roomTypeOrHours,
                )
            }
            if (phoneOrPlatform != null) {
                KeyValueRow(
                    label = if (model.isLodging) "电话" else "预约平台",
                    value = phoneOrPlatform,
                    showAction = showAction,
                    onActionClick = onActionClick,
                )
            }
            if (nearbyOrTicketNote != null) {
                KeyValueRow(
                    label = if (model.isLodging) "附近交通" else "门票备注",
                    value = nearbyOrTicketNote,
                )
            }
            if (reservationTimeText != null) {
                KeyValueRow(label = "预约时间", value = reservationTimeText)
            }
            if (extraNote != null) {
                KeyValueRow(label = "备注", value = extraNote, valueMaxLines = 2)
            }
        }
    }
}

/** 顶部类型标签：柔和底色 + 同色系文案，区分住宿 / 景区两种语境。 */
@Composable
private fun TypeTag(label: String, accent: Color, isDark: Boolean) {
    Box(
        modifier = Modifier
            .squircleBackground(
                color = accent.copy(alpha = if (isDark) 0.24f else 0.12f),
                cornerRadius = TypeTagCornerRadius,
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

/** 「需提前预约」徽章：暖琥珀柔和底 + 提示图标 + 文案。 */
@Composable
private fun ReservationBadge(isDark: Boolean) {
    val accent = if (isDark) ReservationAmberDark else ReservationAmberLight
    Row(
        modifier = Modifier
            .squircleBackground(
                color = accent.copy(alpha = if (isDark) 0.24f else 0.14f),
                cornerRadius = ReservationBadgeCornerRadius,
            )
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = MiuixIcons.Info,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(12.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = "需提前预约",
            style = MiuixTheme.textStyles.footnote1,
            fontWeight = FontWeight.Medium,
            color = accent,
            maxLines = 1,
        )
    }
}

/**
 * 键值行：左侧固定宽标签 + 右侧值（等宽数字），可选右侧轻操作按钮。
 *
 * @param label 字段名（房型 / 开放时间 / 电话 / 预约平台 等）。
 * @param value 字段值，非空（调用方已过滤空白）。
 * @param valueMaxLines 值最大行数，超出省略。
 * @param showAction 是否在行尾渲染「复制 / 拨号」轻操作按钮。
 * @param onActionClick 轻操作按钮回调。
 */
@Composable
private fun KeyValueRow(
    label: String,
    value: String,
    valueMaxLines: Int = 1,
    showAction: Boolean = false,
    onActionClick: () -> Unit = {},
) {
    val colorScheme = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = FieldRowVerticalPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            modifier = Modifier.width(KeyLabelWidth),
            style = MiuixTheme.textStyles.footnote1,
            color = colorScheme.onSurfaceContainerVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value,
            modifier = Modifier.weight(1f),
            style = MiuixTheme.textStyles.body2.tabular(),
            fontWeight = FontWeight.Medium,
            color = colorScheme.onSurfaceContainer,
            maxLines = valueMaxLines,
            overflow = TextOverflow.Ellipsis,
        )
        if (showAction) {
            Spacer(modifier = Modifier.width(8.dp))
            CopyOrDialButton(onClick = onActionClick)
        }
    }
}

/**
 * 「复制 / 拨号」轻操作按钮：外层 `squircleBorder` 负责描边，内层 `IconButton` 负责点击与 44dp 热区。
 */
@Composable
private fun CopyOrDialButton(onClick: () -> Unit) {
    val colorScheme = MiuixTheme.colorScheme
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = MinTouchTarget, minHeight = MinTouchTarget)
            .squircleBorder(
                width = OutlineWidth,
                color = colorScheme.outline,
                cornerRadius = ActionButtonCornerRadius,
            ),
        contentAlignment = Alignment.Center,
    ) {
        IconButton(
            onClick = onClick,
            minWidth = MinTouchTarget,
            minHeight = MinTouchTarget,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = MiuixIcons.Phone,
                    contentDescription = null,
                    tint = colorScheme.primary,
                    modifier = Modifier.size(ActionIconSize),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "复制 / 拨号",
                    style = MiuixTheme.textStyles.footnote1,
                    fontWeight = FontWeight.Medium,
                    color = colorScheme.primary,
                    maxLines = 1,
                )
            }
        }
    }
}

/** 空白字符串按 null 处理，用于字段自动隐藏。 */
private fun String?.orNotBlank(): String? = this?.takeIf { it.isNotBlank() }

/** 启用等宽数字。 */
private fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = TabularFigures)
