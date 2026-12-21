// F3 年度足迹分享长图卡片（竖版纪念海报）
// 无状态纯展示组件：不依赖 ViewModel / Repository / Navigation / 网络 / 协程。
// 依赖：Miuix 0.9.4（top.yukonga.miuix.kmp.*）+ com.adventurelog.china.contract 数据类。
// 隐私约束：只渲染聚合计数与省份名称，不含任何家庭住址、精确坐标或位置备注。

package com.adventurelog.china.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.adventurelog.china.contract.AnnualFootprintPosterUiModel
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

/** 海报卡片圆角（比常规大卡更圆润，贴合纪念海报观感）。 */
private val PosterCornerRadius = 24.dp

/** 海报左右内边距。 */
private val PosterPadding = 20.dp

/** 顶部小标签圆角。 */
private val PosterTagCornerRadius = 8.dp

/** 数字磁贴圆角。 */
private val PosterTileCornerRadius = 16.dp

/** 数字磁贴之间的间距。 */
private val PosterTileGap = 12.dp

/** 出行天数高亮条圆角。 */
private val PosterBarCornerRadius = 14.dp

/** 省份标签圆角。 */
private val PosterChipCornerRadius = 12.dp

/** 等宽数字（全部统计数字启用）。 */
private const val TabularFigures = "tnum"

/**
 * F3 年度足迹分享长图卡片。
 *
 * 竖版纪念海报风格，适配后续离线截图分享：整卡不可点、不含任何交互入口，
 * 只渲染聚合计数（省份 / 城市 / 景区 / 线路 / 出行天数）与省份名称，
 * **不含任何家庭住址、精确坐标或位置备注**。
 *
 * @param model 海报数据（来自 [AnnualFootprintPosterUiModel]）。
 * @param modifier 外部传入的修饰符。
 */
@Composable
fun AnnualFootprintPosterCard(
    model: AnnualFootprintPosterUiModel,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MiuixTheme.colorScheme
    val provinces = model.newProvincesCount.coerceAtLeast(0)
    val cities = model.newCitiesCount.coerceAtLeast(0)
    val scenic = model.newScenicCount.coerceAtLeast(0)
    val lines = model.newLinesCount.coerceAtLeast(0)
    val travelDays = model.travelDays.coerceAtLeast(0)
    val topProvinces = model.topProvinces
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .take(3)

    Card(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = PosterCornerRadius,
        insideMargin = PaddingValues(0.dp),
        pressFeedbackType = PressFeedbackType.None,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = PosterPadding,
                    end = PosterPadding,
                    top = 22.dp,
                    bottom = 18.dp,
                ),
        ) {
            // ── 顶部：小标签 + 大标题 + 副标题 ──
            PosterTag(text = "年度足迹")
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "${model.year} 中国旅行年度足迹",
                style = MiuixTheme.textStyles.title2,
                fontWeight = FontWeight.Bold,
                color = colorScheme.onSurfaceContainer,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "记录这一年的行走与点亮",
                style = MiuixTheme.textStyles.footnote1,
                color = colorScheme.onSurfaceContainerVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = colorScheme.dividerLine)
            Spacer(modifier = Modifier.height(16.dp))

            // ── 中部：2x2 大号等宽数字网格 ──
            Row(modifier = Modifier.fillMaxWidth()) {
                PosterStatTile(
                    value = "$provinces",
                    label = "新增省份",
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(PosterTileGap))
                PosterStatTile(
                    value = "$cities",
                    label = "新增城市",
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(modifier = Modifier.height(PosterTileGap))
            Row(modifier = Modifier.fillMaxWidth()) {
                PosterStatTile(
                    value = "$scenic",
                    label = "打卡景区",
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(PosterTileGap))
                PosterStatTile(
                    value = "$lines",
                    label = "点亮线路",
                    modifier = Modifier.weight(1f),
                )
            }

            // ── 出行天数高亮条 ──
            Spacer(modifier = Modifier.height(PosterTileGap))
            TravelDaysBar(days = travelDays)

            // ── 底部：年度常去省份 Top 3 标签组（无数据时整块隐藏） ──
            if (topProvinces.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "年度常去省份 Top 3",
                    style = MiuixTheme.textStyles.footnote1,
                    color = colorScheme.onSurfaceContainerVariant,
                    maxLines = 1,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    topProvinces.forEachIndexed { index, name ->
                        if (index > 0) {
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        ProvinceChip(
                            text = name,
                            rank = index + 1,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // ── 克制落款 ──
            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = colorScheme.dividerLine)
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "AdventureLog 国内版",
                modifier = Modifier.fillMaxWidth(),
                style = MiuixTheme.textStyles.footnote2,
                color = colorScheme.onSurfaceContainerVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "数据来源：阿里云 DataV.GeoAtlas 行政区划 · 高德地图",
                modifier = Modifier.fillMaxWidth(),
                style = MiuixTheme.textStyles.footnote2,
                color = colorScheme.onSurfaceContainerVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** 顶部小标签：主题强调色柔和底 + 强调色文案。 */
@Composable
private fun PosterTag(text: String) {
    val colorScheme = MiuixTheme.colorScheme
    Box(
        modifier = Modifier
            .squircleBackground(
                color = colorScheme.primaryContainer,
                cornerRadius = PosterTagCornerRadius,
            )
            .padding(horizontal = 8.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MiuixTheme.textStyles.footnote1,
            fontWeight = FontWeight.Medium,
            color = colorScheme.onPrimaryContainer,
            maxLines = 1,
        )
    }
}

/** 数字磁贴：大号等宽数字 + 下方小标签。 */
@Composable
private fun PosterStatTile(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MiuixTheme.colorScheme
    Column(
        modifier = modifier
            .squircleBackground(
                color = colorScheme.surfaceContainerHigh,
                cornerRadius = PosterTileCornerRadius,
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Text(
            text = value,
            style = MiuixTheme.textStyles.title1.tabular(),
            fontWeight = FontWeight.SemiBold,
            color = colorScheme.onSurfaceContainer,
            maxLines = 1,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MiuixTheme.textStyles.footnote1,
            color = colorScheme.onSurfaceContainerVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** 出行天数高亮条：主题容器色底 + 左侧说明 + 右侧大号等宽天数。 */
@Composable
private fun TravelDaysBar(days: Int) {
    val colorScheme = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .squircleBackground(
                color = colorScheme.primaryContainer,
                cornerRadius = PosterBarCornerRadius,
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "全年出行",
            style = MiuixTheme.textStyles.body2,
            color = colorScheme.onPrimaryContainer,
            maxLines = 1,
        )
        Spacer(modifier = Modifier.weight(1f))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = "$days",
                style = MiuixTheme.textStyles.title3.tabular(),
                fontWeight = FontWeight.Bold,
                color = colorScheme.onPrimaryContainer,
                maxLines = 1,
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = "天",
                modifier = Modifier.padding(bottom = 2.dp),
                style = MiuixTheme.textStyles.footnote1,
                color = colorScheme.onPrimaryContainer,
                maxLines = 1,
            )
        }
    }
}

/** 省份标签：序号 + 省份名称，等宽三列不换行。 */
@Composable
private fun ProvinceChip(
    text: String,
    rank: Int,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MiuixTheme.colorScheme
    Row(
        modifier = modifier
            .squircleBackground(
                color = colorScheme.secondaryContainer,
                cornerRadius = PosterChipCornerRadius,
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "$rank",
            style = MiuixTheme.textStyles.footnote2.tabular(),
            fontWeight = FontWeight.Bold,
            color = colorScheme.primary,
            maxLines = 1,
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = text,
            modifier = Modifier.weight(1f, fill = false),
            style = MiuixTheme.textStyles.footnote1,
            color = colorScheme.onSurfaceContainer,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** 启用等宽数字。 */
private fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = TabularFigures)
