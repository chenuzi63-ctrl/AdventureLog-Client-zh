package com.desarrollodroide.adventurelog.feature.collections.ui.views

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.desarrollodroide.adventurelog.feature.collections.ui.state.CollectionStats
import com.desarrollodroide.adventurelog.feature.ui.theme.AdventureType
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 行程数据统计视图（纯 Miuix 0.9.4 实现，100% 简体中文文案）。
 */
@Composable
fun CollectionStatsView(
    stats: CollectionStats,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ProgressCard(stats)
        StatGrid(
            title = "行程",
            entries = listOf(
                StatEntry("足迹统计", stats.placesVisited.toString(), "已访地点"),
                StatEntry("照片", stats.photos.toString(), "已记录"),
                StatEntry(
                    label = "国家 / 地区",
                    value = stats.countries.size.toString(),
                    caption = "${stats.regions.size} 个地区，${stats.cities.size} 座城市",
                ),
                StatEntry("同行旅伴", stats.travellers.toString(), "本次行程"),
            ),
        )

        if (stats.countries.isNotEmpty() || stats.regions.isNotEmpty() || stats.cities.isNotEmpty()) {
            GeographyCard(stats)
        }

        StatGrid(
            title = "时间轴",
            entries = listOf(
                StatEntry("总天数", stats.totalDays.toString(), "行程跨度"),
                StatEntry("有安排天数", stats.activeDays.toString(), "行程紧凑度"),
                StatEntry("到访", stats.visits.toString(), "记录数"),
                StatEntry(
                    label = "晚",
                    value = stats.nights.toString(),
                    caption = "${stats.stays} 处住宿",
                ),
            ),
        )

        StatGrid(
            title = "内容",
            entries = listOf(
                StatEntry("照片", stats.photos.toString(), "已记录"),
                StatEntry("笔记", stats.notes.toString(), "文字记录"),
                StatEntry("清单", stats.checklists.toString(), "清单"),
                StatEntry("交通", stats.transportations.toString(), "行程段"),
                StatEntry("住宿", stats.stays.toString(), "住宿"),
                StatEntry("地点", stats.placesTotal.toString(), "总计"),
            ),
        )
    }
}

private data class StatEntry(val label: String, val value: String, val caption: String)

@Composable
private fun ProgressCard(stats: CollectionStats) {
    val colors = MiuixTheme.colorScheme
    StatsCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "已去过",
                style = AdventureType.display(24.sp),
                color = colors.onSurfaceContainer,
            )
            Text(
                text = "${stats.placesVisited} / ${stats.placesTotal}",
                style = AdventureType.display(24.sp),
                color = colors.primary,
            )
        }

        if (stats.placesTotal > 0) {
            LinearProgressIndicator(
                progress = stats.visitedFraction,
                modifier = Modifier.fillMaxWidth(),
                height = 8.dp,
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceContainerHigh),
            )
        }

        Text(
            text = when {
                stats.placesTotal == 0 -> "该行程还没有地点"
                stats.isComplete -> "所有地点均已打卡"
                else -> "还有 ${stats.placesTotal - stats.placesVisited} 个待打卡"
            },
            style = MiuixTheme.textStyles.body2,
            color = colors.onSurfaceVariantSummary,
        )
    }
}

@Composable
private fun GeographyCard(stats: CollectionStats) {
    val colors = MiuixTheme.colorScheme
    StatsCard {
        Text(
            text = "路线轨迹",
            style = AdventureType.display(24.sp),
            color = colors.onSurfaceContainer,
        )
        GeographyGroup("国家", stats.countries)
        GeographyGroup("地区", stats.regions)
        GeographyGroup("城市", stats.cities)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GeographyGroup(title: String, names: List<String>) {
    if (names.isEmpty()) return
    val colors = MiuixTheme.colorScheme
    Text(
        text = "$title (${names.size})",
        style = MiuixTheme.textStyles.body2,
        fontWeight = FontWeight.Medium,
        color = colors.onSurfaceVariantSummary,
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        names.forEach { name ->
            Text(
                text = name,
                style = MiuixTheme.textStyles.footnote1,
                fontWeight = FontWeight.Medium,
                color = colors.onSecondaryContainer,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.secondaryContainer)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StatGrid(title: String, entries: List<StatEntry>) {
    val colors = MiuixTheme.colorScheme
    StatsCard {
        Text(
            text = title,
            style = AdventureType.display(24.sp),
            color = colors.onSurfaceContainer,
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            maxItemsInEachRow = if (entries.size % 3 == 0) 3 else 2,
        ) {
            entries.forEach { entry ->
                StatTile(entry, Modifier.weight(1f).fillMaxRowHeight())
            }
        }
    }
}

@Composable
private fun StatTile(entry: StatEntry, modifier: Modifier = Modifier) {
    val colors = MiuixTheme.colorScheme
    Column(
        modifier = modifier
            .squircleBackground(color = colors.surfaceContainerHigh, cornerRadius = 14.dp)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = entry.label,
            style = MiuixTheme.textStyles.footnote1,
            color = colors.onSurfaceVariantSummary,
        )
        Text(
            text = entry.value,
            style = AdventureType.display(30.sp),
            color = colors.onSurfaceContainer,
        )
        Text(
            text = entry.caption,
            style = MiuixTheme.textStyles.footnote2,
            color = colors.onSurfaceVariantSummary,
        )
    }
}

@Composable
private fun StatsCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
        insideMargin = PaddingValues(18.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            content()
        }
    }
}
