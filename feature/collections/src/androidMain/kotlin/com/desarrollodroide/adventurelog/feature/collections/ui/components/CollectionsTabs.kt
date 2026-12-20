package com.desarrollodroide.adventurelog.feature.collections.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import org.jetbrains.compose.ui.tooling.preview.Preview
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 行程详情页子分类标签（全部 / 地点 / 交通 / 住宿 / 笔记 / 清单 / 预算），纯 Miuix 0.9.4 实现。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CollectionsTabs(
    selectedTab: CollectionTab,
    onTabSelected: (CollectionTab) -> Unit,
    modifier: Modifier = Modifier,
    counts: Map<CollectionTab, Int> = emptyMap(),
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CollectionTab.entries.forEach { tab ->
            CollectionTabChip(
                text = tab.zhTitle(),
                count = counts[tab],
                isSelected = selectedTab == tab,
                isEnabled = tab.isEnabled,
                onClick = { if (tab.isEnabled) onTabSelected(tab) },
            )
        }
    }
}

@Composable
private fun CollectionTabChip(
    text: String,
    count: Int?,
    isSelected: Boolean,
    isEnabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val container by animateColorAsState(
        targetValue = when {
            !isEnabled -> colors.surfaceContainer.copy(alpha = 0.4f)
            isSelected -> colors.primary
            else -> colors.surfaceContainerHigh
        },
        label = "collectionTabChipBg",
    )
    val content = when {
        !isEnabled -> colors.disabledOnSurface
        isSelected -> colors.onPrimary
        else -> colors.onSurfaceContainer
    }
    val corner by animateDpAsState(
        targetValue = if (isSelected) 20.dp else 12.dp,
        label = "collectionTabChipCorner",
    )

    Surface(
        modifier = if (isEnabled) Modifier.clickable(onClick = onClick) else Modifier,
        color = container,
        contentColor = content,
        shape = RoundedCornerShape(corner),
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 38.dp)
                .padding(horizontal = 13.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (isSelected) {
                Icon(
                    imageVector = ChinaIcons.Check,
                    contentDescription = null,
                    tint = content,
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(
                text = text,
                style = MiuixTheme.textStyles.body2,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                color = content,
            )
            if (count != null && count > 0) {
                Box(
                    modifier = Modifier
                        .background(content.copy(alpha = 0.18f), CircleShape)
                        .padding(horizontal = 6.dp, vertical = 1.dp),
                ) {
                    Text(
                        text = count.toString(),
                        style = MiuixTheme.textStyles.footnote2,
                        fontWeight = FontWeight.SemiBold,
                        color = content,
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun CollectionsTabsPreview() {
    CollectionsThemeHost {
        CollectionsTabs(
            selectedTab = CollectionTab.ALL,
            onTabSelected = {},
            counts = mapOf(
                CollectionTab.LOCATIONS to 3,
                CollectionTab.NOTES to 2,
                CollectionTab.CHECKLISTS to 1,
            ),
        )
    }
}

private fun CollectionTab.zhTitle(): String = when (this.title) {
    "All" -> "全部"
    "Places" -> "地点"
    "Transport", "Transportations" -> "交通"
    "Lodging" -> "住宿"
    "Notes" -> "笔记"
    "Checklists" -> "清单"
    "Budget" -> "预算"
    else -> this.title
}
