// F5 目的地未来 4 天天气卡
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adventurelog.china.contract.WeatherCardUiModel
import com.adventurelog.china.contract.WeatherForecastItem
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Refresh
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 卡片圆角。 */
private val WeatherCardCornerRadius = 20.dp

/** 卡片左右内边距。 */
private val WeatherCardPadding = 18.dp

/** 预报最多展示天数。 */
private const val ForecastDays = 4

/** 最小触控热区。 */
private val MinTouchTarget = 44.dp

/** 等宽数字。 */
private const val TabularFigures = "tnum"

/**
 * F5 目的地天气卡。
 *
 * @param model 卡片数据（来自 [WeatherCardUiModel]）。
 * @param onRefresh 轻量刷新入口回调。
 * @param modifier 外部传入的修饰符。
 */
@Composable
fun DestinationWeatherCard(
    model: WeatherCardUiModel,
    onRefresh: () -> Unit = {},
    modifier: Modifier = Modifier,
    cornerAction: (@Composable () -> Unit)? = null,
) {
    val colorScheme = MiuixTheme.colorScheme
    val forecasts = model.forecasts.take(ForecastDays)
    val tip = model.outOfRangeTip?.takeIf { it.isNotBlank() }

    Card(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = WeatherCardCornerRadius,
        insideMargin = PaddingValues(0.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // ── 上半区：城市 + 大号温度 + 实况 + 更新时间 ──
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = WeatherCardPadding,
                        end = WeatherCardPadding,
                        top = 16.dp,
                        bottom = 14.dp,
                    ),
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = model.city,
                        style = MiuixTheme.textStyles.title4,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "${model.currentTempC}°",
                            style = MiuixTheme.textStyles.title1.tabular(),
                            fontSize = 44.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.padding(bottom = 6.dp)) {
                            Text(
                                text = model.currentWeather,
                                style = MiuixTheme.textStyles.body1,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            model.humidityPct?.let { humidity ->
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "湿度 $humidity%",
                                    style = MiuixTheme.textStyles.footnote1.tabular(),
                                    color = colorScheme.onSurfaceContainerVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "更新于 ${model.updatedText}",
                        style = MiuixTheme.textStyles.footnote2,
                        color = colorScheme.onSurfaceContainerVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (cornerAction != null) {
                        cornerAction()
                        Spacer(modifier = Modifier.width(2.dp))
                    }
                    IconButton(
                        onClick = onRefresh,
                        minWidth = MinTouchTarget,
                        minHeight = MinTouchTarget,
                    ) {
                        Icon(
                            imageVector = MiuixIcons.Refresh,
                            contentDescription = "刷新天气",
                            tint = colorScheme.onSurfaceVariantActions,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            // ── 下半区：未来 4 天预报 ──
            if (forecasts.isNotEmpty()) {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = WeatherCardPadding),
                    color = colorScheme.dividerLine,
                )
                val minLow = forecasts.minOf { it.lowC }
                val maxHigh = forecasts.maxOf { it.highC }
                val span = (maxHigh - minLow).toFloat()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 14.dp),
                ) {
                    forecasts.forEach { item ->
                        ForecastCell(
                            item = item,
                            startFraction = if (span <= 0f) 0f else (item.lowC - minLow) / span,
                            endFraction = if (span <= 0f) 1f else (item.highC - minLow) / span,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            } else if (tip == null) {
                Text(
                    text = "暂无未来预报",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = WeatherCardPadding)
                        .padding(top = 4.dp, bottom = 18.dp),
                    style = MiuixTheme.textStyles.footnote1,
                    color = colorScheme.onSurfaceContainerVariant,
                    textAlign = TextAlign.Center,
                )
            } else {
                Spacer(modifier = Modifier.height(2.dp))
            }

            // ── 底部：超出预报范围提示条 ──
            if (tip != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = WeatherCardPadding,
                            end = WeatherCardPadding,
                            bottom = 16.dp,
                        )
                        .squircleBackground(
                            color = colorScheme.tertiaryContainer,
                            cornerRadius = 12.dp,
                        )
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                ) {
                    Text(
                        text = tip,
                        style = MiuixTheme.textStyles.footnote1,
                        color = colorScheme.onTertiaryContainer,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** 单日预报单元：星期 / 日期 / 天气文案 / 最高最低温对比。 */
@Composable
private fun ForecastCell(
    item: WeatherForecastItem,
    startFraction: Float,
    endFraction: Float,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MiuixTheme.colorScheme
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = item.week,
            style = MiuixTheme.textStyles.footnote1,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = shortDateText(item.date),
            style = MiuixTheme.textStyles.footnote2.tabular(),
            color = colorScheme.onSurfaceContainerVariant,
            maxLines = 1,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = item.dayWeather,
            style = MiuixTheme.textStyles.footnote1,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "${item.highC}°",
            style = MiuixTheme.textStyles.body2.tabular(),
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
        Spacer(modifier = Modifier.height(4.dp))
        TemperatureRangeBar(startFraction = startFraction, endFraction = endFraction)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "${item.lowC}°",
            style = MiuixTheme.textStyles.footnote1.tabular(),
            color = colorScheme.onSurfaceContainerVariant,
            maxLines = 1,
        )
    }
}

/** 温差条：在全部展示日子的最低~最高区间内，标出当天所处位置。 */
@Composable
private fun TemperatureRangeBar(
    startFraction: Float,
    endFraction: Float,
    modifier: Modifier = Modifier,
) {
    val trackColor = MiuixTheme.colorScheme.secondaryContainer
    val activeColor = MiuixTheme.colorScheme.primary
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(4.dp),
    ) {
        val radius = CornerRadius(size.height / 2f)
        drawRoundRect(color = trackColor, size = size, cornerRadius = radius)
        val start = size.width * startFraction.coerceIn(0f, 1f)
        val end = size.width * endFraction.coerceIn(0f, 1f)
        val width = (end - start).coerceAtLeast(size.height)
        drawRoundRect(
            color = activeColor,
            topLeft = Offset(start.coerceAtMost(size.width - width), 0f),
            size = Size(width, size.height),
            cornerRadius = radius,
        )
    }
}

/** 把 `2026-12-18` 展示成 `12月18日`；无法解析时原样返回。 */
private fun shortDateText(raw: String): String {
    val parts = raw.split("-")
    if (parts.size != 3) return raw
    val month = parts[1].toIntOrNull() ?: return raw
    val day = parts[2].toIntOrNull() ?: return raw
    if (month !in 1..12 || day !in 1..31) return raw
    return "${month}月${day}日"
}

/** 启用等宽数字。 */
private fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = TabularFigures)
