// F1 国内 POI 搜索结果行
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.adventurelog.china.contract.ChinaPoiSearchItemUiModel
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Copy
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

/** 列表行圆角（比大卡 20dp 略轻，列表内多行堆叠更紧凑）。 */
private val PoiRowCornerRadius = 16.dp

/** 行内左右内边距。 */
private val PoiRowPadding = 14.dp

/** 左侧分类徽章边长。 */
private val CategoryBadgeSize = 48.dp

/** 最小触控热区。 */
private val MinTouchTarget = 44.dp

/** 复制图标尺寸。 */
private val CopyIconSize = 18.dp

/** 分类徽章圆角。 */
private val CategoryBadgeCornerRadius = 12.dp

/** 数据来源小标签圆角。 */
private val ProviderTagCornerRadius = 6.dp

/** 等宽数字（距离数值必须启用）。 */
private const val TabularFigures = "tnum"

// ── 分类语义色（Miuix 0.9.4 的 Colors 无对应语义色，采用浅/深各一套固定值） ──

/** 景区：青绿。 */
private val ScenicTealLight = Color(0xFF129C8E)
private val ScenicTealDark = Color(0xFF3FC2B0)

/** 美食：暖橙。 */
private val FoodOrangeLight = Color(0xFFE8821A)
private val FoodOrangeDark = Color(0xFFF5A654)

/** 住宿：紫。 */
private val StayPurpleLight = Color(0xFF7A5CFF)
private val StayPurpleDark = Color(0xFFA08EFF)

/** 车站：蓝。 */
private val StationBlueLight = Color(0xFF2F7CF6)
private val StationBlueDark = Color(0xFF6FA8FF)

/** 机场：靛蓝。 */
private val AirportIndigoLight = Color(0xFF4A5BE0)
private val AirportIndigoDark = Color(0xFF8A98FF)

/** 地铁：绿。 */
private val MetroGreenLight = Color(0xFF1FA85A)
private val MetroGreenDark = Color(0xFF4FCB86)

/**
 * F1 国内 POI 搜索结果行。
 *
 * 整行可点（[onSelect]），右侧提供独立的「复制地址」图标按钮。
 * 本组件只做展示与回调，不持有任何状态。
 *
 * @param model 行数据（来自 [ChinaPoiSearchItemUiModel]）。
 * @param onSelect 选中该 POI 的回调。
 * @param onCopyAddress 复制详细地址的回调。
 * @param modifier 外部传入的修饰符。
 */
@Composable
fun ChinaPoiSearchResultItem(
    model: ChinaPoiSearchItemUiModel,
    onSelect: () -> Unit,
    onCopyAddress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MiuixTheme.colorScheme
    val isDark = colorScheme.surfaceContainer.luminance() < 0.5f
    val accent = poiCategoryAccent(model.categoryLabel, isDark, colorScheme.primary)

    Card(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = PoiRowCornerRadius,
        insideMargin = PaddingValues(0.dp),
        pressFeedbackType = PressFeedbackType.Sink,
        onClick = onSelect,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = PoiRowPadding,
                    end = PoiRowPadding,
                    top = 12.dp,
                    bottom = 12.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // ── 左侧：分类柔和色徽章 ──
            CategoryBadge(label = model.categoryLabel, accent = accent, isDark = isDark)

            Spacer(modifier = Modifier.width(12.dp))

            // ── 中部：地点名 + 详细地址（最多两行省略） ──
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = model.name,
                        modifier = Modifier.weight(1f, fill = false),
                        style = MiuixTheme.textStyles.body1,
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.onSurfaceContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    ProviderTag(label = model.providerLabel)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = model.address,
                    style = MiuixTheme.textStyles.footnote1,
                    color = colorScheme.onSurfaceContainerVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // ── 右侧：距离（可选）+ 复制地址图标按钮 ──
            Column(horizontalAlignment = Alignment.End) {
                val distance = model.distanceText
                if (!distance.isNullOrBlank()) {
                    Text(
                        text = distance,
                        style = MiuixTheme.textStyles.footnote2.tabular(),
                        color = colorScheme.onSurfaceContainerVariant,
                        maxLines = 1,
                    )
                }
                IconButton(
                    onClick = onCopyAddress,
                    minWidth = MinTouchTarget,
                    minHeight = MinTouchTarget,
                ) {
                    Icon(
                        imageVector = MiuixIcons.Copy,
                        contentDescription = "复制地址",
                        tint = colorScheme.onSurfaceVariantActions,
                        modifier = Modifier.size(CopyIconSize),
                    )
                }
            }
        }
    }
}

/** 左侧分类徽章：柔和底色 + 分类文案。 */
@Composable
private fun CategoryBadge(label: String, accent: Color, isDark: Boolean) {
    Box(
        modifier = Modifier
            .size(CategoryBadgeSize)
            .squircleBackground(
                color = accent.copy(alpha = if (isDark) 0.24f else 0.12f),
                cornerRadius = CategoryBadgeCornerRadius,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MiuixTheme.textStyles.footnote1,
            fontWeight = FontWeight.Medium,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** 数据来源小标签（如「高德」）。 */
@Composable
private fun ProviderTag(label: String) {
    val colorScheme = MiuixTheme.colorScheme
    Box(
        modifier = Modifier
            .squircleBackground(
                color = colorScheme.secondaryContainer,
                cornerRadius = ProviderTagCornerRadius,
            )
            .padding(horizontal = 6.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MiuixTheme.textStyles.footnote2,
            color = colorScheme.onSurfaceContainerVariant,
            maxLines = 1,
        )
    }
}

/** 按分类文案取语义强调色；未识别分类回退到主题强调色。 */
private fun poiCategoryAccent(categoryLabel: String, isDark: Boolean, fallback: Color): Color =
    when (categoryLabel) {
        "景区" -> if (isDark) ScenicTealDark else ScenicTealLight
        "美食" -> if (isDark) FoodOrangeDark else FoodOrangeLight
        "住宿" -> if (isDark) StayPurpleDark else StayPurpleLight
        "车站" -> if (isDark) StationBlueDark else StationBlueLight
        "机场" -> if (isDark) AirportIndigoDark else AirportIndigoLight
        "地铁" -> if (isDark) MetroGreenDark else MetroGreenLight
        else -> fallback
    }

/** 启用等宽数字。 */
private fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = TabularFigures)
