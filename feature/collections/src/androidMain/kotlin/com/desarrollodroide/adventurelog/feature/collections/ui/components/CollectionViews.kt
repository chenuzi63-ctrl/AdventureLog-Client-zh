package com.desarrollodroide.adventurelog.feature.collections.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.desarrollodroide.adventurelog.feature.ui.components.bleedHorizontally
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import org.jetbrains.compose.ui.tooling.preview.Preview
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.GridView
import top.yukonga.miuix.kmp.icon.extended.ListView
import top.yukonga.miuix.kmp.icon.extended.MindMap
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 视图切换芯片对应的 Miuix 0.9.4 图标。 */
internal val CollectionView.icon: ImageVector
    get() = when (this) {
        CollectionView.ITEMS -> MiuixIcons.ListView
        CollectionView.ITINERARY -> MiuixIcons.MindMap
        CollectionView.MAP -> ChinaIcons.Map
        CollectionView.CALENDAR -> ChinaIcons.Calendar
        CollectionView.RECOMMENDATIONS -> ChinaIcons.Search
        CollectionView.STATS -> MiuixIcons.GridView
    }

/**
 * 行程详情页视图切换横向滚动条（清单 / 日程 / 地图 / 日历 / 周边 / 统计），纯 Miuix 0.9.4 实现。
 */
@Composable
fun CollectionViewSwitcher(
    selectedView: CollectionView,
    onViewSelected: (CollectionView) -> Unit,
    modifier: Modifier = Modifier,
    views: List<CollectionView> = CollectionView.entries,
    bleed: Dp = 0.dp,
) {
    Row(
        modifier = modifier
            .bleedHorizontally(bleed)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = bleed),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        views.forEach { view ->
            CollectionViewChip(
                view = view,
                isSelected = selectedView == view,
                onClick = { onViewSelected(view) },
            )
        }
    }
}

@Composable
private fun CollectionViewChip(
    view: CollectionView,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val bg by animateColorAsState(
        targetValue = if (isSelected) colors.primary else colors.surfaceContainerHigh,
        label = "viewChipBg",
    )
    val fg by animateColorAsState(
        targetValue = if (isSelected) colors.onPrimary else colors.onSurfaceContainer,
        label = "viewChipFg",
    )
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = bg,
        contentColor = fg,
        modifier = Modifier
            .heightIn(min = 40.dp)
            .semantics {
                role = Role.Tab
                selected = isSelected
            },
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 15.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = view.icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = view.zhTitle(),
                style = MiuixTheme.textStyles.body2,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                color = fg,
            )
        }
    }
}

@Preview
@Composable
private fun CollectionViewSwitcherPreview() {
    CollectionsThemeHost {
        CollectionViewSwitcher(selectedView = CollectionView.STATS, onViewSelected = {})
    }
}

private fun CollectionView.zhTitle(): String = when (this.title) {
    "Items" -> "清单"
    "Itinerary" -> "日程"
    "Map" -> "地图"
    "Calendar" -> "日历"
    "Notes" -> "笔记"
    "Nearby" -> "周边"
    "Stats" -> "统计"
    else -> this.title
}
