package com.desarrollodroide.adventurelog.feature.map.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.desarrollodroide.adventurelog.core.model.MapStyleOption
import com.desarrollodroide.adventurelog.core.model.MapStyles
import com.desarrollodroide.adventurelog.feature.map.localizedCategoryDisplayName
import com.desarrollodroide.adventurelog.feature.map.ui.state.MapFilters
import com.desarrollodroide.adventurelog.feature.ui.components.TopLevelBottomSheet
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.squircle.squircleBorder
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 地图视图、底图样式与图层筛选底部面板（纯 Miuix 0.9.4 `TopLevelBottomSheet`）。
 * 每次开关均实时作用于地图，同时支持一键切换高德标准图 / 高德卫星图 / OpenFreeMap 兜底底图。
 */
@Composable
fun MapFilterSheet(
    filters: MapFilters,
    categoryCounts: List<Pair<String, Int>> = emptyList(),
    onToggleCategory: (String) -> Unit = {},
    onToggleVisited: () -> Unit,
    onTogglePlanned: () -> Unit,
    onToggleShowRegions: () -> Unit,
    onToggleShowCities: () -> Unit = {},
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    show: Boolean = true,
    activeMapStyleCode: String = MapStyles.DEFAULT,
    isUpdatingMapStyle: Boolean = false,
    onSelectMapStyle: ((String) -> Unit)? = null,
    onClearFilters: (() -> Unit)? = null,
) {
    TopLevelBottomSheet(
        show = show,
        title = "视图与图层",
        onDismissRequest = onDismiss,
        insideMargin = DpSize(0.dp, 0.dp),
        modifier = modifier,
    ) {
        MapFilterSheetContent(
            filters = filters,
            categoryCounts = categoryCounts,
            onToggleCategory = onToggleCategory,
            onToggleVisited = onToggleVisited,
            onTogglePlanned = onTogglePlanned,
            onToggleShowRegions = onToggleShowRegions,
            onToggleShowCities = onToggleShowCities,
            onDismiss = onDismiss,
            activeMapStyleCode = activeMapStyleCode,
            isUpdatingMapStyle = isUpdatingMapStyle,
            onSelectMapStyle = onSelectMapStyle,
            onClearFilters = onClearFilters,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MapFilterSheetContent(
    filters: MapFilters,
    categoryCounts: List<Pair<String, Int>> = emptyList(),
    onToggleCategory: (String) -> Unit = {},
    onToggleVisited: () -> Unit,
    onTogglePlanned: () -> Unit,
    onToggleShowRegions: () -> Unit,
    onToggleShowCities: () -> Unit = {},
    onDismiss: () -> Unit,
    activeMapStyleCode: String = MapStyles.DEFAULT,
    isUpdatingMapStyle: Boolean = false,
    onSelectMapStyle: ((String) -> Unit)? = null,
    onClearFilters: (() -> Unit)? = null,
) {
    val colors = MiuixTheme.colorScheme
    val activeFilters = listOfNotNull(
        "已去过".takeIf { filters.showVisited },
        "计划去".takeIf { filters.showPlanned },
        "已访地区".takeIf { filters.showRegions },
        "已访城市".takeIf { filters.showCities },
    )
    val canReset = filters.selectedCategories.isNotEmpty() ||
        !filters.showVisited ||
        !filters.showPlanned

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = if (activeFilters.isEmpty()) "所有图层已关闭" else "当前显示：${activeFilters.joinToString(" · ")}",
                style = MiuixTheme.textStyles.footnote1,
                color = if (activeFilters.isEmpty()) colors.onSurfaceVariantSummary else colors.primary,
                modifier = Modifier.weight(1f),
            )
            if (onClearFilters != null && canReset) {
                TextButton(
                    text = "重置筛选",
                    onClick = onClearFilters,
                    colors = ButtonDefaults.textButtonColors(),
                    insideMargin = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    minHeight = 32.dp,
                )
            }
        }

        if (onSelectMapStyle != null) {
            SheetSection(title = "底图样式") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MapStyles.options.forEach { option ->
                        val selected = option.code == activeMapStyleCode
                        BasemapOptionCard(
                            option = option,
                            selected = selected,
                            loading = selected && isUpdatingMapStyle,
                            onClick = { onSelectMapStyle(option.code) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        if (categoryCounts.isNotEmpty()) {
            SheetSection(title = "按分类筛选") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    categoryCounts.forEach { (name, count) ->
                        val selected = name in filters.selectedCategories
                        CategoryChip(
                            label = "${localizedCategoryDisplayName(name)} ($count)",
                            selected = selected,
                            onClick = { onToggleCategory(name) },
                        )
                    }
                }
            }
        }

        SheetSection(title = "地图图层") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 18.dp,
                insideMargin = PaddingValues(0.dp),
                colors = CardDefaults.defaultColors(color = colors.surfaceContainerHigh),
            ) {
                LayerRow(
                    icon = ChinaIcons.Ok,
                    title = "已去过",
                    count = filters.visitedCount,
                    isSelected = filters.showVisited,
                    onClick = onToggleVisited,
                    accent = colors.primary,
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                LayerRow(
                    icon = ChinaIcons.Timer,
                    title = "计划去",
                    count = filters.plannedCount,
                    isSelected = filters.showPlanned,
                    onClick = onTogglePlanned,
                    accent = Color(0xFFE8821A),
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                LayerRow(
                    icon = ChinaIcons.Map,
                    title = "已访地区",
                    count = filters.regionCount,
                    isSelected = filters.showRegions,
                    onClick = onToggleShowRegions,
                    accent = Color(0xFF1FA85A),
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                LayerRow(
                    icon = ChinaIcons.Location,
                    title = "已访城市",
                    count = filters.cityCount,
                    isSelected = filters.showCities,
                    onClick = onToggleShowCities,
                    accent = Color(0xFF7A5CFF),
                )
            }
        }

        TextButton(
            text = "应用筛选",
            onClick = onDismiss,
            colors = ButtonDefaults.textButtonColorsPrimary(),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun SheetSection(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = title,
            style = MiuixTheme.textStyles.footnote1,
            fontWeight = FontWeight.SemiBold,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
        content()
    }
}

@Composable
private fun BasemapOptionCard(
    option: MapStyleOption,
    selected: Boolean,
    loading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    val bg by animateColorAsState(
        targetValue = if (selected) colors.primaryContainer else colors.surfaceContainerHigh,
        label = "basemapBg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) colors.primary else Color.Transparent,
        label = "basemapBorder",
    )
    Column(
        modifier = modifier
            .squircleClip(14.dp)
            .squircleBackground(color = bg, cornerRadius = 14.dp)
            .squircleBorder(width = if (selected) 1.5.dp else 0.dp, color = borderColor, cornerRadius = 14.dp)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.Start,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .squircleBackground(
                        color = if (selected) colors.primary.copy(alpha = 0.18f) else colors.secondaryContainer,
                        cornerRadius = 6.dp,
                    )
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            ) {
                Text(
                    text = option.group,
                    style = MiuixTheme.textStyles.footnote2,
                    fontWeight = FontWeight.Medium,
                    color = if (selected) colors.primary else colors.onSurfaceVariantSummary,
                )
            }
            if (loading) {
                CircularProgressIndicator(size = 14.dp)
            } else if (selected) {
                Icon(
                    imageVector = ChinaIcons.Ok,
                    contentDescription = "已选底图",
                    tint = colors.primary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        Text(
            text = option.label,
            style = MiuixTheme.textStyles.body2,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) colors.onPrimaryContainer else colors.onSurfaceContainer,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CategoryChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val bg by animateColorAsState(
        targetValue = if (selected) colors.primaryContainer else colors.surfaceContainerHigh,
        label = "chipBg",
    )
    val fg by animateColorAsState(
        targetValue = if (selected) colors.onPrimaryContainer else colors.onSurfaceContainer,
        label = "chipFg",
    )
    Row(
        modifier = Modifier
            .squircleClip(12.dp)
            .squircleBackground(color = bg, cornerRadius = 12.dp)
            .then(
                if (selected) {
                    Modifier.squircleBorder(width = 1.dp, color = colors.primary.copy(alpha = 0.45f), cornerRadius = 12.dp)
                } else {
                    Modifier
                },
            )
            .toggleable(value = selected, role = Role.Checkbox, onValueChange = { onClick() })
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selected) {
            Icon(
                imageVector = ChinaIcons.Check,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(15.dp),
            )
            Spacer(Modifier.width(5.dp))
        }
        Text(
            text = label,
            style = MiuixTheme.textStyles.body2,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun LayerRow(
    icon: ImageVector,
    title: String,
    count: Int,
    isSelected: Boolean,
    onClick: () -> Unit,
    accent: Color,
) {
    val colors = MiuixTheme.colorScheme
    val badgeBg by animateColorAsState(
        targetValue = if (isSelected) accent else colors.surfaceContainerHighest,
        label = "layerBadgeBg",
    )
    val badgeFg by animateColorAsState(
        targetValue = if (isSelected) Color.White else colors.onSurfaceVariantActions,
        label = "layerBadgeFg",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = isSelected, role = Role.Switch, onValueChange = { onClick() })
            .heightIn(min = 60.dp)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        MapIconBadge(
            icon = icon,
            tint = badgeFg,
            containerColor = badgeBg,
        )
        Text(
            text = title,
            style = MiuixTheme.textStyles.body1,
            fontWeight = FontWeight.Medium,
            color = colors.onSurfaceContainer,
            modifier = Modifier.weight(1f),
        )
        if (count > 0) {
            Text(
                text = count.toString(),
                style = MiuixTheme.textStyles.footnote1,
                fontWeight = FontWeight.Medium,
                color = colors.onSurfaceVariantSummary,
            )
        }
        Switch(
            checked = isSelected,
            onCheckedChange = null,
        )
    }
}
