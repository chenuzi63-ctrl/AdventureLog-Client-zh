// F6 首页 & F3 足迹总览卡：中国足迹点亮统计
// 无状态纯展示组件：不依赖 ViewModel / Repository / Navigation / 网络 / 协程。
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.adventurelog.china.contract.FootprintSummaryUiModel
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.basic.ArrowRight
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import kotlin.math.roundToInt

/** 卡片圆角。 */
private val FootprintCardCornerRadius = 20.dp

/** 卡片左右内边距。 */
private val FootprintCardPadding = 18.dp

/** 省级点亮进度条高度（精致细条）。 */
private val ProvinceProgressHeight = 4.dp

/** 统计列之间的竖向细分隔线高度。 */
private val StatDividerHeight = 30.dp

/** 等宽数字。 */
private const val TabularFigures = "tnum"

/**
 * F6 首页 & F3 足迹总览卡。
 *
 * @param model 卡片数据（来自 [FootprintSummaryUiModel]）。
 * @param onOpenFootprints 整卡点击回调（进入足迹总览页）。
 * @param modifier 外部传入的修饰符。
 * @param showAllAction 是否显示右上角“全部足迹”入口；足迹页自身可关闭。
 */
@Composable
fun FootprintSummaryCard(
    model: FootprintSummaryUiModel,
    onOpenFootprints: () -> Unit = {},
    modifier: Modifier = Modifier,
    showAllAction: Boolean = true,
) {
    val colorScheme = MiuixTheme.colorScheme
    val total = model.provincesTotal
    val litProvinces = if (total > 0) model.provincesCount.coerceIn(0, total) else model.provincesCount.coerceAtLeast(0)
    val fraction = if (total > 0) litProvinces.toFloat() / total.toFloat() else 0f

    Card(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = FootprintCardCornerRadius,
        insideMargin = PaddingValues(0.dp),
        pressFeedbackType = PressFeedbackType.Sink,
        onClick = onOpenFootprints,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = FootprintCardPadding,
                    end = FootprintCardPadding,
                    top = 16.dp,
                    bottom = 16.dp,
                ),
        ) {
            // ── 顶部：标题 + 进入箭头 ──
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "中国足迹",
                    style = MiuixTheme.textStyles.title4,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
                Spacer(modifier = Modifier.weight(1f))
                if (showAllAction) {
                    Text(
                        text = "全部足迹",
                        style = MiuixTheme.textStyles.footnote1,
                        color = colorScheme.onSurfaceContainerVariant,
                        maxLines = 1,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = MiuixIcons.Basic.ArrowRight,
                        contentDescription = null,
                        tint = colorScheme.onSurfaceVariantActions,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }

            // ── 中部：4 列等宽数字统计 ──
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StatCell(
                    value = "$litProvinces",
                    suffix = if (total > 0) "/$total" else null,
                    label = "已点亮省份",
                    modifier = Modifier.weight(1f),
                )
                VerticalHairline()
                StatCell(
                    value = "${model.citiesCount.coerceAtLeast(0)}",
                    suffix = null,
                    label = "地级市",
                    modifier = Modifier.weight(1f),
                )
                VerticalHairline()
                StatCell(
                    value = "${model.districtsCount.coerceAtLeast(0)}",
                    suffix = null,
                    label = "区县",
                    modifier = Modifier.weight(1f),
                )
                VerticalHairline()
                StatCell(
                    value = "${model.scenic5ACount.coerceAtLeast(0)}",
                    suffix = null,
                    label = "5A 景区",
                    modifier = Modifier.weight(1f),
                )
            }

            // ── 底部：省级点亮细进度条 ──
            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = colorScheme.dividerLine)
            Spacer(modifier = Modifier.height(12.dp))
            if (total > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "省级行政区点亮进度",
                        style = MiuixTheme.textStyles.footnote2,
                        color = colorScheme.onSurfaceContainerVariant,
                        maxLines = 1,
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = "${(fraction * 100f).roundToInt()}%",
                        style = MiuixTheme.textStyles.footnote1.tabular(),
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    progress = fraction.coerceIn(0f, 1f),
                    height = ProvinceProgressHeight,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "已点亮 $litProvinces 个，共 $total 个省级行政区",
                    style = MiuixTheme.textStyles.footnote2.tabular(),
                    color = colorScheme.onSurfaceContainerVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                Text(
                    text = "暂无足迹数据",
                    style = MiuixTheme.textStyles.footnote1,
                    color = colorScheme.onSurfaceContainerVariant,
                    maxLines = 1,
                )
            }

            // ── 数据来源署名（克制角标） ──
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "数据来源：阿里云 DataV.GeoAtlas 行政区划 · 高德地图",
                style = MiuixTheme.textStyles.footnote2,
                color = colorScheme.onSurfaceContainerVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** 单列统计：大号等宽数字（可带 `/34` 后缀）+ 下方小标签。 */
@Composable
private fun StatCell(
    value: String,
    suffix: String?,
    label: String,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MiuixTheme.colorScheme
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = value,
                style = MiuixTheme.textStyles.title2.tabular(),
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
            if (suffix != null) {
                Text(
                    text = suffix,
                    modifier = Modifier.padding(bottom = 3.dp),
                    style = MiuixTheme.textStyles.footnote1.tabular(),
                    color = colorScheme.onSurfaceContainerVariant,
                    maxLines = 1,
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MiuixTheme.textStyles.footnote2,
            color = colorScheme.onSurfaceContainerVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** 统计列之间的 1dp 竖向细分隔线。 */
@Composable
private fun VerticalHairline() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(StatDividerHeight)
            .background(MiuixTheme.colorScheme.dividerLine),
    )
}

/** 启用等宽数字。 */
private fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = TabularFigures)
